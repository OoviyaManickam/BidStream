# BidStream – Live Auction Platform

> **BITS Pilani – Work Integrated Learning Programme**  
> Scalable Services Assignment 2  
> Domain: Live English-Auction for Digital Ad Campaigns

---

## Core Microservices Principle

**Single Responsibility + Event Fan-out with Independent Fault Isolation**

Each service owns exactly one business capability and one database. No service reads another service's database directly. The `live-auction-service` is the single source of truth for auction state — it publishes one Kafka event per state change and has no knowledge of downstream consumers. **Three** independent consumer groups (`la-feed-group`, `la-notification-group`, `la-wallet-group`) consume the same topic for completely different purposes — the live event feed, user notifications, and winner wallet debits respectively — so adding a fourth consumer would require zero changes to the auction service. Failures are isolated per service: if `live-auction-service` is down, the circuit breaker in `bidding-service` returns a fast 503 instead of hanging, and the remaining services stay healthy.

---

## Architecture Diagram

```mermaid
graph TB
    C([Browser / React UI]) -->|HTTP| GW

    subgraph "API Gateway :8080 — Spring Cloud Gateway + Redis Rate Limiter"
        GW["Route Table\n/api/auth/**          → 8085\n/api/live-auctions/** → 8086\n/api/bids/**          → 8087  ← token-bucket rate limiter\n/api/feed/**          → 8088\n/api/notifications/** → 8089"]
    end

    GW -->|"/api/auth/**"| AUTH
    GW -->|"/api/live-auctions/**"| AUC
    GW -->|"/api/bids/**"| BID
    GW -->|"/api/feed/**"| FEED
    GW -->|"/api/notifications/**"| NOTIF

    subgraph "auth-service :8085 — 2 replicas"
        AUTH["JWT issue (HS384)\nBCrypt passwords\nOwns: la_auth_db"]
    end

    subgraph "live-auction-service :8086 + gRPC :9091 — 2 replicas"
        AUC["Publish auctions\n@Version optimistic locking\nRedis cache\nKafka producer\nOwns: la_auction_db"]
    end

    subgraph "bidding-service :8087 — 2 replicas"
        BID["Validate bids\ngRPC client → auction\nResilience4j Circuit Breaker\nWallet: balance / top-up / debit-on-win\nKafka consumer la-wallet-group\nAudit log\nOwns: la_bids_db"]
    end

    subgraph "feed-service :8088 — 2 replicas"
        FEED["Kafka consumer\nla-feed-group\nLive event feed\nBid history per user\nOwns: la_feed_db"]
    end

    subgraph "notification-service :8089 — 2 replicas"
        NOTIF["Kafka consumer\nla-notification-group\nOUTBID / WON alerts\nIdempotent dedup\nOwns: la_notifications_db"]
    end

    BID -->|"gRPC ApplyBid / Retract\n+ Resilience4j circuit breaker\n+ deadline 3s"| AUC
    AUC -->|"Kafka la.auction-events\nfire-and-forget, keyed by auctionId"| K

    K -->|"consumer group la-feed-group"| FEED
    K -->|"consumer group la-notification-group"| NOTIF
    K -->|"consumer group la-wallet-group\ndebit winner on close"| BID

    AUC <-->|"read-through cache\nkey la:auction:*"| R[(Redis)]
    GW <-->|"token bucket\nper user/IP"| R

    AUTH <--> DB1[(la_auth_db\nPostgreSQL)]
    AUC <--> DB2[(la_auction_db\nPostgreSQL)]
    BID <--> DB3[(la_bids_db\nPostgreSQL)]
    FEED <--> DB4[(la_feed_db\nPostgreSQL)]
    NOTIF <--> DB5[(la_notifications_db\nPostgreSQL)]

    K[Apache Kafka\nla.auction-events]
```

---

## Service Table

| # | Service | Port | Responsibility | Own Data Store |
|---|---------|------|---------------|----------------|
| 1 | **auth-service** | 8085 | Register/login, issue HS384 JWT tokens, BCrypt passwords | PostgreSQL `la_auth_db` |
| 2 | **live-auction-service** | 8086 REST + 9091 gRPC | Publish auctions, apply bids (optimistic locking), lifecycle scheduler, Redis cache, Kafka producer | PostgreSQL `la_auction_db` + Redis |
| 3 | **bidding-service** | 8087 | Validate bids, call auction via gRPC + circuit breaker, persist audit log, **user wallet** (balance / top-up, idempotent debit-on-win via `la-wallet-group`) | PostgreSQL `la_bids_db` |
| 4 | **feed-service** | 8088 | Kafka consumer (`la-feed-group`), live event feed per auction, bid history per user | PostgreSQL `la_feed_db` |
| 5 | **notification-service** | 8089 | Kafka consumer (`la-notification-group`), OUTBID/WON/BID_ACCEPTED alerts per user, idempotent dedup | PostgreSQL `la_notifications_db` |
| – | **api-gateway** | 8080 | Route all traffic, Redis token-bucket rate limiter on `/api/bids` (5 req/s, burst 10) | – |

---

## Communication Table

| From → To | Style | Sync/Async | Why | On Failure |
|-----------|-------|-----------|-----|------------|
| Browser → API Gateway | REST / HTTP | Synchronous | Standard web; single entry point | Gateway returns error |
| Gateway → Each service | REST / HTTP | Synchronous | Thin routing; no business logic in gateway | Gateway returns upstream error |
| bidding-service → live-auction-service | **gRPC** (Protobuf/HTTP2) + Resilience4j | **Synchronous + Circuit Breaker + deadline 3s** | Bid apply is latency-critical and needs a typed contract; binary serialization; deadline prevents thread starvation | Circuit opens after 5 failures → 503 DEGRADED; auto-recovers |
| live-auction-service → Kafka | Kafka publish `la.auction-events` | **Asynchronous** | Auction doesn't need to wait for feed/notification; decoupled fan-out | Event queued in Kafka; consumers retry; no auction delay |
| feed-service ← Kafka | Kafka consume `la-feed-group` | **Asynchronous, manual ack** | At-least-once delivery; idempotent via event ID unique constraint | Message redelivered; duplicate silently skipped |
| notification-service ← Kafka | Kafka consume `la-notification-group` | **Asynchronous, manual ack** | Same topic, independent consumer group; zero changes to auction service | Message redelivered; duplicate skipped via `source_event_id` |
| bidding-service ← Kafka | Kafka consume `la-wallet-group` | **Asynchronous, manual ack** | Third independent consumer group on the same topic; debits the winner's wallet when an auction closes | Message redelivered; idempotent debit keyed on `eventId` (`auctionId:seq`) |
| live-auction-service ↔ Redis | Cache GET/SET | Synchronous | Low-latency auction listing reads; short TTL, invalidated on state change | Cache miss → DB fallback |
| Gateway ↔ Redis | Rate limiter token bucket | Synchronous | Prevents bid spam per user at the edge without touching service code | Rate limit enforced; excess requests get HTTP 429 |

---

## Architectural Components

| Component | Tool | Role |
|-----------|------|------|
| **API Gateway** | Spring Cloud Gateway (reactive WebFlux) | Single entry point; routes 5 path prefixes; Redis token-bucket rate limiter on `/api/bids` (5 req/s, burst 10); JWT not re-verified here — each service validates independently |
| **Service Discovery** | Kubernetes DNS | Services address each other by name (`live-auction-service:9091`, `auth-service:8085`); no hardcoded IPs; K8s automatically updates endpoints when pods restart |
| **Message Queue** | Apache Kafka topic `la.auction-events` | Decouples live-auction-service from feed, notification and wallet services; three independent consumer groups fan out from one topic; manual ack + idempotent dedup ensures at-least-once with no duplicates |
| **Circuit Breaker** | Resilience4j (in bidding-service) | Wraps gRPC call to live-auction-service; trips after 5 failures, returns fast 503 DEGRADED fallback; auto-recovers after half-open probe succeeds; prevents cascading failure |

---

## Running the Platform

Three ways to run, from lightest to production-like:

### 1. Local dev — no Docker (`start-dev.sh`)

Runs all six services as local JVM processes backed by in-process **H2 file databases** (data under `services/*/data/`). Fastest inner loop; requires a local JDK 21 plus Kafka and Redis running locally.

```bash
./start-dev.sh                 # boots all 6 services (logs in .dev-logs/)
cd frontend && npm run dev     # → http://localhost:5173
```

> In this mode the API gateway runs on **:8081** (Jenkins commonly holds :8080); `frontend/vite.config.ts` proxies `/api` there.

### 2. Docker Compose — production-like

Each service gets its own **PostgreSQL** container, plus Kafka, Zookeeper and Redis. Gateway on **:8080**.

```bash
cp -n .env.example .env
docker compose up --build -d   # ~5 min on first build
docker compose ps              # wait until every service is "healthy"
open http://localhost:8080
```

### 3. Kubernetes — see the next section.

---

## Testing & Showcase

`scripts/showcase-test.sh` is a self-contained harness that exercises **every service and resilience feature** against a running deployment and writes a metrics report to [`docs/TEST_REPORT.md`](docs/TEST_REPORT.md). It covers auth/JWT, wallet, the REST→gRPC bid path, Kafka fan-out across all three consumer groups, concurrency control, buy-now auto-close, gateway rate limiting, and the **self-healing circuit breaker** — it stops `live-auction-service`, drives the breaker OPEN, restarts the service, and measures the automatic OPEN→HALF_OPEN→CLOSED recovery.

```bash
# GW defaults to http://localhost:8081 (local dev); use :8080 for compose/k8s
GW=http://localhost:8081 bash scripts/showcase-test.sh
```

Representative measured results (one local run): end-to-end bid **~20–100 ms**, Kafka feed lag **~70 ms**, notification lag **~120 ms**, the breaker trips after **5** failed calls and auto-recovers to CLOSED **~25 s** after the dependency returns. See the report for the full table.

---

## Kubernetes Deployment

```bash
# 1. Create the namespace and secret (secret is NOT in git)
kubectl apply -f k8s/namespace.yaml
kubectl create secret generic bidstream-secret \
  --from-literal=DB_PASSWORD=yourpassword \
  --from-literal=JWT_SECRET=your256bitsecret \
  -n bidstream

# 2. Deploy everything
make k8s-deploy

# 3. Verify all pods are Running
kubectl get pods -n bidstream

# 4. Forward the gateway to localhost
kubectl port-forward svc/api-gateway 8080:8080 -n bidstream

# 5. Open the UI
open http://localhost:5173   # Vite dev server proxies /api → 8080
```

### Demo accounts

On first start (empty databases) the platform seeds two demo bidders and two auctions owned by them. Log in with either:

| Username     | Password  | Owns auction                       |
|--------------|-----------|------------------------------------|
| `nike_media` | `demo1234`| Nike Sports — Homepage Takeover    |
| `espn_ads`   | `demo1234`| ESPN Premium — Live Scoreboard     |

An owner cannot bid on their own auction — log in as the *other* user (or register your own) to place bids. Seeded auctions and users only appear on a fresh database; see the reset note below.

---

## Circuit Breaker Failure Demo

**How it works:** `bidding-service` wraps its gRPC call to `live-auction-service` in a Resilience4j circuit breaker. After 5 consecutive failures the circuit opens and the fallback immediately returns HTTP 503 — no hanging threads. The circuit auto-recovers once `live-auction-service` comes back.

```bash
# Step 1: Confirm healthy bid
curl -X POST http://localhost:8080/api/bids/1 \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"amount": 150}'
# → {"accepted": true, ...}

# Step 2: Kill live-auction-service
kubectl scale deployment live-auction-service --replicas=0 -n bidstream

# Step 3: Try to bid again — circuit breaks fast (not a 30s hang)
curl -X POST http://localhost:8080/api/bids/1 \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"amount": 160}'
# → HTTP 503 {"message": "bidding temporarily unavailable"}

# Step 4: Restore live-auction-service
kubectl scale deployment live-auction-service --replicas=2 -n bidstream
# After ~10s the circuit moves HALF_OPEN → CLOSED automatically
```

**Expected fallback response when circuit is OPEN:**
```json
{ "status": "DEGRADED", "message": "bidding temporarily unavailable" }
```

---

## Kubernetes Self-Healing Demo

`live-auction-service` runs with 2 replicas. When a pod is deleted, the Deployment controller detects actual < desired and immediately schedules a replacement. K8s DNS keeps routing to the surviving pod the whole time.

```bash
# Terminal 1 — watch pods live
kubectl get pods -n bidstream -w

# Terminal 2 — delete a running pod
kubectl delete pod \
  $(kubectl get pods -n bidstream -l app=live-auction-service \
    -o jsonpath='{.items[0].metadata.name}') \
  -n bidstream

# Observe in Terminal 1:
# live-auction-service-xxx   Running → Terminating
# live-auction-service-yyy   Pending → ContainerCreating → Running
```

Readiness probes on `/api/live-auctions/health` gate traffic — the new pod receives requests only after it passes the check.

---

## Architecture Decisions

### ADR-1: gRPC for bidding-service → live-auction-service
**Decision:** Use gRPC (Protobuf/HTTP2) for the bid-apply call from `bidding-service` to `live-auction-service`.  
**Rationale:** Bid apply is on the latency-critical path — every bid must round-trip to the auction engine synchronously. gRPC gives binary serialization (smaller payload than JSON), HTTP/2 multiplexing, and strongly-typed contracts via `.proto`. A gRPC deadline replaces an arbitrary timeout, preventing thread starvation. The circuit breaker wraps the gRPC stub directly.  
**Trade-off:** Requires proto compilation at build time (`protobuf-maven-plugin`). External callers via the gateway still use REST.

### ADR-2: Kafka fan-out for feed and notifications
**Decision:** Use a single Kafka topic (`la.auction-events`) with three independent consumer groups — feed, notifications, and wallet.  
**Rationale:** `live-auction-service` does not need to know about any consumer. Adding `notification-service` (and later the `la-wallet-group` consumer inside `bidding-service` that debits the winner on close) required zero changes to the auction service — only a new consumer group. Manual acknowledgement + `source_event_id` / `eventId` unique constraints provide at-least-once delivery with idempotent dedup on every consumer.  
**Trade-off:** Eventual consistency — the feed, notification and wallet databases lag slightly behind real-time auction state.

### ADR-3: `@Version` optimistic locking on Auction entity
**Decision:** Use JPA `@Version` on `Auction` instead of a database row lock.  
**Rationale:** When two bids arrive at the same millisecond the first commit wins and the second gets an `ObjectOptimisticLockingFailureException`, which is retried or rejected cleanly. A pessimistic lock would serialize all bids through a single DB lock and hurt throughput under load.  
**Trade-off:** Requires retry logic on optimistic lock failures.

---

## Before and After Docker

| Aspect | Without Docker | With Docker |
|--------|---------------|-------------|
| **Setup** | Install Java 17, PostgreSQL ×5, Redis, Kafka, Zookeeper manually on each machine | Environment packaged in image; `docker compose up --build` |
| **Dependencies** | Version conflicts; "works on my machine" | Each service isolated in its own container with pinned `eclipse-temurin:17` |
| **Start order** | Manually start Zookeeper → Kafka → Redis → 5 Postgres → 6 services in correct order | `depends_on` + health checks handle ordering automatically |
| **Consistency** | Dev and prod environments diverge | Identical image runs in Compose and Kubernetes |
| **Steps & time** | ~30 manual steps, ~45 minutes | 1 command, ~5 minutes (first build) |

---

## Project Structure

```
BidStream/
├── services/
│   ├── auth-service/            # Spring Boot, JWT, port 8085
│   ├── live-auction-service/    # Spring Boot + gRPC server + Kafka + Redis, port 8086
│   ├── bidding-service/         # Spring Boot + gRPC client + Resilience4j, port 8087
│   ├── feed-service/            # Spring Boot + Kafka consumer, port 8088
│   ├── notification-service/    # Spring Boot + Kafka consumer, port 8089
│   └── api-gateway/             # Spring Cloud Gateway + Redis rate limiter, port 8080
├── frontend/                    # React 19 + Vite + TypeScript + Zustand
│   └── src/
│       ├── components/          # SidebarNav (notification bell), AuctionRoom, etc.
│       └── lib/liveClient.ts    # API client for all 5 services via gateway
├── k8s/
│   ├── namespace.yaml
│   ├── configmap.yaml           # All env vars (no secrets)
│   ├── secret.yaml              # gitignored — create via kubectl
│   ├── auth-service/
│   ├── live-auction-service/
│   ├── bidding-service/
│   ├── feed-service/
│   ├── notification-service/
│   ├── api-gateway/
│   ├── postgres/                # StatefulSets for 5 isolated DBs
│   ├── redis/
│   └── kafka/
├── docker-compose.yml           # live platform: 5 services + gateway on PostgreSQL
├── Makefile                     # docker-build-la, push-la, k8s-deploy targets
├── start-dev.sh                 # local dev: run all 6 services on H2 (gateway :8081)
├── scripts/showcase-test.sh     # end-to-end feature + resilience test harness
├── docs/TEST_REPORT.md          # generated metrics report
└── .env.example
```
