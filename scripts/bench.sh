#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
JAR="target/callguard-engine-1.0.0.jar"
if [[ ! -f "$JAR" ]]; then
  make build
fi
exec java -jar "$JAR" --headless "$@"
