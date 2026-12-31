#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 || ! -f $1 ]]; then
  printf 'Usage: bash verify-catalog.sh <catalog.jar>\n' >&2
  exit 2
fi

jar=$1
work=$(mktemp -d)
phase=setup
cleanup() {
  local result=$?
  if (( result != 0 )); then
    printf 'Catalog delivery check failed at %s (exit %d)\n' "$phase" "$result" >&2
    for log in stdout stderr; do
      if [[ -f $work/$log ]]; then
        printf '%s: %s\n' "$log" "$(<"$work/$log")" >&2
      fi
    done
  fi
  rm -rf "$work"
}
trap cleanup EXIT
baseline="$work/baseline.tsv"
candidate="$work/candidate catalog.tsv"
live="$work/live catalog.tsv"
snapshot="$work/approved.tsv"

printf ' java \t Java Basics \t30\r\nsql\tSQL\t45\r\n' > "$baseline"
printf 'java\tJava Basics\t30\nsql\tSQL\t45\n' > "$work/baseline expected.tsv"
printf '\357\273\277java\tJava Basics\t60\r\ngit\tGit\t20\r\n' > "$candidate"
printf 'java\tJava Basics\t60\ngit\tGit\t20\n' > "$work/candidate expected.tsv"

# Check the downloadable JAR, not Maven classes or repository fixtures.
run_ok() {
  phase=$1
  local expected=$2
  shift 2
  java -jar "$jar" "$@" > "$work/stdout" 2> "$work/stderr"
  [[ $(<"$work/stdout") == "$expected" && ! -s "$work/stderr" ]]
}

run_ok preflight 'Validated courses: 2' --check "$baseline"
[[ ! -e $live ]]

run_ok baseline-publication 'Published courses: 2' "$baseline" "$live"
cmp "$work/baseline expected.tsv" "$live"
cp "$live" "$snapshot"

run_ok candidate-review $'Catalog diff: added=1 removed=1 updated=1\nAdded: git\nRemoved: sql\nUpdated: java' \
  --diff "$snapshot" "$candidate"
cmp "$work/baseline expected.tsv" "$live"
run_ok candidate-publication 'Published courses: 2' "$candidate" "$live"
cmp "$work/candidate expected.tsv" "$live"

phase=rejected-publication
cp "$candidate" "$work/invalid.tsv"
printf 'bad row\n' >> "$work/invalid.tsv"
status=0
java -jar "$jar" "$work/invalid.tsv" "$live" > "$work/stdout" 2> "$work/stderr" || status=$?
[[ $status -eq 3 && ! -s "$work/stdout" ]]
grep -q '^Line 3: ' "$work/stderr"
cmp "$work/candidate expected.tsv" "$live"

run_ok rollback-preflight 'Validated courses: 2' --check "$snapshot"
run_ok rollback-publication 'Published courses: 2' "$snapshot" "$live"
cmp "$work/baseline expected.tsv" "$live"
cmp "$work/baseline expected.tsv" "$snapshot"

printf 'Delivered catalog JAR passed\n'
