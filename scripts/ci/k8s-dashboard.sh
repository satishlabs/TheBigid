#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
PORT="${K8S_DASHBOARD_PORT:-8443}"

cluster_ready() {
  kubectl cluster-info --request-timeout=8s >/dev/null 2>&1
}

if ! cluster_ready; then
  echo "==> Kubernetes API is unreachable; starting Minikube"
  minikube start --driver=docker
fi

if ! cluster_ready; then
  echo "Kubernetes API is still unreachable" >&2
  exit 1
fi

echo "==> Enabling Kubernetes Dashboard"
minikube addons enable dashboard >/dev/null
minikube addons enable metrics-server >/dev/null || true

kubectl -n kubernetes-dashboard rollout status deployment/kubernetes-dashboard --timeout=180s || \
  kubectl -n kubernetes-dashboard rollout status deployment/dashboard-metrics-scraper --timeout=60s || true

if ! kubectl -n kubernetes-dashboard get serviceaccount bigid-dashboard >/dev/null 2>&1; then
  kubectl -n kubernetes-dashboard create serviceaccount bigid-dashboard
fi
kubectl create clusterrolebinding bigid-dashboard \
  --clusterrole=cluster-admin \
  --serviceaccount=kubernetes-dashboard:bigid-dashboard \
  --dry-run=client -o yaml | kubectl apply -f -

TOKEN="$(kubectl -n kubernetes-dashboard create token bigid-dashboard --duration=24h)"

pkill -f "kubectl -n kubernetes-dashboard port-forward" >/dev/null 2>&1 || true
nohup kubectl -n kubernetes-dashboard port-forward --address 127.0.0.1 svc/kubernetes-dashboard "${PORT}:80" >/tmp/bigid-k8s-dashboard.log 2>&1 &
echo $! >/tmp/bigid-k8s-dashboard.pid
disown || true

for i in $(seq 1 30); do
  if curl -fsS --max-time 2 "http://127.0.0.1:${PORT}/" >/dev/null 2>&1; then
    break
  fi
  sleep 1
done

echo
echo "Kubernetes Dashboard: http://127.0.0.1:${PORT}/"
echo "Open namespace bigid to see the pods."
echo "Dashboard token:"
echo "$TOKEN"
echo
kubectl -n bigid get pods -o wide
