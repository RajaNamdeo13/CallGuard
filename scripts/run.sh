#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

make test
make build
java -jar target/callguard-engine-1.0.0.jar --headless
make verify
