# BidStream Architecture Document

## System Overview

BidStream is a microservices-based programmatic ad-bidding engine implementing Real-Time Bidding (RTB). An advertiser campaign wins the right to show an ad by submitting the highest eligible bid within a fixed time window.

The system is built around one core architectural principle: **Independent Scalability and Fault Isolation**. Each service:
- Has its own codebase and build pipeline
- Owns its own database (database-per-service)
- Can be scaled independently based on its own load characteristics
- Can fail without cascading to other services

---

## Service Responsibilities

### Bid Request Service (port 8001)
**Single responsibility:** Accept external bid requests and route them to the auction engine.

The entry point for all external traffic in the backend. Its job is narrow: validate the incoming request, check for duplicates (idempotency via `requestId`), persist the request, call the Auction Service, and update the request status. It owns `bid_request_db`.

**Idempotency:** If the same `requestId` is submitted twice, the service returns the original result without calling the auction engine again. This prevents double-billing in retry scenarios.

### Auction Service (port 8002)
**Single responsibility:** Run the auction algorithm and emit the result.

The most complex service. Given a bid request, it:
1. Loads all active campaigns from its own database
2. Filters by targeting criteria (country, device, category — null means "any")
3. Checks budget eligibility for each matching campaign via the Budget Pacing Service
4. Selects the highest eligible bid
5. Persists the auction result
6. Publishes a Kafka event (`bidstream.impression-won`)

Has 3 replicas in Kubernetes (vs 2 for other services) because it is on the critical path of every request and benefits most from horizontal scale.

**Circuit breaker:** If Budget Pacing Service is unavailable, the circuit breaker trips after 50% failure rate over a 10-call sliding window. While open, all campaigns return `eligible=false` from the fallback method, the auction returns `NO_BID`, and the system keeps running in degraded mode.

### Budget Pacing Service (port 8003)
**Single responsibility:** Track and control campaign spending.

Maintains a `remainingBudget` counter per campaign in PostgreSQL. Redis caches eligibility responses to reduce DB load. On a won auction, the Auction Service (or directly) calls `POST /api/budgets/{id}/deduct` to decrement the remaining budget.

**Data separation:** Campaign records here contain only financial data (`dailyBudget`, `remainingBudget`). Campaign records in the Auction Service contain only targeting data (`bidAmount`, `targetCountry`, etc.). This separation is intentional — each service owns only the columns it needs.

### Impression Service (port 8004)
**Single responsibility:** Persist and serve impression logs.

Does not participate in the auction flow — it is a downstream consumer. It listens to `bidstream.impression-won` via Kafka and writes each won impression to its own database (`impression_db`). Services query this for analytics (`GET /api/impressions`).

**Idempotency:** The `auctionId` column has a `UNIQUE` constraint. If the same event is consumed twice (Kafka at-least-once delivery), `existsByAuctionId()` returns `true` and the event is skipped before insertion.

**Manual acknowledgment:** The Kafka consumer uses `AckMode.MANUAL_IMMEDIATE`. The offset is committed only after successful DB write. If the write fails, the offset is not committed and the event is redelivered.

### API Gateway (port 8080)
**Single responsibility:** Route external requests to internal services.

Built on Spring Cloud Gateway (reactive/WebFlux). Contains no business logic — only route definitions based on URL path prefix. Hides the internal service topology; callers never know which port or IP a service is on.

**Important:** The api-gateway pom.xml must NOT include `spring-boot-starter-web`. Spring Cloud Gateway uses reactive WebFlux; adding the servlet web stack causes a startup conflict.

---

## Communication Patterns

### Why synchronous for Bid Request → Auction?
The bid request client is a publisher waiting for an auction result to decide whether to show an ad. The result must arrive before the ad slot time window closes. Asynchronous messaging would require the caller to poll or subscribe — adding latency and complexity without benefit.

### Why synchronous + circuit breaker for Auction → Budget?
The auction algorithm must know budget eligibility before selecting a winner. This is a read that affects the decision — it cannot be deferred.

**gRPC is used here instead of REST** because this is a high-frequency internal call (every auction triggers at least one eligibility check). Protobuf serialization is smaller and faster than JSON; HTTP/2 multiplexing allows concurrent RPCs over a single connection. The contract is enforced at compile time via `budget_service.proto`, which both services share.

The circuit breaker wraps the gRPC blocking stub (`BudgetServiceGrpc.BudgetServiceBlockingStub`) exactly as it wrapped RestTemplate before — `StatusRuntimeException` is registered as a recordable exception so the breaker counts gRPC failures correctly.

The `.proto` file defines two RPCs:
- `CheckEligibility(BudgetEligibilityRequest) → BudgetEligibilityResponse`
- `DeductBudget(DeductBudgetRequest) → DeductBudgetResponse`

Budget Pacing Service runs its HTTP REST server on port **8003** and its gRPC server on port **9090**. The REST endpoints remain for external/gateway access; gRPC is exclusively for the internal Auction→Budget path.

### Why Kafka for Auction → Impression?
Impression logging is not on the critical path. The auction result can be returned immediately; the impression record can be written seconds later. Kafka gives:
- **Durability:** Events are not lost if Impression Service is temporarily down
- **Decoupling:** Auction Service does not need to know about Impression Service's API
- **Backpressure:** Impression Service can process at its own pace

---

## ADR-1: Database Per Service

**Context:** Multiple services need to store campaign data with different columns.

**Decision:** Each service has its own PostgreSQL instance with its own schema. No cross-service joins. No shared tables.

**Rationale:**
- Schema changes in one service do not break others
- Each service's DB can be sized independently
- DB failure is isolated to one service
- In a full implementation, different services could use different DB engines (e.g., Impression Service could use Cassandra for write-heavy time-series data)

**Consequences:**
- Campaign data is split across services (targeting in auction-db, financial in budget-db)
- Cross-service consistency is eventual, not transactional
- More infra to manage — mitigated by StatefulSets in Kubernetes

---

## ADR-2: Resilience4j Circuit Breaker in Auction Service Only

**Context:** Multiple services call other services. Only Auction→Budget has a circuit breaker.

**Decision:** Add Resilience4j only to Auction Service's call to Budget Pacing Service.

**Rationale:** This is the only call that is both on the critical path AND where a degraded fallback (return NO_BID) makes business sense. For Bid Request→Auction, there is no graceful fallback — either the auction runs or the request fails. Adding circuit breakers everywhere would add complexity without matching benefit.

---

## ADR-4: gRPC for Internal Auction → Budget Communication

**Context:** Auction Service calls Budget Pacing Service synchronously on every auction (eligibility check + budget deduction). Originally REST; replaced with gRPC.

**Decision:** Use gRPC with Protobuf serialization over HTTP/2 for Auction→Budget calls. External callers continue to use REST via the API Gateway.

**Rationale:**
- Protobuf payloads are ~5× smaller than equivalent JSON — reduces per-auction overhead
- HTTP/2 multiplexing allows concurrent RPCs on a single TCP connection
- Strongly-typed proto contract enforced at compile time — schema drift caught before runtime
- Circuit breaker integration unchanged — Resilience4j wraps the blocking stub call

**Contract file:** `src/main/proto/budget_service.proto` (identical copy in both services)

**Ports:** REST HTTP on **8003** (external/gateway), gRPC on **9090** (internal only)

**Trade-off:** Adds proto compilation step (`protobuf-maven-plugin` + `os-maven-plugin`). IDE language server cannot resolve generated classes — `mvn compile` must run first to generate stubs into `target/generated-sources/`.

---

## ADR-3: Kafka Topic Partitioning

**Context:** `bidstream.impression-won` carries all won impressions.

**Decision:** Topic uses default partitioning (1 partition in the template). In production, partition by `campaignId` to ensure events for the same campaign are processed in order by the same consumer instance.

**Consequence for this template:** Default configuration is sufficient for local testing. Production would add `NUM_PARTITIONS` config and a `KeyExtractor`.

---

## Circuit Breaker State Machine

```
CLOSED ──(failure rate > 50% over 10 calls)──► OPEN
  ▲                                               │
  │                                               │ after 30s
  │                                               ▼
  └──(3 probe calls succeed)──────────── HALF_OPEN
                                               │
                                               │ any probe fails
                                               ▼
                                             OPEN (reset timer)
```

In CLOSED state: all calls pass through, failures are counted.  
In OPEN state: all calls immediately return the fallback (no network call).  
In HALF_OPEN state: 3 probe calls are allowed; if all succeed → CLOSED.

---

## Kafka Consumer Configuration

| Config | Value | Reason |
|--------|-------|--------|
| `enable.auto.commit` | `false` | Manual ack only after successful DB write |
| `auto.offset.reset` | `earliest` | On first start, process all events from the beginning |
| `AckMode` | `MANUAL_IMMEDIATE` | Offset committed synchronously on `ack.acknowledge()` |
| `trusted.packages` | `com.bidstream.*` | Required for JsonDeserializer to deserialize event DTOs |

---

## Kubernetes Resource Model

| Service | Replicas | CPU Request | Memory Request | Notes |
|---------|----------|-------------|----------------|-------|
| api-gateway | 2 | 100m | 256Mi | Stateless; routes only |
| bid-request-service | 2 | 200m | 512Mi | Stateless; idempotent |
| auction-service | 3 | 500m | 768Mi | Higher replicas; CPU-bound algorithm |
| budget-pacing-service | 2 | 200m | 512Mi | Redis-assisted reads |
| impression-service | 2 | 200m | 512Mi | Kafka consumer; I/O bound |
| PostgreSQL (each) | 1 (StatefulSet) | 100m | 256Mi | 1Gi PVC per instance |
| Redis | 1 | 50m | 64Mi | — |
| Kafka | 1 | 500m | 512Mi | — |
| Zookeeper | 1 | 100m | 256Mi | — |
