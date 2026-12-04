#!/usr/bin/env bash
# Start all BidStream live-auction services for local development.
# Jenkins occupies :8080 so the gateway runs on :8081; vite.config.ts proxies there.

set -e

export JAVA_HOME=/opt/homebrew/opt/openjdk@21
export PATH="$JAVA_HOME/bin:/opt/homebrew/bin:$PATH"

ROOT="$(cd "$(dirname "$0")" && pwd)"
LOGS="$ROOT/.dev-logs"
mkdir -p "$LOGS"

echo "→ JAVA_HOME: $JAVA_HOME  ($(java -version 2>&1 | head -1))"

start() {
  local name=$1 dir=$2; shift 2
  echo "Starting $name ..."
  cd "$ROOT/services/$dir"
  nohup mvn -q spring-boot:run "$@" > "$LOGS/$name.log" 2>&1 &
  echo $! > "$LOGS/$name.pid"
  cd "$ROOT"
}

start auth-service        auth-service
start live-auction-service live-auction-service
start bidding-service     bidding-service
start feed-service        feed-service
start notification-service notification-service
start api-gateway         api-gateway -Dspring-boot.run.jvmArguments="-Dserver.port=8081"

echo ""
echo "All 6 services starting — logs in .dev-logs/"
echo "Services take ~60-90s to boot (first build: longer)."
echo ""
echo "Watch a service:  tail -f .dev-logs/api-gateway.log"
echo "Check all ports:  lsof -iTCP -sTCP:LISTEN -P | grep -E '808[1-9]|8085|8086|8087|8088|8089'"
echo ""
echo "Frontend:  cd frontend && npm run dev   →  http://localhost:5173"
