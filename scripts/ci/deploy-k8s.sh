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

if command -v minikube >/dev/null 2>&1 && minikube status >/dev/null 2>&1; then
  echo "==> Loading images into Minikube"
  for service in gateway identity content social notification frontend; do
    if docker image inspect "bigid-${service}:${IMAGE_TAG}" >/dev/null 2>&1; then
      minikube image load "bigid-${service}:${IMAGE_TAG}"
    fi
    if docker image inspect "bigid-${service}:local" >/dev/null 2>&1; then
      minikube image load "bigid-${service}:local"
    fi
    if [[ -n "$IMAGE_REGISTRY" ]] && docker image inspect "$(image_name "$service")" >/dev/null 2>&1; then
      minikube image load "$(image_name "$service")"
    fi
  done
  minikube addons enable ingress >/dev/null
fi

echo "==> Setting Kubernetes image tags"
python3 - "$TMP_DIR" "$IMAGE_TAG" "$IMAGE_REGISTRY" <<'PY'
import pathlib, sys
root, tag, registry = sys.argv[1], sys.argv[2], sys.argv[3]
prefix = f"{registry.rstrip('/')}/" if registry else ""
replacements = {
    "bigid-gateway:local": f"{prefix}bigid-gateway:{tag}",
    "bigid-identity:local": f"{prefix}bigid-identity:{tag}",
    "bigid-content:local": f"{prefix}bigid-content:{tag}",
    "bigid-social:local": f"{prefix}bigid-social:{tag}",
    "bigid-notification:local": f"{prefix}bigid-notification:{tag}",
    "bigid-frontend:local": f"{prefix}bigid-frontend:{tag}",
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
