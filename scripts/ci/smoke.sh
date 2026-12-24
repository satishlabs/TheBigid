#!/usr/bin/env bash
set -euo pipefail

TARGET="${1:-compose}"
COMPOSE_BASE="${BIGID_SMOKE_BASE:-http://localhost:8088}"

check() {
  local url="$1"
  local expect="${2:-200}"
  local code
  code="$(curl -sS -o /tmp/bigid-smoke.out -w '%{http_code}' --max-time 15 "$url" || true)"
  if [[ "$code" != "$expect" ]]; then
    echo "Smoke check failed: $url expected $expect got ${code:-none}" >&2
    cat /tmp/bigid-smoke.out >&2 || true
    exit 1
  fi
  echo "OK $code $url"
}

case "$TARGET" in
  compose)
    check "${COMPOSE_BASE}/" 200
    check "${COMPOSE_BASE}/api/v1/posts?size=1" 200
    check "http://localhost:8085/" 200
    ;;
  k8s)
    if command -v minikube >/dev/null 2>&1 && minikube status >/dev/null 2>&1; then
      ip="$(minikube ip)"
      check "http://${ip}:30088/" 200
      check "http://${ip}:30088/api/v1/posts?size=1" 200
    else
      kubectl -n bigid get deploy,svc,ingress
    fi
    ;;
  *)
    echo "Usage: $0 compose|k8s" >&2
    exit 1
    ;;
esac
