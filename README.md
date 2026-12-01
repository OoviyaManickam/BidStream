# BidStream – Fault-Tolerant Real-Time Ad-Bidding Engine

> **BITS Pilani – Work Integrated Learning Programme**  
> Scalable Services Assignment 2  
> Domain: Programmatic Advertising / Real-Time Bidding (RTB)

---

## Core Microservices Principle

**Independent Scalability and Fault Isolation**

Each business capability is independently deployable, independently scalable, owns its own data, and can tolerate failures in dependent services without bringing down the application. This is demonstrated through separate databases per service, Resilience4j circuit breaking on the Auction→Budget path, and Kubernetes replica management allowing the Auction Service to scale independently of all other services.

---

## Architecture Diagram

```mermaid
graph TB
    C([Client / Browser]) -->|HTTP| GW

    subgraph "API Gateway :8080 — Spring Cloud Gateway"
        GW["Route Table\n/api/bid-requests/** → 8001\n/api/auctions/**      → 8002\n/api/budgets/**       → 8003\n/api/impressions/**   → 8004"]
    end

    GW -->|"/api/bid-requests/**"| BRS
    GW -->|"/api/auctions/**"| AS
    GW -->|"/api/budgets/**"| BPS
    GW -->|"/api/impressions/**"| IS

    subgraph "Bid Request Service :8001 — 2 replicas"
        BRS["Spring Boot REST\nOwns: bid_request_db"]
    end

    subgraph "Auction Service :8002 — 3 replicas"
        AS["Spring Boot REST\nResilienc4j Circuit Breaker\nKafka Producer\ngRPC Client\nOwns: auction_db"]
    end

    subgraph "Budget Pacing Service :8003 HTTP · :9090 gRPC — 2 replicas"
        BPS["Spring Boot REST + gRPC Server\nRedis Cache\nOwns: budget_db"]
    end

    subgraph "Impression Service :8004 — 2 replicas"
        IS["Spring Boot\nKafka Consumer\nOwns: impression_db"]
    end

    BRS -->|"REST POST /api/auctions\nSynchronous — caller needs immediate result"| AS
    AS -->|"gRPC CheckEligibility + DeductBudget\nSynchronous + Circuit Breaker\nProtobuf over HTTP/2 — faster than REST"| BPS
    AS -->|"Kafka bidstream.impression-won\nAsynchronous — fire and forget\ndoes not block auction response"| K

    K -->|"consume async"| IS

    BRS <--> DB1[(bid-request-db\nPostgreSQL)]
    AS <--> DB2[(auction-db\nPostgreSQL)]
    BPS <--> DB3[(budget-db\nPostgreSQL)]
    BPS <--> R[(Redis Cache)]
    IS <--> DB4[(impression-db\nPostgreSQL)]

    K[Apache Kafka\nbidstream.impression-won]
```

---

## Service Table

| # | Service | Responsibility | Tech Stack | Own Data Store | Key Endpoints |
|---|---------|---------------|-----------|----------------|---------------|
| 1 | **Bid Request Service** | Accept, validate, and route incoming ad bid requests to the auction engine | Spring Boot 3, JPA | PostgreSQL (`bid_request_db`) | `POST /api/bid-requests`, `GET /api/bid-requests/{id}`, `GET /health` |
| 2 | **Auction Service** | Evaluate campaigns, check budget eligibility, select the highest eligible bid | Spring Boot 3, JPA, Resilience4j, Kafka | PostgreSQL (`auction_db`) | `POST /api/auctions`, `GET /api/auctions/{id}`, `GET /health` |
| 3 | **Budget Pacing Service** | Track campaign daily budgets, determine eligibility, deduct on win | Spring Boot 3, JPA, Redis | PostgreSQL (`budget_db`) + Redis | `GET /api/budgets/{id}/eligibility`, `POST /api/budgets/{id}/deduct`, `GET /health` |
| 4 | **Impression Service** | Consume won-impression Kafka events, persist impression logs, serve queries | Spring Boot 3, JPA, Kafka | PostgreSQL (`impression_db`) | `GET /api/impressions`, `GET /api/impressions/campaign/{id}`, `GET /health` |

---

## Communication Table

| From → To | Style | Sync/Async | Why | On Failure |
|-----------|-------|-----------|-----|------------|
| Bid Request → Auction | REST POST | **Synchronous** | Client is waiting for the auction result — the response cannot be returned until the auction completes | Auction returns error; bid request stays PENDING |
| Auction → Budget Pacing | **gRPC** (Protobuf/HTTP2) | **Synchronous + Circuit Breaker** | Auction must know budget eligibility *before* selecting a winner. gRPC replaces REST here for lower latency and binary serialization on this high-frequency internal call | Circuit breaker opens; fallback returns `eligible=false, DEGRADED`; auction returns NO_BID |
| Auction → Impression (via Kafka) | Kafka Event | **Asynchronous** | Logging a won impression does not need to delay the auction response; services stay decoupled and independently scalable | Impression event stays in Kafka; consumer retries; no impact on auction response |

---

## Architectural Components

| Component | Tool | Role |
|-----------|------|------|
| **API Gateway** | Spring Cloud Gateway | Single entry point; routes by path prefix; hides internal topology |
| **Message Queue** | Apache Kafka (`bidstream.impression-won`) | Decouples Auction Service from Impression Service; enables async, durable event delivery |
| **Circuit Breaker** | Resilience4j (in Auction Service) | Protects auction from Budget Service outage; trips after 5/10 failures, recovers after 30s |
| **Service Registry** | Kubernetes DNS | Services discovered by name (`budget-pacing-service:9090`) — no IPs hardcoded |
| **gRPC** | Protobuf + HTTP/2 (net.devh starter) | Low-latency binary RPC for Auction→Budget internal calls; replaces REST on this hot path |

---

## Quick Start — Docker Compose

```bash
# 1. Copy env file
cp .env.example .env

# 2. Start everything (builds images, starts infra, waits for health checks)
docker compose up --build

# 3. Test the full flow
curl -X POST http://localhost:8080/api/bid-requests \
  -H "Content-Type: application/json" \
  -d '{
    "requestId": "req-1001",
    "publisherId": "publisher-1",
    "adSlotId": "slot-1",
    "country": "IN",
    "device": "mobile",
    "category": "sports"
  }'
```

---

## Kubernetes Deployment

```bash
# 1. Build and push images to Docker Hub
export DOCKER_USERNAME=yourdockerhubusername
docker compose build
docker compose push

# Update k8s manifests with your image prefix, then:

# 2. Deploy
make k8s-deploy

# 3. Verify
kubectl get pods -n bidstream
kubectl get svc -n bidstream

# 4. Access (via LoadBalancer or port-forward)
kubectl port-forward svc/api-gateway 8080:8080 -n bidstream
```

---

## Circuit Breaker Failure Demo

**Configured thresholds (auction-service application.yml):**
- `slidingWindowSize`: 10 calls
- `failureRateThreshold`: 50% (5 failures out of 10)
- `waitDurationInOpenState`: 30s
- `permittedNumberOfCallsInHalfOpenState`: 3

```bash
# Step 1: Verify system is healthy
curl http://localhost:8080/api/budgets/campaign-101/eligibility

# Step 2: Send a successful bid
curl -X POST http://localhost:8080/api/bid-requests \
  -H "Content-Type: application/json" \
  -d '{"requestId":"demo-1","publisherId":"pub-1","adSlotId":"s1","country":"IN","device":"mobile","category":"sports"}'

# Step 3: Stop Budget Pacing Service
docker compose stop budget-pacing-service

# Step 4: Send 10+ requests to trigger circuit breaker
for i in {1..12}; do
  curl -s -X POST http://localhost:8080/api/bid-requests \
    -H "Content-Type: application/json" \
    -d "{\"requestId\":\"cb-test-$i\",\"publisherId\":\"p1\",\"adSlotId\":\"s1\",\"country\":\"IN\",\"device\":\"mobile\",\"category\":\"sports\"}"
  echo ""
done

# Step 5: Check circuit breaker state (OPEN)
curl http://localhost:8002/actuator/health | python3 -m json.tool

# Step 6: Restart budget service → circuit moves HALF_OPEN → CLOSED
docker compose start budget-pacing-service
# Wait 30s, then send requests — circuit closes automatically
```

**Expected fallback response when circuit is OPEN:**
```json
{ "status": "NO_BID", "message": "No eligible campaigns found" }
```
*(all campaigns return eligible=false from the fallback)*

---

## Kubernetes Self-Healing Demo

The Auction Service is configured with 3 replicas. When a pod is deleted, the ReplicaSet controller detects the actual replica count (2) is below desired (3) and immediately schedules a new pod.

```bash
# Terminal 1: Watch pods
kubectl get pods -n bidstream -w

# Terminal 2: Delete an auction pod
kubectl delete pod $(kubectl get pods -n bidstream -l app=auction-service -o jsonpath='{.items[0].metadata.name}') -n bidstream

# Observe in Terminal 1:
# auction-service-xxx   Running → Terminating
# auction-service-yyy   Pending → ContainerCreating → Running
```

The Deployment's ReplicaSet continuously reconciles actual state with desired state. Because readiness probes gate traffic, requests are never routed to the new pod until it passes the readiness check at `/health`.

---

## API Examples

```bash
# Submit bid request (via gateway)
curl -X POST http://localhost:8080/api/bid-requests \
  -H "Content-Type: application/json" \
  -d '{"requestId":"req-2001","publisherId":"pub-2","adSlotId":"slot-5","country":"IN","device":"mobile","category":"technology"}'

# Check campaign budget eligibility
curl http://localhost:8080/api/budgets/campaign-104/eligibility

# View all logged impressions
curl http://localhost:8080/api/impressions

# Check circuit breaker health
curl http://localhost:8002/actuator/health

# View API docs (Swagger UI)
open http://localhost:8001/swagger-ui.html
open http://localhost:8002/swagger-ui.html
open http://localhost:8003/swagger-ui.html
open http://localhost:8004/swagger-ui.html
```

---

## Architecture Decisions

### ADR-1: gRPC for Auction → Budget (replaces REST)
**Decision:** Use gRPC (Protobuf over HTTP/2) for the Auction Service to call Budget Pacing Service.  
**Rationale:** This is a high-frequency, latency-sensitive internal call — every auction checks eligibility before selecting a winner. gRPC gives binary serialization (smaller payload than JSON), HTTP/2 multiplexing, and strongly-typed contracts via `.proto`. The circuit breaker wraps the gRPC stub exactly as it did REST.  
**Trade-off:** Requires proto compilation at build time (`protobuf-maven-plugin`). External callers (via API Gateway) still use REST — gRPC is only on the internal Auction→Budget path.

### ADR-2: Kafka for Auction → Impression Logging
**Decision:** Use Kafka for impression logging after a won auction.  
**Rationale:** The winning bid result can be returned to the client immediately; logging can happen in the background. Kafka durability means no impressions are lost even if Impression Service is temporarily down.  
**Trade-off:** Eventual consistency — the impression database will lag slightly behind real-time auctions.

### ADR-3: Separate PostgreSQL instance per service
**Decision:** Each service owns an isolated PostgreSQL database (not a shared schema).  
**Rationale:** Eliminates cross-service DB coupling; each service can evolve its schema independently; failure of one DB does not cascade. This is the core database-per-service microservices principle.  
**Trade-off:** More infrastructure to manage; handled by Docker Compose (local) and StatefulSets (Kubernetes).

---

## Before and After Docker

| Aspect | Without Docker | With Docker |
|--------|---------------|-------------|
| **Setup** | Install Java 17, PostgreSQL ×4, Redis, Kafka, Zookeeper manually on each machine | Environment packaged in image; `docker compose up --build` |
| **Dependencies** | Version conflicts between services; "works on my machine" | Each service isolated in its own container |
| **Start order** | Manually start Zookeeper → Kafka → Redis → 4 Postgres → 5 services in correct order | `depends_on` with health checks handles ordering automatically |
| **Consistency** | Dev and prod environments diverge over time | Identical image runs in Compose and Kubernetes |
| **Steps & time** | ~25 manual steps, ~40 minutes | 1 command, ~5 minutes (first build) |

---

## Project Structure

```
BidStream/
├── services/
│   ├── bid-request-service/     # Spring Boot, port 8001
│   ├── auction-service/         # Spring Boot + Resilience4j, port 8002
│   ├── budget-pacing-service/   # Spring Boot + Redis, port 8003
│   ├── impression-service/      # Spring Boot + Kafka consumer, port 8004
│   └── api-gateway/             # Spring Cloud Gateway, port 8080
├── k8s/                         # Kubernetes manifests
│   ├── namespace.yaml
│   ├── configmap.yaml
│   ├── secret.yaml
│   ├── {service}/deployment.yaml + service.yaml
│   ├── postgres/                # StatefulSets for 4 DBs
│   ├── redis/
│   └── kafka/
├── docs/
│   ├── architecture.md
│   ├── api.md
│   └── failure-demonstration.md
├── scripts/
│   └── demo-circuit-breaker.sh
├── docker-compose.yml
├── .env.example
└── Makefile
```
