#!/usr/bin/env bash
set -euo pipefail
source "$(cd "$(dirname "$0")" && pwd)/lib.sh"

require_cmd docker

echo "==> Starting Docker Compose stack"
docker compose -f "$COMPOSE_FILE" up --build -d --remove-orphans

COMPOSE_BASE="${BIGID_SMOKE_BASE:-http://localhost:8088}"

echo "==> Waiting for Compose health"
for i in $(seq 1 60); do
  if curl -fsS "${COMPOSE_BASE}/" >/dev/null 2>&1; then
    echo "Compose UI is up"
    break
  fi
  if [[ "$i" -eq 60 ]]; then
    docker compose -f "$COMPOSE_FILE" ps
    echo "Compose UI did not become ready" >&2
    exit 1
  fi
  sleep 5
done

"$ROOT/scripts/ci/smoke.sh" compose
