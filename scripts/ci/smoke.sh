#!/usr/bin/env bash
set -euo pipefail

TARGET="${1:-compose}"
COMPOSE_BASE="${BIGID_SMOKE_BASE:-http://localhost:8088}"

check() {
  local url="$1"
  local expect="${2:-200}"
  local code=""
  local attempt
  for attempt in $(seq 1 24); do
    code="$(curl -sS -o /tmp/bigid-smoke.out -w '%{http_code}' --max-time 15 "$url" || true)"
    if [[ "$code" == "$expect" ]]; then
      echo "OK $code $url"
      return 0
    fi
    sleep 5
  done
  echo "Smoke check failed: $url expected $expect got ${code:-none}" >&2
  cat /tmp/bigid-smoke.out >&2 || true
  exit 1
}

case "$TARGET" in
  compose)
    check "${COMPOSE_BASE}/" 200
    check "${COMPOSE_BASE}/api/v1/posts?size=1" 200
    check "http://localhost:8085/" 200
    ;;
  k8s)
    kubectl -n bigid get deploy,svc --request-timeout=15s
    kubectl -n bigid port-forward svc/frontend 30088:80 >/tmp/bigid-k8s-pf.log 2>&1 &
    pf_pid=$!
    trap 'kill "$pf_pid" >/dev/null 2>&1 || true' EXIT
    for i in $(seq 1 20); do
      if curl -fsS --max-time 2 http://127.0.0.1:30088/ >/dev/null 2>&1; then
        break
      fi
      sleep 1
    done
    check "http://127.0.0.1:30088/" 200
    check "http://127.0.0.1:30088/api/v1/posts?size=1" 200
    kill "$pf_pid" >/dev/null 2>&1 || true
    ;;
  *)
    echo "Usage: $0 compose|k8s" >&2
    exit 1
    ;;
esac
