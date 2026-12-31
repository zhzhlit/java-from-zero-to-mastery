#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 || ! -f $1 ]]; then
  printf 'Usage: bash verify-catalog.sh <catalog.jar>\n' >&2
  exit 2
fi

jar=$1
work=$(mktemp -d)
cleanup() {
  local result=$?
  if (( result != 0 )); then
    printf 'Catalog delivery check failed (exit %d)\n' "$result" >&2
    for log in stdout stderr; do
      if [[ -f $work/$log ]]; then
        printf '%s: %s\n' "$log" "$(<"$work/$log")" >&2
      fi
    done
  fi
  rm -rf "$work"
}
trap cleanup EXIT
input="$work/input catalog.tsv"
live="$work/live catalog.tsv"

printf ' java \t Java Basics \t30\r\n' > "$input"
printf 'java\tJava Basics\t30\n' > "$work/expected.tsv"

# Check the downloadable JAR, not Maven classes or repository fixtures.
java -jar "$jar" --check "$input" > "$work/stdout" 2> "$work/stderr"
[[ $(<"$work/stdout") == 'Validated courses: 1' && ! -s "$work/stderr" ]]
[[ ! -e $live ]]

java -jar "$jar" "$input" "$live" > "$work/stdout" 2> "$work/stderr"
[[ $(<"$work/stdout") == 'Published courses: 1' && ! -s "$work/stderr" ]]
cmp "$work/expected.tsv" "$live"

printf 'bad row\n' >> "$input"
status=0
java -jar "$jar" "$input" "$live" > "$work/stdout" 2> "$work/stderr" || status=$?
[[ $status -eq 3 && ! -s "$work/stdout" ]]
grep -q '^Line 2: ' "$work/stderr"
cmp "$work/expected.tsv" "$live"

printf 'Delivered catalog JAR passed\n'
