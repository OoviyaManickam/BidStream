# BidStream Live-Auction — Setup on a New Machine

This guide gets the BidStream **Live Auction** platform (4 microservices + API gateway + React UI, on Kubernetes) running from scratch on another computer.

> Audience: a developer setting the project up fresh. Tested on macOS (Apple Silicon) with Docker Desktop's built-in Kubernetes.

---

## 1. Prerequisites

Install these first:

| Tool | Why | Install |
|---|---|---|
| **Docker Desktop** | builds images + runs Kubernetes | https://www.docker.com/products/docker-desktop |
| **kubectl** | talk to the cluster | ships with Docker Desktop, or `brew install kubectl` |
| **JDK 17** | local Maven builds (see note) | `brew install openjdk@17` or SapMachine 17 |
| **Node.js 20+** | the React frontend | `brew install node` |

> **JDK note:** the services target **Java 17**. If your default `java` is newer (e.g. 21/25), Lombok fails to compile locally. Point Maven at JDK 17 for any local build:
> ```bash
> export JAVA_HOME=$(/usr/libexec/java_home -v 17)   # macOS
> ```
> The Docker images build with `eclipse-temurin:17` internally, so **image builds are unaffected** by your local JDK.

---

## 2. Enable Kubernetes in Docker Desktop

1. Open **Docker Desktop → Settings**.
2. **Resources → Memory:** set to **at least 12 GB** (16 GB recommended). The default 8 GB is **not enough** to run all the services + databases + Kafka/Redis at once — pods will stay `Pending` with `Insufficient memory`.
3. **Kubernetes →** tick **Enable Kubernetes → Apply & Restart**. Wait until the Kubernetes status dot is green.
4. Verify:
   ```bash
   kubectl config use-context docker-desktop
   kubectl get nodes          # should show one Ready node
   ```

---

## 3. Get the code

```bash
git clone <your-repo-url> BidStream
cd BidStream
```

---

## 4. Create the Kubernetes Secret (not in git)

Secret values are intentionally **not committed**. Create the secret once per cluster:

```bash
kubectl create namespace bidstream --dry-run=client -o yaml | kubectl apply -f -

kubectl create secret generic bidstream-secret -n bidstream \
  --from-literal=DB_PASSWORD='bidstream_secret' \
  --from-literal=JWT_SECRET='change-me-to-a-long-random-32+char-string' \
  --dry-run=client -o yaml | kubectl apply -f -
```

> Use your own strong values in a real deployment. `JWT_SECRET` must be the **same** across services (it signs/verifies login tokens) and at least 32 bytes for HS384.

---

## 5. Build the Docker images

Docker Desktop's Kubernetes uses the **same image store** as Docker, so a local `docker build` is immediately usable by the cluster (manifests use `imagePullPolicy: IfNotPresent`).

```bash
# Live-auction platform (4 services) + the updated gateway
make docker-build-la DOCKER_USERNAME=chaitanya11110
```

(Replace `chaitanya11110` with the image prefix your manifests reference. The frontend has its own image — see step 7 if you want it in-cluster rather than via the dev server.)

---

## 6. Deploy to Kubernetes

```bash
make k8s-deploy        # applies namespace, configmap, postgres, redis, kafka, all services, gateway
kubectl get pods -n bidstream -w
```

Wait until every pod is `1/1 Running` (first start takes ~2-3 min because of the readiness-probe delays). The gateway is a `LoadBalancer` service exposed on **localhost:8080**.

> **Memory still tight?** Run fewer replicas, e.g.
> ```bash
> kubectl scale deployment/la-auction-service --replicas=1 -n bidstream
> ```
> and/or scale down anything you are not demoing.

---

## 7. Run the frontend

```bash
cd frontend
npm install
npm run dev
```

Open **http://localhost:5173**. The Vite dev server proxies `/api` → the gateway on `:8080`. Register a user and you land on the Live Auctions page.

---

## 8. Verify end-to-end

```bash
G=http://localhost:8080
TOK=$(curl -s -X POST $G/api/auth/register -H 'Content-Type: application/json' \
  -d '{"username":"demo","password":"pass123"}' | python3 -c "import sys,json;print(json.load(sys.stdin)['token'])")
curl -s $G/api/live-auctions -H "Authorization: Bearer $TOK"      # list auctions
curl -s -X POST $G/api/bids/1 -H "Authorization: Bearer $TOK" \
  -H 'Content-Type: application/json' -d '{"amount":60}'           # place a bid
curl -s "$G/api/feed/1?sinceSeq=0"                                  # live feed (Kafka)
```

---

## 9. Troubleshooting

| Symptom | Cause / Fix |
|---|---|
| Pods stuck `Pending`, events say `Insufficient memory` | Raise Docker Desktop memory (step 2) or scale replicas down. |
| `CrashLoopBackOff` on a service | Its database pod isn't Ready yet, or Kafka/Redis is down. `kubectl logs <pod> -n bidstream`. |
| Local `mvn` fails with Lombok errors | Wrong JDK — `export JAVA_HOME=$(/usr/libexec/java_home -v 17)`. |
| `kubectl` points at the wrong cluster | `kubectl config use-context docker-desktop`. |
| Gateway `401` on bids | Missing/expired JWT — log in again; ensure `JWT_SECRET` matches across services. |
| HTTP `429` on bids | Working as intended — the gateway rate limiter (5 req/s, burst 10). |

---

## Architecture (live-auction platform)

```
Frontend (5173) → API Gateway (8080, LoadBalancer, Redis rate limiter)
   ├─ /api/auth/**          → la-auth-service   (JWT, la_auth_db)
   ├─ /api/live-auctions/** → la-auction-service(gRPC 9091, @Version, la_auction_db)
   ├─ /api/bids/**          → la-bidding-service(gRPC client + circuit breaker, la_bids_db)
   └─ /api/feed/**          → la-feed-service   (Kafka consumer, la_feed_db)

la-bidding ─gRPC─► la-auction ─Kafka(la.auction-events)─► la-feed
la-auction ─► Redis (cache)         Gateway ─► Redis (rate limit)
```
