#!/usr/bin/env bash
set -euo pipefail
source "$(cd "$(dirname "$0")" && pwd)/lib.sh"

require_cmd kubectl

IMAGE_TAG="${IMAGE_TAG:-local}"
TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT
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

cluster_ready() {
  kubectl cluster-info --request-timeout=8s >/dev/null 2>&1
}

if ! cluster_ready; then
  if command -v minikube >/dev/null 2>&1; then
    echo "==> Kubernetes API is unreachable; starting Minikube"
    minikube start --driver=docker --memory=5120 --cpus=4
  else
    echo "Kubernetes is not reachable and minikube is not installed" >&2
    exit 1
  fi
fi

if ! cluster_ready; then
  echo "Kubernetes API is still unreachable after Minikube start" >&2
  kubectl cluster-info --request-timeout=8s || true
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
