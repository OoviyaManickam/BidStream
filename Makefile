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
demo-cb:
	@echo "=== Circuit Breaker Demo ==="
	@echo "1. Sending healthy bid request..."
	curl -s -X POST http://localhost:8080/api/bid-requests \
	  -H "Content-Type: application/json" \
	  -d '{"requestId":"req-demo-001","publisherId":"pub-1","adSlotId":"slot-1","country":"IN","device":"mobile","category":"sports"}' | python3 -m json.tool
	@echo ""
	@echo "2. Stop budget service: docker compose stop budget-pacing-service"
	@echo "3. Run: scripts/demo-circuit-breaker.sh"

demo-heal:
	@echo "=== Kubernetes Self-Healing Demo ==="
	@echo "Watching pods (open in separate terminal: kubectl get pods -n bidstream -w)"
	@POD=$$(kubectl get pods -n bidstream -l app=auction-service -o jsonpath='{.items[0].metadata.name}'); \
	echo "Deleting pod: $$POD"; \
	kubectl delete pod $$POD -n bidstream; \
	echo "Pod deleted. Kubernetes will recreate it automatically."

clean:
	docker compose down -v --remove-orphans
	docker system prune -f
