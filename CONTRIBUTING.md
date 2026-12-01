# Contributing to BidStream

## Project Structure

Each service is a standalone Spring Boot Maven project. Changes to one service do not affect others.

```
services/
├── bid-request-service/   # pom.xml, src/, Dockerfile
├── auction-service/
├── budget-pacing-service/
├── impression-service/
└── api-gateway/
```

## Running Locally

```bash
# Full stack via Docker Compose
cp .env.example .env
docker compose up --build

# Single service (requires infra running)
cd services/auction-service
./mvnw spring-boot:run
```

## Running Tests

```bash
# All services
make test

# Single service
cd services/auction-service
./mvnw test
```

## Adding a New Feature

1. Implement the feature in the relevant service only
2. If a new inter-service call is needed, add it as REST (synchronous) or Kafka (asynchronous) based on whether the caller needs an immediate answer
3. Each service's `application.yml` must not reference another service's internal port or database — use env vars from `.env.example`
4. Update `docs/api.md` if any endpoint signature changes

## Environment Variables

All environment variables are documented in `.env.example`. The Docker Compose file and Kubernetes ConfigMap both derive from these definitions. Do not hardcode values in `application.yml`.
