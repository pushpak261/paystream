#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
build="$(mktemp -d)"
trap 'rm -rf "$build"' EXIT
javac --release 21 -d "$build" "$root"/src/main/java/dev/portfolio/ledger/*.java
java -cp "$build" dev.portfolio.ledger.AuditCommand "$@"
