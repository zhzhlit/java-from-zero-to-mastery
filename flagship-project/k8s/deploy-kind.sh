#!/usr/bin/env bash
set -euo pipefail

mode=${1:-solution}
case "$mode" in
  starter|solution) ;;
  *) echo "Expected starter or solution" >&2; exit 2 ;;
esac
cd "$(dirname "$0")/.."
cluster=course-lab
ns=course-lab
k() { kubectl --context "kind-$cluster" --namespace "$ns" "$@"; }
kind get clusters | grep -Fxq "$cluster" || { echo "Create the course-lab kind cluster first" >&2; exit 1; }
revision=$(git rev-parse HEAD)
build() {
  local image="course-$1:v0.12.2"
  docker build --build-arg "VCS_REF=$revision" -t "$image" "$2/solution"
  kind load docker-image "$image" --name "$cluster"
}
build catalog catalog-service
build web course-manager-web
build gateway course-gateway

k create namespace "$ns"
# Keep generated exercise credentials out of command arguments and source control.
alice=$(openssl rand -hex 24)
bob=$(openssl rand -hex 24)
[[ -n "$alice" && -n "$bob" && "$alice" != "$bob" ]]
printf 'alice=%s\nbob=%s\n' "$alice" "$bob" | k create secret generic learners --from-env-file=/dev/stdin
unset alice bob
k apply -f "k8s/$mode/config.yaml"
k apply -f k8s/workloads/
for service in catalog web gateway; do
  k rollout status "deployment/$service" --timeout=180s
done
k get pods,services,pvc
