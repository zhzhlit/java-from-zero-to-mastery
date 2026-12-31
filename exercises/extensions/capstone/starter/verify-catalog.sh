#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 || ! -f $1 ]]; then
  printf 'Usage: bash verify-catalog.sh <catalog.jar>\n' >&2
  exit 2
fi

jar=$1
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
baseline="$work/baseline.tsv"
candidate="$work/candidate catalog.tsv"
live="$work/live catalog.tsv"
snapshot="$work/approved.tsv"

printf ' java \t Java Basics \t30\r\nsql\tSQL\t45\r\n' > "$baseline"
printf 'java\tJava Basics\t30\nsql\tSQL\t45\n' > "$work/baseline expected.tsv"
printf '\357\273\277java\tJava Basics\t60\r\ngit\tGit\t20\r\n' > "$candidate"
printf 'java\tJava Basics\t60\ngit\tGit\t20\n' > "$work/candidate expected.tsv"

# Implement the staged checks and only report success after byte-for-byte rollback.
printf 'The catalog delivery checks are not implemented.\n' >&2
exit 1
