# BidStream API Reference

Base URL (Docker Compose): `http://localhost:8080`  
Swagger UI: `http://localhost:{port}/swagger-ui.html` per service (not via gateway)

---

## Bid Request Service — `/api/bid-requests`

### POST /api/bid-requests
Submit a new bid request. Idempotent on `requestId`.

**Request**
```bash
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

**Response — Auction won (200 OK)**
```json
{
  "auctionId": 1,
  "requestId": "req-1001",
  "status": "WON",
  "campaignId": "campaign-104",
  "bidAmount": 2.80,
  "message": "Auction completed successfully"
}
```

**Response — No eligible campaigns (200 OK)**
```json
{
  "auctionId": null,
  "requestId": "req-1001",
  "status": "NO_BID",
  "campaignId": null,
  "bidAmount": null,
  "message": "No eligible campaigns found"
}
```

**Response — Duplicate request (200 OK)**
```json
{
  "auctionId": 1,
  "requestId": "req-1001",
  "status": "WON",
  "campaignId": "campaign-104",
  "bidAmount": 2.80,
  "message": "Auction completed successfully"
}
```
*(same as original — idempotent)*

---

### GET /api/bid-requests/{requestId}
Retrieve a bid request by its `requestId`.

```bash
curl http://localhost:8080/api/bid-requests/req-1001
```

**Response (200 OK)**
```json
{
  "id": 1,
  "requestId": "req-1001",
  "publisherId": "publisher-1",
  "adSlotId": "slot-1",
  "country": "IN",
  "device": "mobile",
  "category": "sports",
  "timestamp": "2024-01-15T10:30:00",
  "status": "COMPLETED"
}
```

---

### GET /health (Bid Request Service)
```bash
curl http://localhost:8001/health
```
```json
{ "status": "UP", "service": "bid-request-service" }
```

---

## Auction Service — `/api/auctions`

### POST /api/auctions
Run an auction for a bid request. Usually called by Bid Request Service, not directly.

```bash
curl -X POST http://localhost:8080/api/auctions \
  -H "Content-Type: application/json" \
  -d '{
    "requestId": "req-1001",
    "publisherId": "publisher-1",
    "country": "IN",
    "device": "mobile",
    "category": "sports"
  }'
```

**Response (200 OK)**
```json
{
  "auctionId": 1,
  "requestId": "req-1001",
  "status": "WON",
  "campaignId": "campaign-104",
  "bidAmount": 2.80,
  "message": "Auction completed successfully"
}
```

---

### GET /api/auctions/{id}
Retrieve an auction record by ID.

```bash
curl http://localhost:8080/api/auctions/1
```

**Response (200 OK)**
```json
{
  "id": 1,
  "requestId": "req-1001",
  "winningCampaignId": "campaign-104",
  "winningBidAmount": 2.80,
  "status": "WON",
  "timestamp": "2024-01-15T10:30:00"
}
```

---

### GET /actuator/health (Auction Service — circuit breaker state)
```bash
curl http://localhost:8002/actuator/health
```
```json
{
  "status": "UP",
  "components": {
    "circuitBreakers": {
      "status": "UP",
      "details": {
        "budgetService": {
          "details": {
            "failureRate": "0.0%",
            "failureRateThreshold": "50.0%",
            "slowCallRate": "0.0%",
            "state": "CLOSED"
          }
        }
      }
    }
  }
}
```

---

## Budget Pacing Service — `/api/budgets`

### GET /api/budgets/{campaignId}/eligibility
Check whether a campaign has remaining budget.

```bash
curl http://localhost:8080/api/budgets/campaign-101/eligibility
```

**Response — Eligible (200 OK)**
```json
{
  "campaignId": "campaign-101",
  "eligible": true,
  "remainingBudget": 850.00,
  "status": "OK"
}
```

**Response — Budget exhausted (200 OK)**
```json
{
  "campaignId": "campaign-101",
  "eligible": false,
  "remainingBudget": 0.00,
  "status": "BUDGET_EXHAUSTED"
}
```

**Response — Circuit breaker fallback (200 OK)**
```json
{
  "campaignId": "campaign-101",
  "eligible": false,
  "remainingBudget": null,
  "status": "DEGRADED"
}
```

---

### POST /api/budgets/{campaignId}/deduct
Deduct a bid amount from campaign's remaining budget.

```bash
curl -X POST http://localhost:8080/api/budgets/campaign-101/deduct \
  -H "Content-Type: application/json" \
  -d '{ "amount": 2.80 }'
```

**Response (200 OK)**
```json
{
  "campaignId": "campaign-101",
  "deducted": 2.80,
  "remainingBudget": 847.20,
  "status": "DEDUCTED"
}
```

---

### GET /api/budgets/{campaignId}
Get full campaign budget details.

```bash
curl http://localhost:8080/api/budgets/campaign-101
```

**Response (200 OK)**
```json
{
  "id": "campaign-101",
  "name": "Campaign Alpha",
  "dailyBudget": 1000.00,
  "remainingBudget": 847.20,
  "active": true
}
```

---

## Impression Service — `/api/impressions`

### GET /api/impressions
Retrieve all logged impression events.

```bash
curl http://localhost:8080/api/impressions
```

**Response (200 OK)**
```json
[
  {
    "id": 1,
    "auctionId": 1,
    "requestId": "req-1001",
    "campaignId": "campaign-104",
    "publisherId": "publisher-1",
    "bidAmount": 2.80,
    "eventTimestamp": "2024-01-15T10:30:00",
    "receivedAt": "2024-01-15T10:30:01"
  }
]
```

---

### GET /api/impressions/campaign/{campaignId}
Retrieve impressions for a specific campaign.

```bash
curl http://localhost:8080/api/impressions/campaign/campaign-104
```

**Response (200 OK)**
```json
[
  {
    "id": 1,
    "auctionId": 1,
    "requestId": "req-1001",
    "campaignId": "campaign-104",
    "publisherId": "publisher-1",
    "bidAmount": 2.80,
    "eventTimestamp": "2024-01-15T10:30:00",
    "receivedAt": "2024-01-15T10:30:01"
  }
]
```

---

## Pre-seeded Campaigns

Both `auction-service` and `budget-pacing-service` seed 10 campaigns at startup via `ApplicationRunner`.

| Campaign ID | Bid Amount | Target Country | Target Device | Target Category | Daily Budget |
|-------------|-----------|----------------|---------------|-----------------|-------------|
| campaign-101 | 1.50 | IN | mobile | sports | 1000.00 |
| campaign-102 | 2.20 | US | desktop | technology | 800.00 |
| campaign-103 | 1.80 | IN | mobile | entertainment | 1200.00 |
| campaign-104 | 2.80 | IN | mobile | sports | 500.00 |
| campaign-105 | 3.50 | US | mobile | technology | 600.00 |
| campaign-106 | 1.20 | null (any) | null (any) | null (any) | 2000.00 |
| campaign-107 | 2.50 | IN | null (any) | sports | 750.00 |
| campaign-108 | 1.90 | null (any) | desktop | null (any) | 900.00 |
| campaign-109 | 4.00 | US | mobile | entertainment | 400.00 |
| campaign-110 | 0.80 | IN | mobile | null (any) | 1500.00 |

**Targeting logic:** `null` means "any value matches". A request for `country=IN, device=mobile, category=sports` would match campaigns 101, 104, 106, 107, 110.
