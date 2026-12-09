#!/usr/bin/env bash
# Stop hook: runs fast checks on the side(s) Claude changed before it may finish a turn.
# Exit code 2 sends Claude back to work with the errors (printed to stderr).
set -u
cd "$(git rev-parse --show-toplevel 2>/dev/null || pwd)" || exit 0

changed="$(git status --porcelain 2>/dev/null)"
[ -z "$changed" ] && exit 0

fail=0

if [ -f backend/mvnw ] && printf '%s\n' "$changed" | grep -q ' backend/'; then
  (cd backend && ./mvnw -q -DskipTests compile) 1>&2 || fail=1
fi

if [ -d frontend/node_modules ] && printf '%s\n' "$changed" | grep -q ' frontend/'; then
  (cd frontend && npm run -s typecheck && npm run -s lint) 1>&2 || fail=1
fi

if [ "$fail" -ne 0 ]; then
  echo "quick-check failed: fix the compile/type/lint errors above before finishing." 1>&2
  exit 2
fi
exit 0
