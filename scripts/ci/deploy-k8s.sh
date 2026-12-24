#!/usr/bin/env bash
set -euo pipefail
source "$(cd "$(dirname "$0")" && pwd)/lib.sh"

require_cmd kubectl

IMAGE_TAG="${IMAGE_TAG:-local}"
TMP_DIR="$(mktemp -d)"
trap 'resume_compose_apps; rm -rf "$TMP_DIR"' EXIT
cp "$K8S_DIR/"*.yaml "$TMP_DIR/"

cat > "$TMP_DIR/kustomization.yaml" <<EOF
apiVersion: kustomize.config.k8s.io/v1beta1
kind: Kustomization
resources:
  - 00-namespace.yaml
  - 01-config.yaml
  - 02-postgres.yaml
  - 03-backend.yaml
  - 04-frontend.yaml
  - 05-ingress.yaml
EOF

COMPOSE_PAUSED=0

cluster_ready() {
  kubectl cluster-info --request-timeout=15s >/dev/null 2>&1
}

wait_for_cluster() {
  local i
  for i in $(seq 1 30); do
    if cluster_ready; then
      return 0
    fi
    sleep 4
  done
  return 1
}

start_existing_minikube() {
  echo "==> Starting the existing Minikube cluster"
  # Existing profiles cannot change memory or CPU. Passing those flags makes
  # minikube start hang or fail, and Jenkins then reports exit 143.
  python3 - <<'PY'
import subprocess, sys
try:
    sys.exit(subprocess.run(["minikube", "start", "--driver=docker"], timeout=180).returncode)
except subprocess.TimeoutExpired:
    print("minikube start timed out", file=sys.stderr)
    sys.exit(124)
PY
}

pause_compose_apps() {
  if command -v docker >/dev/null 2>&1 && [[ -f "$COMPOSE_FILE" ]]; then
    echo "==> Pausing Compose app services so Minikube can recover"
    docker compose -f "$COMPOSE_FILE" stop frontend gateway content-service identity-service social-service notification-service kafka >/dev/null || true
    COMPOSE_PAUSED=1
  fi
}

resume_compose_apps() {
  if [[ "$COMPOSE_PAUSED" == "1" ]]; then
    echo "==> Restoring Compose app services"
    docker compose -f "$COMPOSE_FILE" up -d >/dev/null || true
    COMPOSE_PAUSED=0
  fi
}

if ! cluster_ready; then
  if command -v minikube >/dev/null 2>&1; then
    echo "==> Kubernetes API is unreachable; recovering Minikube"
    pause_compose_apps
    start_existing_minikube || true
    wait_for_cluster || true
  else
    echo "Kubernetes is not reachable and minikube is not installed" >&2
    exit 1
  fi
fi

if ! cluster_ready; then
  echo "Kubernetes API is still unreachable after Minikube start" >&2
  kubectl cluster-info --request-timeout=15s || true
  resume_compose_apps
  exit 1
fi

minikube_ready() {
  python3 - <<'PY'
import subprocess, sys
try:
    sys.exit(subprocess.run(["minikube", "status"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=20).returncode)
except Exception:
    sys.exit(1)
PY
}

if command -v minikube >/dev/null 2>&1 && minikube_ready; then
  echo "==> Loading images into Minikube"
  for service in gateway identity content social notification frontend; do
    image="$(image_name "$service")"
    if docker image inspect "$image" >/dev/null 2>&1; then
      echo "Loading $image"
      minikube image load "$image"
    elif docker image inspect "bigid-${service}:local" >/dev/null 2>&1; then
      echo "Loading bigid-${service}:local"
      minikube image load "bigid-${service}:local"
    else
      echo "Missing image for $service" >&2
      exit 1
    fi
  done
  minikube addons enable ingress >/dev/null
  minikube addons enable dashboard >/dev/null || true
fi

echo "==> Setting Kubernetes image tags"
python3 - "$TMP_DIR" "$IMAGE_TAG" "$IMAGE_REGISTRY" <<'PY'
import pathlib, sys
root, tag, registry = sys.argv[1], sys.argv[2], sys.argv[3]
replacements = {
    "bigid-gateway:local": f"{registry}:gateway-{tag}",
    "bigid-identity:local": f"{registry}:identity-{tag}",
    "bigid-content:local": f"{registry}:content-{tag}",
    "bigid-social:local": f"{registry}:social-{tag}",
    "bigid-notification:local": f"{registry}:notification-{tag}",
    "bigid-frontend:local": f"{registry}:frontend-{tag}",
}
for path in pathlib.Path(root).glob("*.yaml"):
    text = path.read_text()
    for old, new in replacements.items():
        text = text.replace(old, new)
    path.write_text(text)
PY

echo "==> Applying Kubernetes manifests"
kubectl apply -f "$TMP_DIR/00-namespace.yaml"
kubectl apply -k "$TMP_DIR"

echo "==> Waiting for BIGID workloads"
kubectl -n bigid rollout status statefulset/postgres --timeout=180s
kubectl -n bigid rollout status deployment/kafka --timeout=180s
kubectl -n bigid rollout status deployment/content-service --timeout=300s
kubectl -n bigid rollout status deployment/identity-service --timeout=300s
kubectl -n bigid rollout status deployment/social-service --timeout=300s
kubectl -n bigid rollout status deployment/notification-service --timeout=300s
kubectl -n bigid rollout status deployment/backend --timeout=300s
kubectl -n bigid rollout status deployment/frontend --timeout=180s

"$ROOT/scripts/ci/smoke.sh" k8s
resume_compose_apps
