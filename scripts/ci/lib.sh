#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
IMAGE_TAG="${IMAGE_TAG:-local}"
IMAGE_REGISTRY="${IMAGE_REGISTRY:-prasadsatish06/thebigid}"
COMPOSE_FILE="${COMPOSE_FILE:-$ROOT/deploy/docker/docker-compose.yml}"
K8S_DIR="${K8S_DIR:-$ROOT/deploy/k8s}"

image_name() {
  local service="$1"
  echo "${IMAGE_REGISTRY}:${service}-${IMAGE_TAG}"
}

image_latest() {
  local service="$1"
  echo "${IMAGE_REGISTRY}:${service}-latest"
}

require_cmd() {
  command -v "$1" >/dev/null 2>&1 || {
    echo "Missing required command: $1" >&2
    exit 1
  }
}
