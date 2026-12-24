#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
COMPOSE_FILE="${COMPOSE_FILE:-$ROOT/deploy/docker/docker-compose.yml}"

if ! docker compose -f "$COMPOSE_FILE" ps --status running postgres >/dev/null 2>&1; then
  echo "Compose Postgres is not running. Start it with: make compose-up" >&2
  exit 1
fi

psql() {
  docker compose -f "$COMPOSE_FILE" exec -T postgres psql -U bigid -d bigid "$@"
}

echo "==> Databases"
psql -c '\l'
echo "==> Tables in bigid"
psql -c '\dt'
echo "==> Row counts"
psql -c "
SELECT relname AS table_name, n_live_tup AS row_count
FROM pg_stat_user_tables
ORDER BY relname;
"
echo "==> Users"
psql -c "SELECT id, username, email, user_type, location, country FROM users ORDER BY id;"
echo "==> Posts"
psql -c "SELECT id, title, type, category, location, country, created_by FROM posts ORDER BY id;"
echo
echo "Adminer: http://localhost:8085"
echo "App database browser: http://localhost:8088/admin/database  (login admin / password1)"
