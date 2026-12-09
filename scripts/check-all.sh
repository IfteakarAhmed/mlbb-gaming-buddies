#!/usr/bin/env bash
# Full local check: backend tests + frontend lint/typecheck/test/build.
# Backend tests use Testcontainers, so Docker must be running.
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

echo "== backend: ./gradlew check =="
(cd backend && ./gradlew check)

echo "== frontend: lint, typecheck, test, build =="
(cd frontend && npm run lint && npm run typecheck && npm run test && npm run build)

echo "All checks passed."
