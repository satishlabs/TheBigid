#!/usr/bin/env bash
set -euo pipefail
source "$(cd "$(dirname "$0")" && pwd)/lib.sh"

require_cmd docker

build_service() {
  local module="$1"
  local jar="$2"
  local service="$3"
  local image
  image="$(image_name "$service")"
  echo "==> Building $image"
  docker build \
    -f "$ROOT/deploy/docker/service.Dockerfile" \
    --build-arg "MODULE=$module" \
    --build-arg "JAR=$jar" \
    -t "$image" \
    -t "$(image_latest "$service")" \
    -t "bigid-${service}:local" \
    "$ROOT"
}

build_service gateway gateway gateway
build_service identity-service identity-service identity
build_service content-service content-service content
build_service social-service social-service social
build_service notification-service notification-service notification

frontend_image="$(image_name frontend)"
echo "==> Building $frontend_image"
docker build \
  -f "$ROOT/deploy/docker/frontend.Dockerfile" \
  -t "$frontend_image" \
  -t "$(image_latest frontend)" \
  -t "bigid-frontend:local" \
  "$ROOT"

if [[ "${PUSH_IMAGES:-false}" == "true" ]]; then
  for service in gateway identity content social notification frontend; do
    docker push "$(image_name "$service")"
    docker push "$(image_latest "$service")"
  done
fi
