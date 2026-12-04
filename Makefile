DOCKER_USERNAME ?= bidstream

.PHONY: build up down push k8s-deploy k8s-delete demo-cb demo-heal logs clean

## ── Local Build ───────────────────────────────────────────────────────
build:
	@echo "Building all services..."
	cd services/bid-request-service && mvn package -DskipTests -q
	cd services/auction-service && mvn package -DskipTests -q
	cd services/budget-pacing-service && mvn package -DskipTests -q
	cd services/impression-service && mvn package -DskipTests -q
	cd services/api-gateway && mvn package -DskipTests -q
	@echo "Build complete."

## ── Docker Compose ────────────────────────────────────────────────────
up:
	cp -n .env.example .env 2>/dev/null || true
	docker compose up --build -d
	@echo "All services starting. Check with: make logs"

down:
	docker compose down -v

logs:
	docker compose logs -f --tail=50

## ── Docker images for the Live-Auction platform (K8s) ─────────────────
## Docker builds use eclipse-temurin:17 internally, so they are unaffected by
## a newer local JDK. Builds the 4 new services + the updated gateway.
docker-build-la:
	docker build -t $(DOCKER_USERNAME)/auth-service:1.0.0 services/auth-service
	docker build -t $(DOCKER_USERNAME)/live-auction-service:1.0.0 services/live-auction-service
	docker build -t $(DOCKER_USERNAME)/bidding-service:1.0.0 services/bidding-service
	docker build -t $(DOCKER_USERNAME)/feed-service:1.0.0 services/feed-service
	docker build -t $(DOCKER_USERNAME)/notification-service:1.0.0 services/notification-service
	docker build -t $(DOCKER_USERNAME)/api-gateway:1.0.0 services/api-gateway
	@echo "Live-auction images built."

## ── Docker Hub Registry ───────────────────────────────────────────────
push:
	docker push $(DOCKER_USERNAME)/bid-request-service:1.0.0
	docker push $(DOCKER_USERNAME)/auction-service:1.0.0
	docker push $(DOCKER_USERNAME)/budget-pacing-service:1.0.0
	docker push $(DOCKER_USERNAME)/impression-service:1.0.0
	docker push $(DOCKER_USERNAME)/api-gateway:1.0.0
	docker push $(DOCKER_USERNAME)/auth-service:1.0.0
	docker push $(DOCKER_USERNAME)/live-auction-service:1.0.0
	docker push $(DOCKER_USERNAME)/bidding-service:1.0.0
	docker push $(DOCKER_USERNAME)/feed-service:1.0.0
	docker push $(DOCKER_USERNAME)/notification-service:1.0.0

## Push only the live-auction platform (5 services + gateway)
push-la:
	docker push $(DOCKER_USERNAME)/auth-service:1.0.0
	docker push $(DOCKER_USERNAME)/live-auction-service:1.0.0
	docker push $(DOCKER_USERNAME)/bidding-service:1.0.0
	docker push $(DOCKER_USERNAME)/feed-service:1.0.0
	docker push $(DOCKER_USERNAME)/notification-service:1.0.0
	docker push $(DOCKER_USERNAME)/api-gateway:1.0.0
	@echo "Live-auction images pushed."

build-push: up push

## ── Kubernetes ────────────────────────────────────────────────────────
k8s-deploy:
	kubectl apply -f k8s/namespace.yaml
	kubectl apply -f k8s/configmap.yaml
	kubectl apply -f k8s/secret.yaml
	kubectl apply -f k8s/postgres/
	kubectl apply -f k8s/redis/
	kubectl apply -f k8s/kafka/
	@echo "Waiting 30s for infra..."
	sleep 30
	kubectl apply -f k8s/bid-request-service/
	kubectl apply -f k8s/budget-pacing-service/
	kubectl apply -f k8s/impression-service/
	kubectl apply -f k8s/auction-service/
	kubectl apply -f k8s/auth-service/
	kubectl apply -f k8s/live-auction-service/
	kubectl apply -f k8s/bidding-service/
	kubectl apply -f k8s/feed-service/
	kubectl apply -f k8s/notification-service/
	kubectl apply -f k8s/api-gateway/
	@echo "Deployment complete. Run: kubectl get pods -n bidstream"

k8s-delete:
	kubectl delete -f k8s/ --recursive --ignore-not-found
	kubectl delete namespace bidstream --ignore-not-found

k8s-status:
	kubectl get pods,svc,pvc -n bidstream

## ── Demo ──────────────────────────────────────────────────────────────
## Circuit breaker lives in bidding-service (:8087), wrapping its gRPC call to
## live-auction-service. For the full automated demo with metrics run:
##     GW=http://localhost:8081 bash scripts/showcase-test.sh   (Phase 8)
demo-cb:
	@echo "=== Circuit Breaker Demo — live platform ==="
	@echo "bidding-service (:8087) --gRPC--> live-auction-service (:9091), Resilience4j breaker 'auctionService'"
	@echo ""
	@echo "Current breaker state:"
	@curl -s http://localhost:8087/actuator/circuitbreakers | jq '.circuitBreakers.auctionService.state' 2>/dev/null || echo "  (bidding-service not reachable on :8087 — start the platform first)"
	@echo ""
	@echo "Fully automated demo (trips OPEN, restarts dependency, measures auto-recovery to CLOSED):"
	@echo "    GW=http://localhost:8081 bash scripts/showcase-test.sh"
	@echo ""
	@echo "Manual steps:"
	@echo "  1. Kill dependency:  kubectl scale deployment live-auction-service --replicas=0 -n bidstream"
	@echo "                       (compose: docker compose stop live-auction-service)"
	@echo "  2. POST /api/bids/<id> 5+ times  ->  HTTP 503 {\"status\":\"DEGRADED\"} (fast-fail)"
	@echo "  3. Restore:          kubectl scale deployment live-auction-service --replicas=2 -n bidstream"
	@echo "                       breaker auto-moves OPEN -> HALF_OPEN -> CLOSED (~30s + 3 probes)"

demo-heal:
	@echo "=== Kubernetes Self-Healing Demo — live-auction-service ==="
	@echo "Watch in another terminal: kubectl get pods -n bidstream -l app=live-auction-service -w"
	@POD=$$(kubectl get pods -n bidstream -l app=live-auction-service -o jsonpath='{.items[0].metadata.name}'); \
	echo "Deleting pod: $$POD"; \
	kubectl delete pod $$POD -n bidstream; \
	echo "Pod deleted. The ReplicaSet schedules a replacement immediately; the other replica keeps serving traffic."

clean:
	docker compose down -v --remove-orphans
	docker system prune -f
