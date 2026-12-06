#!/bin/sh
set -eu

if [ "${1:-}" = "--serve" ]; then
    shift
    exec java -jar /app/app.jar "$@"
fi

if [ "${1:-}" = "--headless" ]; then
    shift
fi

exec java -jar /app/app.jar --headless "$@"
