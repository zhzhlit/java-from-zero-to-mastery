#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
k() { kubectl --context kind-course-lab --namespace course-lab "$@"; }
work=$(mktemp -d)
forward=
cleanup() {
  if [[ -n "$forward" ]]; then
    kill "$forward" 2>/dev/null || true
    wait "$forward" 2>/dev/null || true
  fi
  rm -f "$work/port.log"
  rmdir "$work"
}
trap cleanup EXIT

for service in catalog web gateway; do
  k rollout status "deployment/$service" --timeout=90s
done
test "$(k get pvc progress -o jsonpath='{.status.phase}')" = Bound
kubectl --context kind-course-lab -n course-lab port-forward --address 127.0.0.1 service/gateway :18080 > "$work/port.log" 2>&1 &
forward=$!
for attempt in {1..60}; do
  port=$(sed -nE 's/^Forwarding from 127\.0\.0\.1:([0-9]+) .*/\1/p' "$work/port.log")
  if [[ -n "$port" ]]; then break; fi
  if ! kill -0 "$forward" 2>/dev/null; then break; fi
  sleep 1
done
if [[ -z "$port" ]]; then
  cat "$work/port.log" >&2
  exit 1
fi
node verify.mjs "$port"
