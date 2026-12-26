#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"
project="course-review-$(date +%s)-$$"
export COURSE_GATEWAY_PORT=0
compose() { docker compose -f compose.yml -p "$project" "$@"; }
cleanup() {
  result=$?
  if [[ $result -ne 0 ]]; then compose logs --tail 50 >&2 || result=1; fi
  compose down --volumes --rmi local || result=1
  exit "$result"
}
compose config --quiet
trap cleanup EXIT
compose up -d --build
base="http://$(compose port gateway 18080)"
detail="$base/api/courses/JAVA-CORE"
public="$base/api/catalog/courses/JAVA-CORE"

await_detail() {
  for attempt in {1..60}; do
    if curl -fs --max-time 5 "$detail" | jq -e '.code == "JAVA-CORE" and (.lessons | length) == 3' >/dev/null; then
      return 0
    fi
    sleep 1
  done
  echo "Web detail did not become ready" >&2
  return 1
}
status() { curl -sS --max-time 6 -o /dev/null -w '%{http_code}' "$@"; }
await_detail
test "$(status "$public")" = 200
for service in catalog web gateway; do
  test "$(compose exec -T "$service" id -u)" = 10001
done
test "$(status -X PUT -H 'Content-Type: application/json' -d '{"completed":true}' "$detail/lessons/core-oop/progress")" = 204
compose up -d --no-deps --force-recreate web
await_detail
compose stop catalog
test "$(status "$public")" = 502
test "$(status "$detail")" = 503
curl -fsS --max-time 6 "$detail/progress" | jq -e '.completedLessonIds == ["core-oop"]'
compose start catalog
await_detail
test "$(status "$public")" = 200
echo "Verified service routing, persistent progress and catalog recovery"
