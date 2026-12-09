# Progress — MLBB Gaming Buddies

Update this file at the end of every task. Newest entry on top.

## Current status
- Phase: 1 (scaffold done)
- Next prompt: P2

## Log
### P1 — Scaffold (2026-12-09)
- Done: Gradle backend (springdoc 3.2.1, `GET /api/health`, ProblemDetail handler, stateless SecurityConfig + CORS, `application.yaml` from env, Testcontainers Postgres 17); `docker-compose.yml` (db, host port via `POSTGRES_PORT`); `.env.example`; frontend (Vite, React 19, TS 5.9, Tailwind v4, shadcn/ui button+card, React Router, TanStack Query, RHF+Zod, Vitest, Playwright, generated `src/api/schema.d.ts`); app shell + Home page showing backend health with loading/error states; `scripts/check-all.sh`; `.github/workflows/ci.yml` (backend, frontend, e2e); Maven leftovers removed (CLAUDE.md, quick-check.sh, ARCHITECTURE.md, stale plan file).
- Checks: `./gradlew check` (5 tests), frontend lint/typecheck/test(2)/build, `npm run e2e` (3) all green locally.
- Next: P2 (auth).
- Known issues: TypeScript pinned to ~5.9 because `openapi-typescript` 7 doesn't support TS 7; revisit when it does. CI workflow is untested until first push (no actionlint locally). Local port 5432 may be taken by other projects: set `POSTGRES_PORT` and `DB_URL`. springdoc UI/docs are public; disable in prod via `springdoc.api-docs.enabled=false`. shadcn `button.tsx` triggers one fast-refresh lint warning (generated file). No Flyway migrations yet.
<!-- Example:
### P1 — Scaffold (2026-12-10)
- Done: ...
- Next: P2
- Known issues: ...
-->
