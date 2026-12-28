#!/usr/bin/env bash
set -euo pipefail

module=${1:-solution}
case "$module" in
  starter|solution) ;;
  *) echo "Expected starter or solution" >&2; exit 2 ;;
esac
cd "$(dirname "$0")"
revision=$(git rev-parse HEAD)
image="java-mastery-catalog:check-${revision}-$$"
container=
built=false
cleanup() {
  result=$?
  if [[ -n "$container" ]]; then
    if [[ $result -ne 0 ]]; then docker logs "$container" >&2 || result=1; fi
    docker rm -f "$container" >/dev/null || result=1
  fi
  if [[ $built == true ]]; then docker image rm "$image" >/dev/null || result=1; fi
  exit "$result"
}
trap cleanup EXIT

docker build --build-arg "VCS_REF=$revision" --tag "$image" "$module"
built=true
test "$(docker image inspect --format '{{index .Config.Labels "org.opencontainers.image.revision"}}' "$image")" = "$revision"
container=$(docker run --detach --read-only --tmpfs /tmp:rw,nosuid,nodev,size=64m \
  --cap-drop ALL --security-opt no-new-privileges --memory 512m --cpus 1 --pids-limit 128 \
  --publish 127.0.0.1::8080 "$image")
test "$(docker exec "$container" id -u)" = 10001
test "$(docker exec "$container" stat -c '%a' /app/application.jar)" = 444
port=$(docker container inspect --format '{{(index (index .NetworkSettings.Ports "8080/tcp") 0).HostPort}}' "$container")
base="http://127.0.0.1:$port"
for attempt in {1..40}; do
  if curl -fs --max-time 2 "$base/actuator/health/readiness" | jq -e '.status == "UP"' >/dev/null; then
    break
  fi
  sleep 1
done
curl -fsS --max-time 3 "$base/actuator/health/readiness" | jq -e '.status == "UP"'
curl -fsS --max-time 3 "$base/actuator/health/liveness" | jq -e '.status == "UP"'
curl -fsS --max-time 3 "$base/catalog/courses/JAVA-CORE" | jq -e '.code == "JAVA-CORE" and (.lessons | length) == 3'
test "$(curl -sS --max-time 3 -o /dev/null -w '%{http_code}' "$base/actuator/env")" = 404
echo "Verified catalog image for $revision"
