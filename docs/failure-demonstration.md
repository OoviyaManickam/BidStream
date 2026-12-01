# Failure Demonstration Guide

This guide walks through two demonstrations required by the assignment:
1. **Circuit Breaker** — Auction Service degrades gracefully when Budget Pacing Service is unavailable
2. **Self-Healing** — Kubernetes automatically restores Auction Service pods when deleted

---

## Prerequisites

```bash
# Start all services
docker compose up --build -d

# Wait for health checks (about 60-90s on first run)
docker compose ps   # all services should show "healthy" or "running"
```

---

## Demonstration 1: Circuit Breaker

### What We Are Demonstrating

The Auction Service calls the Budget Pacing Service synchronously to check campaign eligibility before selecting a winner. When Budget Pacing becomes unavailable, the circuit breaker protects the Auction Service from hanging connections and cascading failures.

**Expected states:**
- **CLOSED** (normal): requests flow through, failures are tracked
- **OPEN** (degraded): Budget Pacing is unreachable; fallback returns `eligible=false` for all campaigns; Auction Service returns `NO_BID` without attempting network calls
- **HALF_OPEN** (recovering): 3 probe requests allowed; if they succeed, circuit closes

**Configuration in `auction-service/src/main/resources/application.yml`:**
```yaml
resilience4j.circuitbreaker.instances.budgetService:
  slidingWindowSize: 10
  failureRateThreshold: 50
  waitDurationInOpenState: 30s
  permittedNumberOfCallsInHalfOpenState: 3
```

---

### Step-by-Step

**Step 1: Confirm baseline — circuit is CLOSED**

```bash
curl -s http://localhost:8002/actuator/health | python3 -m json.tool
```

Look for `"state": "CLOSED"` under `circuitBreakers.budgetService`.

**Step 2: Send a successful bid request**

```bash
curl -s -X POST http://localhost:8080/api/bid-requests \
  -H "Content-Type: application/json" \
  -d '{"requestId":"demo-baseline","publisherId":"pub-1","adSlotId":"s1","country":"IN","device":"mobile","category":"sports"}' \
  | python3 -m json.tool
```

Expected: `"status": "WON"` with a winning campaign and bid amount.

**Step 3: Stop Budget Pacing Service**

```bash
docker compose stop budget-pacing-service
echo "Budget Pacing Service is now DOWN"
```

**Step 4: Send 10+ requests to trigger the circuit breaker**

The circuit trips when failure rate exceeds 50% over a 10-call sliding window (5 failures out of 10).

```bash
for i in {1..12}; do
  RESPONSE=$(curl -s -X POST http://localhost:8080/api/bid-requests \
    -H "Content-Type: application/json" \
    -d "{\"requestId\":\"cb-test-$i\",\"publisherId\":\"p1\",\"adSlotId\":\"s1\",\"country\":\"IN\",\"device\":\"mobile\",\"category\":\"sports\"}")
  echo "Request $i: $(echo $RESPONSE | python3 -c 'import sys,json; d=json.load(sys.stdin); print(d.get(\"status\",\"ERROR\"))')"
  sleep 0.5
done
```

You will see: requests 1-9 return `NO_BID` (Budget Service unreachable, all campaigns return ineligible). After ~5+ failures, the circuit opens.

**Step 5: Confirm circuit is OPEN**

```bash
curl -s http://localhost:8002/actuator/health | python3 -m json.tool
```

Look for `"state": "OPEN"`. Now all calls to Budget Service return the fallback immediately without a network attempt — the system is in controlled degradation, not full failure.

**Step 6: Restart Budget Pacing Service**

```bash
docker compose start budget-pacing-service

# Wait for it to become healthy
echo "Waiting for Budget Pacing to restart..."
sleep 15

# Check health
curl -s http://localhost:8003/health
```

**Step 7: Wait 30 seconds for circuit to move to HALF_OPEN**

After `waitDurationInOpenState` (30s), the circuit moves to HALF_OPEN and allows 3 probe requests.

```bash
sleep 30
echo "Circuit should now be HALF_OPEN"
```

**Step 8: Send probe requests — circuit closes**

```bash
for i in {1..3}; do
  curl -s -X POST http://localhost:8080/api/bid-requests \
    -H "Content-Type: application/json" \
    -d "{\"requestId\":\"probe-$i\",\"publisherId\":\"p1\",\"adSlotId\":\"s1\",\"country\":\"IN\",\"device\":\"mobile\",\"category\":\"sports\"}" \
    | python3 -c 'import sys,json; d=json.load(sys.stdin); print(f"Probe {'"'"'$i'"'"'}: {d.get(\"status\")}")'
  sleep 1
done

# Confirm CLOSED
curl -s http://localhost:8002/actuator/health | python3 -m json.tool
```

Look for `"state": "CLOSED"`. System has fully recovered.

---

### What to Report

| Observation | Expected |
|-------------|----------|
| Circuit state before Budget Pacing stops | CLOSED |
| Response when circuit is OPEN | `{"status": "NO_BID", ...}` — not a 500 error |
| Circuit state 30s after Budget Pacing stops | OPEN |
| Response time when OPEN vs CLOSED | OPEN is faster — no network call |
| Circuit state after Budget Pacing restarts + 3 probes | CLOSED |

---

## Demonstration 2: Kubernetes Self-Healing

### What We Are Demonstrating

Kubernetes Deployments declare a desired replica count. The ReplicaSet controller continuously reconciles actual vs desired state. When a pod is deleted or crashes, the controller immediately schedules a replacement.

The Auction Service has `replicas: 3` (more than other services at 2) to demonstrate this.

---

### Prerequisites

```bash
# Apply all k8s manifests (requires a running cluster — minikube, k3s, or kind)
make k8s-deploy

# Verify all pods are running
kubectl get pods -n bidstream
```

Expected output:
```
NAME                                      READY   STATUS    RESTARTS   AGE
api-gateway-xxx                           1/1     Running   0          2m
bid-request-service-xxx                   1/1     Running   0          2m
auction-service-xxx-1                     1/1     Running   0          2m
auction-service-xxx-2                     1/1     Running   0          2m
auction-service-xxx-3                     1/1     Running   0          2m
budget-pacing-service-xxx                 1/1     Running   0          2m
impression-service-xxx                    1/1     Running   0          2m
...
```

---

### Step-by-Step

**Step 1: Open a watch terminal**

```bash
# Terminal 1 — keep this running throughout the demo
kubectl get pods -n bidstream -w
```

**Step 2: Identify an Auction Service pod**

```bash
# Terminal 2
kubectl get pods -n bidstream -l app=auction-service
```

Copy one pod name, e.g. `auction-service-7d9f8b6c4-xk2p9`.

**Step 3: Send traffic to prove the service is up**

```bash
kubectl port-forward svc/api-gateway 8080:8080 -n bidstream &

curl -X POST http://localhost:8080/api/bid-requests \
  -H "Content-Type: application/json" \
  -d '{"requestId":"heal-test-1","publisherId":"p1","adSlotId":"s1","country":"IN","device":"mobile","category":"sports"}'
```

**Step 4: Delete the pod**

```bash
# Terminal 2
kubectl delete pod auction-service-7d9f8b6c4-xk2p9 -n bidstream
```

**Step 5: Watch Terminal 1**

You will see (within seconds):
```
auction-service-7d9f8b6c4-xk2p9   1/1     Running     0          5m
auction-service-7d9f8b6c4-xk2p9   1/1     Terminating 0          5m
auction-service-7d9f8b6c4-ab3c8   0/1     Pending     0          0s
auction-service-7d9f8b6c4-ab3c8   0/1     ContainerCreating  0   1s
auction-service-7d9f8b6c4-ab3c8   0/1     Running     0          8s
auction-service-7d9f8b6c4-ab3c8   1/1     Running     0          35s   ← readiness probe passes
```

The pod count never drops below 2 running pods during the transition (there are 3 replicas; deleting one still leaves 2). The new pod becomes ready when `/health` returns 200.

**Step 6: Prove traffic continued uninterrupted**

```bash
curl -X POST http://localhost:8080/api/bid-requests \
  -H "Content-Type: application/json" \
  -d '{"requestId":"heal-test-2","publisherId":"p1","adSlotId":"s1","country":"IN","device":"mobile","category":"sports"}'
```

Requests succeed throughout — traffic was routed to the remaining 2 healthy replicas while the replacement started up.

---

### Why This Works

1. **ReplicaSet controller** runs in the Kubernetes control plane and watches the current state
2. **Pod deletion** changes current replica count from 3 to 2
3. Controller reconciles: 2 actual ≠ 3 desired → schedule new pod
4. **Readiness probe** (`GET /health` every 10s, 3 consecutive successes required) gates traffic to new pod
5. **Service load balancer** (kube-proxy + iptables rules) automatically removes the terminating pod's endpoint and adds the new pod's endpoint when it becomes ready

The key insight: **desired state is declared, not programmed**. The engineer does not write "if pod dies, start a new one." They declare "I want 3 replicas" and the system enforces it continuously.

---

### What to Report

| Observation | Expected |
|-------------|----------|
| Replica count before deletion | 3 Running |
| Replica count immediately after deletion | 2 Running + 1 Terminating/Pending |
| Time to new pod Running | ~5-10 seconds |
| Time to new pod Ready (passes readiness probe) | ~30-45 seconds (startup + 3× health check) |
| Requests during pod deletion | Succeed — served by remaining 2 replicas |
| Final replica count | 3 Running |
