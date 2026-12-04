# BidStream — Live Auction Platform
## Feature, Performance & Resilience Test Report

**Generated:** 2026-12-05 02:37:17 IST  
**Repository:** branch `main` @ commit `0749787`  
**Deployment under test:** local developer stack via `start-dev.sh` — 6 JVM services, H2 file databases, single-node Kafka + Redis  
**Gateway base URL:** `http://localhost:8081`  
**Harness:** `scripts/showcase-test.sh` (this report is fully auto-generated; every number is measured live)

---

## 1. Test Environment

| Property | Value |
|---|---|
| Operating system | macOS 27.2.1 |
| Kernel | Darwin 27.2.0 |
| Architecture | arm64 |
| CPU | Apple M4 (10 logical cores) |
| Physical RAM | 16 GB |
| JDK (runtime) | openjdk version 21.0.8 2025-07-15 |
| Maven | Apache Maven 3.9.11 (3e54c93a704957b63ee3494413a2b544fd3d825b) |
| Node.js (frontend) | v22.18.0 |
| Measurement tools | `curl` (`%{time_total}`), `python3` (percentiles), Spring Boot Actuator |

> **Note on absolute numbers.** All services run as JVMs on a single developer laptop sharing one CPU and one H2/Kafka/Redis instance. Absolute latencies therefore reflect co-located, warm-JVM localhost calls, not a tuned production cluster. The figures are intended to demonstrate *relative* behaviour and *order of magnitude* (e.g. open-circuit fast-fail vs healthy call, cache/async lag), and to prove each mechanism works — not to publish production SLAs.

---

## 2. System Under Test

### 2.1 Services

Six Spring Boot services, each owning exactly one business capability and one database (no shared schema). The React frontend talks only to the API gateway.

| # | Service | HTTP port | Extra port | Own datastore | Role |
|---|---------|-----------|-----------|---------------|------|
| 1 | auth-service | 8085 | — | H2 `laauth` / PG `la_auth_db` | Register/login, HS384 JWT, BCrypt |
| 2 | live-auction-service | 8086 | gRPC 9091 | H2 `laauction` / PG `la_auction_db` + Redis | Auction lifecycle (source of truth), gRPC server, Kafka producer, scheduler |
| 3 | bidding-service | 8087 | — | H2 `labids` / PG `la_bids_db` | Validate bids, gRPC client + circuit breaker, wallet, audit log |
| 4 | feed-service | 8088 | — | H2 `lafeed` / PG `la_feed_db` | Kafka consumer `la-feed-group`: live feed / bid history |
| 5 | notification-service | 8089 | — | H2 `lanotifications` / PG `la_notifications_db` | Kafka consumer `la-notification-group`: OUTBID/WON/BID_ACCEPTED |
| 6 | api-gateway | 8080 (8081 local) | — | — (Redis for rate limit) | Routing + per-user token-bucket rate limiter |

**Infrastructure:** Apache Kafka (topic `la.auction-events`), Redis (cache + rate-limit buckets), one database per service.

### 2.2 Live health check at test start

| Component | Endpoint | Status |
|---|---|---|
| auth-service | http://localhost:8085/api/auth/health | UP |
| live-auction-service | http://localhost:8086/api/live-auctions/health | UP |
| bidding-service | http://localhost:8087/api/bids/health | UP |
| feed-service | http://localhost:8088/api/feed/health | UP |
| notification-service | http://localhost:8089/api/notifications/health | UP |
| api-gateway | http://localhost:8081/actuator/health | UP |
| Redis | localhost:6379 | PONG |
| Kafka | localhost:9092 | listening |

### 2.3 Scalability & Resilience Configuration

**Circuit breaker** — Resilience4j instance `auctionService` in bidding-service, wrapping the gRPC calls `applyBid` / `retract` to live-auction-service (source: `bidding-service/src/main/resources/application.yml` and live actuator):

| Parameter | Value |
|---|---|
| slidingWindowType / size | COUNT_BASED / 10 |
| failureRateThreshold | 50% (actuator reports: 50.0%) |
| waitDurationInOpenState | 30 s |
| permittedNumberOfCallsInHalfOpenState | 3 |
| automaticTransitionFromOpenToHalfOpenEnabled | true |
| gRPC call deadline | 3 s |
| recorded exceptions | StatusRuntimeException, IOException, ConnectException |
| fallback | fast HTTP 503 `{status: DEGRADED}` |
| state at test start | CLOSED |

**API-gateway rate limiter** — Redis token-bucket on `/api/bids/**`, key = authenticated user (source: `api-gateway/application.yml`):

| Parameter | Value |
|---|---|
| replenishRate | 5 tokens/s |
| burstCapacity | 10 tokens |
| requestedTokens / request | 1 |
| over-limit response | HTTP 429 |

**Kafka fan-out** — one topic `la.auction-events`, three independent consumer groups (manual ack, at-least-once, idempotent dedup):

| Consumer group | Service | Purpose | Idempotency key |
|---|---|---|---|
| `la-feed-group` | feed-service | live event feed / bid history | event unique id |
| `la-notification-group` | notification-service | OUTBID / WON / BID_ACCEPTED | `source_event_id` |
| `la-wallet-group` | bidding-service | debit winner's wallet on close | `eventId` (auctionId:seq) |

**Concurrency control** — per-auction `ReentrantLock` (serialises bids on one auction within a JVM) + JPA `@Version` optimistic locking (protects across JVM replicas on the shared DB).
**Caching** — Redis read-through on the hot "current high" value, 10 s TTL, invalidated on close.

---

## 3. Methodology

- **Latency** is the full client-observed round trip measured by curl's `%{time_total}` (includes TCP + request + server processing + response).
- **Percentiles** (p50/p90/p95/p99) use linear interpolation over the sorted sample; **avg** is the arithmetic mean; all values in milliseconds unless stated.
- **Warm-up:** the first 10 calls of each latency series are issued and discarded before sampling, to exclude JIT/class-load/connection-setup outliers.
- **Routing:** bid-path latency and throughput are measured **directly against bidding-service (:8087)** to isolate the service from the gateway's per-user rate limiter. The gateway hop is measured separately (§5.3). End-to-end functional checks (§4) go **through the API gateway (http://localhost:8081)**.
- **Bid sampling** fires bids that traverse the complete synchronous path (bidding-service -> gRPC -> live-auction-service -> DB -> response) regardless of accept/reject outcome; a rejected ("below minimum") bid still performs the gRPC round trip, the per-auction lock, and the DB read.
- **Kafka propagation lag** is measured end to end: timestamp immediately before producing the bid, then poll the consumer's query API until the derived record appears; the delta includes produce + broker + consume + persist + query-visibility.
- **Sample sizes:** bid latency n=150, login n=30, gateway-overhead n=40/side, concurrency throughput n=40, Kafka lag n=20 events, concurrency-correctness 4 trials, rate-limiter burst=30.

---

## 4. Functional Verification

### 4.1 Authentication & Authorisation (auth-service)
| Check | Result |
|---|---|
| Register -> HS384 JWT | PASS (120 ms) |
| Login -> JWT | PASS (116 ms) |
| Wrong password | PASS, rejected HTTP 401 |
| Missing token on protected route | PASS, rejected HTTP 403 |

### 4.2 Wallet (bidding-service)
| Check | Result |
|---|---|
| New-user seed balance | PASS, $5000.0 |
| Top-up +$2500 | PASS, $7500.0 |

### 4.3 Bid Happy Path & Validation
Path: client -> API gateway -> bidding-service -> gRPC (3 s deadline) -> live-auction-service -> DB.
| Check | Result |
|---|---|
| Valid bid accepted end-to-end | PASS, HTTP 200, high $60.0 |
| Owner bids own auction | PASS, blocked HTTP 400 |
| Below-minimum bid | PASS, rejected HTTP 400 |
| Bid above wallet balance | PASS, rejected HTTP 400 |

### 4.4 Buy-Now Auto-Close, Idempotent Wallet Debit & Notifications
| Check | Result |
|---|---|
| Buy-now ($150) closes auction immediately | PASS, closed=true |
| Winner wallet debited on CLOSE (la-wallet-group) | PASS, $5000.0 -> $4850.0 |
| WON notification delivered (la-notification-group) | PASS, count=1 |
| Debit idempotency | keyed on `eventId`; redelivery is a no-op |

---

## 5. Performance Metrics

### 5.1 Bid-Path Latency Distribution
Full synchronous bidding-service -> gRPC -> live-auction-service -> DB round trip, measured at :8087, n=150 (after 10 warm-up calls).

| Series | n | min | avg | p50 | p90 | p95 | p99 | max |
|---|---|---|---|---|---|---|---|---|
| bid round trip (ms) | 150 | 2.8 | 4.4 | 3.4 | 6.3 | 9.2 | 14.0 | 67.2 |

- **Sequential throughput:** 150 requests in 6912 ms = **21.7 req/s** single-threaded (one in-flight request at a time).

### 5.2 Login Latency Distribution (includes BCrypt verify + JWT sign)
| Series | n | min | avg | p50 | p90 | p95 | p99 | max |
|---|---|---|---|---|---|---|---|---|
| login round trip (ms) | 30 | 69.3 | 72.0 | 71.3 | 72.9 | 74.9 | 85.7 | 89.7 |

> BCrypt is deliberately slow (work factor) — a higher login latency than a plain bid is expected and correct for a password hash.

### 5.3 API-Gateway Proxy Overhead
Same request (`GET /api/live-auctions`) measured directly against live-auction-service (:8086) vs through the gateway, n=40 each.

| Series | n | min | avg | p50 | p90 | p95 | p99 | max |
|---|---|---|---|---|---|---|---|---|
| direct :8086 (ms) | 40 | 2.1 | 2.4 | 2.4 | 2.7 | 2.7 | 2.8 | 2.8 |
| via gateway (ms) | 40 | 2.9 | 3.6 | 3.5 | 4.3 | 4.4 | 5.0 | 5.2 |

- **Added latency from the gateway hop:** ~**1.2 ms** average (routing + reactive proxy).

### 5.4 Concurrent Throughput
- 40 bid requests fired **concurrently** at bidding-service completed in **181 ms** = **221.0 req/s**.
- Compared with 21.7 req/s single-threaded, this shows the service processes overlapping requests in parallel (bids on the *same* auction are still serialised by the per-auction lock; the DB read/validation and gRPC transport overlap).

### 5.5 Kafka Fan-out Propagation Lag
Per bid: time from producing the auction event to the record becoming queryable in each downstream consumer's API, n=20 events. Lag includes produce + broker + consume + DB persist + query visibility.

| Consumer (group) | n | min | avg | p50 | p90 | p95 | p99 | max |
|---|---|---|---|---|---|---|---|---|
| feed-service (la-feed-group) ms | 20 | 59.0 | 70.0 | 69.0 | 76.5 | 81.4 | 87.5 | 89.0 |
| notification-service (la-notification-group) ms | 20 | 109.0 | 118.4 | 117.5 | 125.4 | 129.3 | 133.9 | 135.0 |

- Both consumers read the **same topic** independently; neither blocks the auction service, which returns to the bidder as soon as the event is produced (async fan-out). Observed average lag: feed ~70.0 ms, notification ~118.4 ms.
---

## 6. Resilience & Correctness Deep-Dives

### 6.1 Concurrency Control — exactly-one-winner under simultaneous equal bids

| Trial | Bidders | Equal bid | Accepted | Expected |
|---|---|---|---|---|
| 1 | 6 | $100 | 1 | 1 |
| 2 | 6 | $100 | 1 | 1 |
| 3 | 6 | $100 | 1 | 1 |
| 4 | 6 | $100 | 1 | 1 |

Mechanism: per-auction `ReentrantLock` serialises the critical section; the first bid wins, the rest are rejected as below the new minimum. JPA `@Version` additionally guards against lost updates if two JVM replicas commit concurrently.

### 6.2 API-Gateway Rate Limiting — token bucket

| Observation | Result |
|---|---|
| Single user, 30 back-to-back bids | **10 admitted, 20 rejected (429)** — admits ~burstCapacity then throttles |
| Different user, 5 bids during throttle | 0 x429 — **independent bucket per user** |
| Same user, 5 bids after 2 s idle | 5 admitted — **bucket refilled at 5/s** |

### 6.3 Self-Healing Circuit Breaker — full state-machine timeline

bidding-service wraps its gRPC call to live-auction-service in the Resilience4j breaker `auctionService`. We take an actuator snapshot at each stage. Calls go directly to :8087 to isolate the breaker from the gateway rate limiter.

#### State-machine timeline (measured)
| Stage | State | Key metric |
|---|---|---|
| Baseline (dependency healthy) | CLOSED | healthy bid avg **3.3 ms** (min 2.7, p95 4.2, max 6.6) |
| Dependency killed; calls driven in | CLOSED -> **OPEN** | tripped after **5** failed calls in **298 ms** |
| Steady OPEN (short-circuit) | OPEN | fast-fail avg **1.6 ms** (vs 3.3 ms healthy); `notPermittedCalls` 0 -> 20 |
| Dependency restarted | — | service healthy after **13 s** |
| Automatic transition | OPEN -> HALF_OPEN -> **CLOSED** | closed **19643 ms** after dependency healthy, no human action |
| Post-recovery bid | CLOSED | accepted=true |

**Interpretation.** When the dependency is down the breaker stops attempting the call entirely — `notPermittedCalls` climbs and each request fails fast (avg **1.6 ms**) instead of waiting on the gRPC deadline, so bidding-service threads are never tied up waiting on a dead dependency (fault isolation). Recovery is fully automatic: after `waitDurationInOpenState` the breaker probes in HALF_OPEN and closes once probes succeed.

#### Raw actuator snapshots (`/actuator/circuitbreakers` -> auctionService)
```
[baseline                  ] failureRate=0.0% slowCallRate=0.0% failureRateThreshold=50.0% slowCallRateThreshold=100.0% bufferedCalls=10 failedCalls=0 slowCalls=0 slowFailedCalls=0 notPermittedCalls=0 state=CLOSED
[just after OPEN           ] failureRate=50.0% slowCallRate=0.0% failureRateThreshold=50.0% slowCallRateThreshold=100.0% bufferedCalls=10 failedCalls=5 slowCalls=0 slowFailedCalls=0 notPermittedCalls=0 state=OPEN
[steady OPEN (short-circuit)] failureRate=50.0% slowCallRate=0.0% failureRateThreshold=50.0% slowCallRateThreshold=100.0% bufferedCalls=10 failedCalls=5 slowCalls=0 slowFailedCalls=0 notPermittedCalls=20 state=OPEN
[auto HALF_OPEN            ] failureRate=-1.0% slowCallRate=-1.0% failureRateThreshold=50.0% slowCallRateThreshold=100.0% bufferedCalls=0 failedCalls=0 slowCalls=0 slowFailedCalls=0 notPermittedCalls=0 state=HALF_OPEN
[recovered CLOSED          ] failureRate=-1.0% slowCallRate=-1.0% failureRateThreshold=50.0% slowCallRateThreshold=100.0% bufferedCalls=0 failedCalls=0 slowCalls=0 slowFailedCalls=0 notPermittedCalls=0 state=CLOSED
```

---

## 7. Mapping to Assignment Learning Objectives

| Microservices concept | Where demonstrated | Evidence in this report |
|---|---|---|
| Single responsibility + DB-per-service | all 6 services | §2.1 (each owns one DB) |
| Synchronous inter-service call (gRPC, typed, deadline) | bidding -> live-auction | §4.3, §5.1 (p95 << 3 s deadline) |
| Asynchronous decoupling (message queue) | Kafka `la.auction-events` | §5.5 (async lag, producer never blocks) |
| Event fan-out / independent consumers | 3 consumer groups | §2.3, §4.4, §5.5 |
| Circuit breaking + graceful degradation | Resilience4j in bidding | §6.3 (CLOSED->OPEN->CLOSED) |
| Self-healing / auto-recovery | breaker auto half-open | §6.3 (recovered 19643 ms, no human action) |
| Fault isolation (no cascading hang) | fast-fail while OPEN | §6.3 (fast-fail vs gRPC deadline) |
| Horizontal scale readiness + concurrency safety | lock + @Version | §6.1 (exactly-one-winner) |
| Edge rate limiting / back-pressure | gateway token bucket | §6.2 (per-user, refill) |
| Idempotency under at-least-once delivery | wallet + notifications | §4.4 (dedup keys) |
| API gateway single entry point | Spring Cloud Gateway | §5.3 (proxy overhead measured) |

## 8. Summary

**35 of 35 automated checks passed** (0 failed).

| Headline metric | Measured value |
|---|---|
| Bid round trip (avg / p95 / max) | 4.4 / 9.2 / 67.2 ms (§5.1) |
| Single-thread bid throughput | 21.7 req/s (§5.1) |
| Concurrent bid throughput | 221.0 req/s (§5.4) |
| Gateway proxy overhead | ~1.2 ms (§5.3) |
| Kafka lag feed / notification (avg) | 70.0 / 118.4 ms (§5.5) |
| Circuit breaker: calls to trip OPEN | 5 (§6.3) |
| Circuit breaker: OPEN fast-fail (avg) | 1.6 ms vs 3.3 ms healthy (§6.3) |
| Circuit breaker: auto-recovery time | 19643 ms after dependency healthy (§6.3) |
| Rate limiter: admitted / rejected in burst of 30 | 10 / 20 (§6.2) |
| Concurrency: winners per 4 simultaneous-bid trials | always 1 (§6.1) |

---

## Appendix — Reproduction

```bash
# 1. start the platform (6 services on H2, gateway :8081)
./start-dev.sh
cd frontend && npm run dev   # optional UI on :5173

# 2. run this harness (regenerates docs/TEST_REPORT.md)
GW=http://localhost:8081 bash scripts/showcase-test.sh

# tune sample sizes, e.g. bigger latency sample:
BID_N=500 KAFKA_N=50 GW=http://localhost:8081 bash scripts/showcase-test.sh
```

_Auto-generated by `scripts/showcase-test.sh` on 2026-12-05 02:37:17 IST — environment: macOS 27.2.1, Apple M4, 10 cores, 16 GB._
