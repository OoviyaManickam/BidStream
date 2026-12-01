#!/usr/bin/env bash
# Circuit breaker demonstration script for BidStream
# Usage: ./scripts/demo-circuit-breaker.sh
# Requires: docker compose services running (docker compose up -d)

set -euo pipefail

GATEWAY="http://localhost:8080"
AUCTION_ACTUATOR="http://localhost:8002/actuator/health"

RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m'

info()    { echo -e "${BLUE}[INFO]${NC} $*"; }
success() { echo -e "${GREEN}[OK]${NC}   $*"; }
warn()    { echo -e "${YELLOW}[WARN]${NC} $*"; }
error()   { echo -e "${RED}[FAIL]${NC} $*"; }

get_cb_state() {
  curl -s "$AUCTION_ACTUATOR" 2>/dev/null \
    | python3 -c "
import sys, json
try:
    d = json.load(sys.stdin)
    state = d['components']['circuitBreakers']['details']['budgetService']['details']['state']
    print(state)
except Exception:
    print('UNKNOWN')
" 2>/dev/null || echo "UNKNOWN"
}

submit_bid() {
  local id="$1"
  curl -s -X POST "$GATEWAY/api/bid-requests" \
    -H "Content-Type: application/json" \
    -d "{\"requestId\":\"$id\",\"publisherId\":\"pub-1\",\"adSlotId\":\"slot-1\",\"country\":\"IN\",\"device\":\"mobile\",\"category\":\"sports\"}" \
    2>/dev/null \
    | python3 -c "
import sys, json
try:
    d = json.load(sys.stdin)
    print(d.get('status', 'ERROR'))
except Exception:
    print('ERROR')
" 2>/dev/null || echo "ERROR"
}

echo ""
echo "=================================================="
echo "  BidStream Circuit Breaker Demonstration"
echo "=================================================="
echo ""

# Phase 1: Baseline
info "Phase 1: Verifying baseline — circuit should be CLOSED"
STATE=$(get_cb_state)
if [ "$STATE" = "CLOSED" ]; then
  success "Circuit breaker is CLOSED (normal operation)"
else
  warn "Circuit breaker state: $STATE (may need a moment to initialize)"
fi

info "Sending baseline bid request..."
RESULT=$(submit_bid "demo-baseline-$$")
if [ "$RESULT" = "WON" ] || [ "$RESULT" = "NO_BID" ]; then
  success "Baseline bid result: $RESULT"
else
  error "Unexpected result: $RESULT — check that all services are running"
  exit 1
fi

echo ""
# Phase 2: Kill Budget Pacing Service
info "Phase 2: Stopping Budget Pacing Service to simulate failure"
docker compose stop budget-pacing-service 2>/dev/null
success "budget-pacing-service stopped"
sleep 2

echo ""
# Phase 3: Trigger circuit breaker
info "Phase 3: Sending 12 requests to trigger circuit breaker (threshold: 50% of 10-call window)"
echo ""

for i in $(seq 1 12); do
  RESULT=$(submit_bid "cb-trigger-${i}-$$")
  printf "  Request %2d: %s\n" "$i" "$RESULT"
  sleep 0.3
done

echo ""
STATE=$(get_cb_state)
if [ "$STATE" = "OPEN" ]; then
  success "Circuit breaker is now OPEN — Budget Pacing Service is isolated"
else
  warn "Circuit breaker state: $STATE — may need a few more requests"
fi

echo ""
info "Verifying fallback behavior (requests while circuit is OPEN)..."
for i in 1 2 3; do
  RESULT=$(submit_bid "cb-open-${i}-$$")
  if [ "$RESULT" = "NO_BID" ]; then
    success "Request $i while OPEN: $RESULT (fallback working correctly)"
  else
    warn "Request $i while OPEN: $RESULT"
  fi
done

echo ""
# Phase 4: Restore service
info "Phase 4: Restarting Budget Pacing Service"
docker compose start budget-pacing-service 2>/dev/null
success "budget-pacing-service started"

info "Waiting 15s for service to become healthy..."
sleep 15

echo ""
info "Waiting 30s for circuit breaker waitDurationInOpenState to expire..."
echo "  (Circuit moves from OPEN → HALF_OPEN after 30s)"
for i in $(seq 30 -5 5); do
  printf "  %ds remaining...\r" "$i"
  sleep 5
done
echo ""

STATE=$(get_cb_state)
info "Circuit breaker state after wait: $STATE"

echo ""
# Phase 5: Recovery
info "Phase 5: Sending probe requests (circuit HALF_OPEN allows 3)"
for i in 1 2 3; do
  RESULT=$(submit_bid "cb-probe-${i}-$$")
  printf "  Probe %d: %s\n" "$i" "$RESULT"
  sleep 1
done

STATE=$(get_cb_state)
if [ "$STATE" = "CLOSED" ]; then
  success "Circuit breaker is CLOSED — system fully recovered!"
else
  warn "Circuit breaker state: $STATE — may need one more probe request"
fi

echo ""
echo "=================================================="
echo "  Demonstration Complete"
echo "=================================================="
echo ""
echo "Summary of states observed:"
echo "  CLOSED   → normal operation"
echo "  OPEN     → Budget Pacing unreachable; fallback returns NO_BID"
echo "  HALF_OPEN → recovering; 3 probe calls; closes on success"
echo ""
echo "Check circuit breaker metrics at any time:"
echo "  curl http://localhost:8002/actuator/health | python3 -m json.tool"
echo ""
