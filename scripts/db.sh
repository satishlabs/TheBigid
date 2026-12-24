#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
COMPOSE_FILE="${COMPOSE_FILE:-$ROOT/deploy/docker/docker-compose.yml}"

if docker compose -f "$COMPOSE_FILE" ps --status running postgres >/dev/null 2>&1; then
  echo "==> Databases"
  docker compose -f "$COMPOSE_FILE" exec -T postgres psql -U bigid -d bigid -c '\l'
  echo "==> Tables in bigid"
  docker compose -f "$COMPOSE_FILE" exec -T postgres psql -U bigid -d bigid -c '\dt'
else
  echo "Compose Postgres is not running. Start it with: make compose-up" >&2
  exit 1
fi
