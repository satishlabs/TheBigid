#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
IMAGE_TAG="${IMAGE_TAG:-local}"
IMAGE_REGISTRY="${IMAGE_REGISTRY:-prasadsatish06}"
COMPOSE_FILE="${COMPOSE_FILE:-$ROOT/deploy/docker/docker-compose.yml}"
K8S_DIR="${K8S_DIR:-$ROOT/deploy/k8s}"

image_name() {
  local service="$1"
  if [[ -n "$IMAGE_REGISTRY" ]]; then
    echo "${IMAGE_REGISTRY%/}/bigid-${service}:${IMAGE_TAG}"
  else
    echo "bigid-${service}:${IMAGE_TAG}"
  fi
}

require_cmd() {
  command -v "$1" >/dev/null 2>&1 || {
    echo "Missing required command: $1" >&2
    exit 1
  }
}
