#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
javac --release 21 -d "$tmp" src/main/java/dev/portfolio/ledger/*.java
sample=examples/audit
opening="$sample/opening.tsv"
journal="$sample/journal.tsv"
closing="$sample/closing.tsv"

check() {
  local expected="$1" output="$2" status=0
  shift 2
  java -cp "$tmp" dev.portfolio.ledger.AuditCommand "$@" >"$tmp/out" 2>&1 || status=$?
  if [[ "$status" != "$expected" ]] || ! grep -Fq "$output" "$tmp/out"; then
    cat "$tmp/out" >&2
    echo "Expected status $expected and '$output', got status $status" >&2
    exit 1
  fi
  echo "PASS: $output"
}

check 0 'OK: 1 transfer, 2 accounts, INR' INR "$opening" "$journal" "$closing"
check 1 'Journal does not reconcile' INR "$opening" "$journal" "$opening"
head -n 2 "$journal" >"$tmp/partial"
check 1 'Incomplete transfer' INR "$opening" "$tmp/partial" "$closing"
{ cat "$journal"; tail -n +2 "$journal"; } >"$tmp/replayed"
check 1 'Invalid transfer at entry 2' INR "$opening" "$tmp/replayed" "$closing"
check 1 'Invalid transfer at entry 0' USD "$opening" "$journal" "$closing"
sed 's/1250/15000/g' "$journal" >"$tmp/overdraft"
check 1 'Overdraft at entry 0' INR "$opening" "$tmp/overdraft" "$closing"
sed 's/1250/1.25/g' "$journal" >"$tmp/invalid"
check 2 ':2: invalid record' INR "$opening" "$tmp/invalid" "$closing"
sed 's/2026-01-01T00:00:00Z/not-a-timestamp/g' "$journal" >"$tmp/invalid"
check 2 ':2: invalid record' INR "$opening" "$tmp/invalid" "$closing"
{ cat "$opening"; tail -n 1 "$opening"; } >"$tmp/duplicate"
check 2 ':4: invalid record' INR "$tmp/duplicate" "$journal" "$closing"
head -n 1 "$journal" >"$tmp/empty"
check 0 'OK: 0 transfers, 2 accounts, INR' INR "$opening" "$tmp/empty" "$opening"
check 2 'Usage: AuditCommand' INR
check 2 'Input error' INR "$opening" "$tmp/missing" "$closing"
