#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 || ! -f $1 ]]; then
  printf 'Usage: bash verify-catalog.sh <catalog.jar>\n' >&2
  exit 2
fi

jar=$1
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
input="$work/input catalog.tsv"
live="$work/live catalog.tsv"

printf ' java \t Java Basics \t30\r\n' > "$input"
printf 'java\tJava Basics\t30\n' > "$work/expected.tsv"

# Complete the checks against the JAR, including the rejected publication.
printf 'The catalog delivery checks are not implemented.\n' >&2
exit 1
