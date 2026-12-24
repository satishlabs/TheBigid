#!/usr/bin/env bash
set -euo pipefail
source "$(cd "$(dirname "$0")" && pwd)/lib.sh"

require_cmd docker

echo "==> Starting Docker Compose stack"
docker compose -f "$COMPOSE_FILE" up --build -d --remove-orphans

COMPOSE_BASE="${BIGID_SMOKE_BASE:-http://localhost:8088}"

echo "==> Waiting for Compose health"
for i in $(seq 1 60); do
  ui="$(curl -sS -o /dev/null -w '%{http_code}' --max-time 5 "${COMPOSE_BASE}/" || true)"
  api="$(curl -sS -o /dev/null -w '%{http_code}' --max-time 5 "${COMPOSE_BASE}/api/v1/posts?size=1" || true)"
  if [[ "$ui" == "200" && "$api" == "200" ]]; then
    echo "Compose UI and API are up"
    break
  fi
  if [[ "$i" -eq 60 ]]; then
    docker compose -f "$COMPOSE_FILE" ps
    echo "Compose UI or API did not become ready (ui=${ui:-none} api=${api:-none})" >&2
    exit 1
  fi
  sleep 5
done

"$ROOT/scripts/ci/smoke.sh" compose
