#!/usr/bin/env bash
# Test and production environments on a local k3d cluster, deployed by Argo CD.
#   scripts/lab.sh up          create the cluster and deploy the test environment
#   scripts/lab.sh release     sync production, as a person does in Argo CD
#   scripts/lab.sh rollout     restart production under load, and fail if a request fails
#   scripts/lab.sh failures    break five deployments, and check that diagnose.py finds each cause
#   scripts/lab.sh down        delete the cluster
# Argo CD reads the charts from GitHub: REVISION selects a pushed branch (default: main).
set -euo pipefail
cd "$(dirname "$0")/.."

CLUSTER=orchestrix
PORT=8088
ARGOCD_VERSION=v3.4.2
IMAGE=ghcr.io/ravanismayilov/orchestrix
# Every call names the context, so this never touches another cluster.
CONTEXT=${CONTEXT:-k3d-$CLUSTER}
kube() { kubectl --context "$CONTEXT" "$@"; }
tag() { sed -n 's/^  tag: //p' "deploy/environments/$1.yaml"; }
random() { openssl rand -hex 24; }

prepare_namespace() {
  kube create namespace "$1" --dry-run=client -o yaml | kube apply -f -
  kube get secret orchestrix -n "$1" >/dev/null 2>&1 ||
    kube create secret generic orchestrix -n "$1" \
      --from-literal=DB_PASSWORD="$(random)" --from-literal=RABBITMQ_PASSWORD="$(random)" \
      --from-literal=REDIS_PASSWORD="$(random)" --from-literal=JWT_SECRET="$(random)"
  kube apply -n "$1" -f deploy/lab/services.yaml
}

wait_for_app() {
  kube wait -n argocd "application/orchestrix-$1" --for=jsonpath='{.status.sync.status}'=Synced --timeout=180s
  kube rollout status -n "orchestrix-$1" deployment/orchestrix --timeout=300s
  kube wait -n argocd "application/orchestrix-$1" --for=jsonpath='{.status.health.status}'=Healthy --timeout=120s
  # The ingress controller learns the route some seconds after the pods are ready.
  curl --fail --silent --output /dev/null --retry 30 --retry-delay 2 --retry-all-errors \
    "http://$(host "$1"):$PORT/readyz"
}

up() {
  k3d cluster list "$CLUSTER" >/dev/null 2>&1 ||
    k3d cluster create "$CLUSTER" --port "$PORT:80@loadbalancer" --wait

  docker build --tag "$IMAGE:$(tag test)" .
  docker tag "$IMAGE:$(tag test)" "$IMAGE:$(tag prod)"
  k3d image import --cluster "$CLUSTER" "$IMAGE:$(tag test)" "$IMAGE:$(tag prod)"

  prepare_namespace orchestrix-test
  prepare_namespace orchestrix-prod
  kube create namespace argocd --dry-run=client -o yaml | kube apply -f -
  # Server-side, because the ApplicationSet definition is too large for the annotation of a normal apply.
  kube apply -n argocd --server-side --force-conflicts \
    -f "https://raw.githubusercontent.com/argoproj/argo-cd/$ARGOCD_VERSION/manifests/install.yaml" >/dev/null
  kube wait -n argocd deployment --all --for=condition=Available --timeout=300s
  sed "s|targetRevision: main|targetRevision: ${REVISION:-main}|" deploy/argocd/environments.yaml | kube apply -f -

  until kube get -n argocd application/orchestrix-test >/dev/null 2>&1; do sleep 2; done
  wait_for_app test
  echo "test: http://$(host test):$PORT/swagger-ui.html"
}

host() { sed -n 's/^  host: //p' "deploy/environments/$1.yaml"; }

release() {
  kube patch -n argocd application/orchestrix-prod --type merge \
    --patch '{"operation": {"initiatedBy": {"username": "lab.sh"}, "sync": {}}}'
  wait_for_app prod
}

rollout() {
  local results
  results=$(mktemp)
  kube rollout restart -n orchestrix-prod deployment/orchestrix
  kube rollout status -n orchestrix-prod deployment/orchestrix --timeout=300s >/dev/null &
  local rollout=$!
  while kill -0 "$rollout" 2>/dev/null; do
    curl --silent --output /dev/null --max-time 5 --write-out '%{http_code}\n' \
      --header "Host: $(host prod)" "http://127.0.0.1:$PORT/readyz" >>"$results" || true
    sleep 0.05
  done
  wait "$rollout"
  echo "answers during the rollout:"
  sort "$results" | uniq -c
  ! grep -qv '^200$' "$results"
}

failures() {
  local namespace=orchestrix-failures failed=0 found
  prepare_namespace "$namespace"
  kube wait -n "$namespace" deployment --all --for=condition=Available --timeout=180s
  kube create secret generic wrong-password -n "$namespace" --dry-run=client -o yaml \
    --from-literal=DB_PASSWORD=wrong --from-literal=JWT_SECRET="$(random)" | kube apply -f -

  broken() {
    helm upgrade --install "$1" deploy/chart --kube-context "$CONTEXT" --namespace "$namespace" \
      --values deploy/environments/test.yaml --set ingress.enabled=false "${@:2}" >/dev/null
  }
  broken image --set image.tag=does-not-exist
  broken config --set secretName=does-not-exist
  broken scheduling --set resources.requests.cpu=1000
  broken memory --set resources.requests.memory=128Mi --set resources.limits.memory=128Mi
  broken crash --set secretName=wrong-password

  for _ in $(seq 30); do
    found=$(scripts/diagnose.py "$namespace" --context "$CONTEXT" || true)
    failed=0
    for cause in image config scheduling memory crash; do
      grep -q "^${cause^^} *$cause-" <<<"$found" || failed=1
    done
    grep -q 'password authentication failed' <<<"$found" || failed=1
    [ "$failed" = 1 ] || break
    sleep 5
  done
  echo "$found"
  kube delete namespace "$namespace" --wait=false
  return "$failed"
}

case "${1:-}" in
  up | release | rollout | failures) "$1" ;;
  down) k3d cluster delete "$CLUSTER" ;;
  *)
    sed -n '2,8s/^# \{0,1\}//p' "$0"
    exit 2
    ;;
esac
