# Progress — MLBB Gaming Buddies

Update this file at the end of every task. Newest entry on top.

## Current status
- Phase: 4 (first deployment prepared; awaiting your accounts and confirmation)
- Next prompt: P5 (note: the P1 log said "P2 (auth)"; auth was run as P3, so confirm what P2 was meant to be)

## Log
### P4 — First deployment (2026-12-10)
- Done: `backend/Dockerfile` (multi-stage Temurin 25 JDK -> JRE alpine, non-root `app` user, `HEALTHCHECK` on `/api/health`, `JAVA_OPTS` with `MaxRAMPercentage=75`, 441 MB) + `.dockerignore`; `application-prod.yaml` (all config from env, required vars have no defaults so startup fails fast, `PORT`, graceful shutdown, Hikari pool 5, springdoc disabled, `CLOUDINARY_URL` placeholder); `render.yaml` Blueprint; `.env.example` prod notes; `docs/DEPLOY.md` (Neon direct host + `sslmode=require`, Render settings and env table, Google redirect URI = Vercel origin, Vercel settings, cookie/CORS reasoning, verification checklist, troubleshooting).
- Design kept: browser only talks to the Vercel origin (rewrites to Render), so `mlbb_token` stays first-party `SameSite=Lax`; no cookie domain or `SameSite=None` needed. `VITE_API_BASE_URL` must stay unset in Vercel.
- Tests: `./gradlew check` 52 tests green (new: `ProdProfileTest` binds prod profile from env-style props and asserts hardening; `ProdProfileMissingConfigTest` x7 asserts each required env var has no default). Manually: docker image built and run with `prod` profile against a throwaway Postgres 17: `/api/health` 200, container `healthy`, runs as uid 100 (non-root), `/v3/api-docs` 404, Flyway V1 applied.
- Next: you create Neon/Render/Vercel/Google accounts and set the values listed in `docs/DEPLOY.md`; you edit `YOUR-BACKEND-HOST` in `frontend/vercel.json`; then confirm login and `/api/health` on the deployed URLs.
- Known issues: deployed login NOT verified (needs your accounts; first real Google round trip may reveal issues). Render free tier sleeps (30-60 s cold start; first request through Vercel may fail). Single backend instance only (OAuth handshake session in memory). `XSRF-TOKEN` cookie has no `Secure` flag (readable by JS by design; consider adding later). Stale `* 2.class` files appeared in git-ignored `backend/build` and broke one Gradle run; deleted, unrelated to the code.

### P3 — Authentication and roles (2026-12-10)
- Done (backend): Flyway `V1__create_users` (`users`, `user_roles`); `User`/`Role` + `UserService`; Google OIDC login (`GoogleOidcUserService`: verified email required, banned users refused, upsert by Google `sub`, `ADMIN_EMAILS` seeds ADMIN); `OAuth2LoginSuccessHandler` swaps the handshake session for our JWT cookie (`mlbb_token`: HttpOnly, Secure, SameSite=Lax); failure handler redirects to `/login?error=banned|failed`; `JwtService` (HS256 pinned, `JWT_SECRET` >= 32 bytes enforced at startup); `JwtCookieAuthenticationFilter` reloads the user every request (ban/role change effective immediately, bad token -> anonymous + cookie cleared); CSRF in SPA mode (`XSRF-TOKEN` cookie + `X-XSRF-TOKEN`, forced by `CsrfCookieFilter`); ProblemDetail 401/403 from the filter chain and from `@PreAuthorize`; `GET /api/me`, `POST /api/auth/logout`; admin API `GET /api/admin/users`, `PUT .../{id}/roles`, `POST .../{id}/ban|unban` (admin cannot ban/demote self).
- Done (frontend): same-origin proxy (`/oauth2`, `/login/oauth2` added) + `vercel.json` rewrites (placeholder host); `apiFetch` sends XSRF header, handles 204; `useMe`, `useLogout`, `LoginPage` (open-redirect-safe `returnTo`), `AuthDonePage`, `RequireAuth`, `RequireRole`, `AccountPage`, placeholder `AdminPage`, header Login/name/Admin/Log out; `api/schema.d.ts` regenerated.
- Tests: 44 backend (`./gradlew check`): anonymous 401, player on admin 403, admin 200, banned (valid token) 401 + cookie cleared, ban via API revokes the old token, tampered / other-key / `alg:none` / expired / garbage / deleted-user tokens 401, role change effective on existing token, CSRF + logout, CORS, login service + handlers, OAuth redirect, UserService unit tests. Frontend: 28 Vitest, 8 Playwright (auth flows with mocked API).
- Next: P4. Before first deploy: set real `GOOGLE_*`, `JWT_SECRET`, `ADMIN_EMAILS`, replace `YOUR-BACKEND-HOST` in `frontend/vercel.json`, register the redirect URI `<frontend origin>/login/oauth2/code/google` in Google Cloud Console.
- Known issues: real Google sign-in not exercised end to end (no credentials here; covered by service/handler tests and the redirect test). No rate limiting on auth endpoints yet. Ban/role changes are not written to AuditLog yet (that package comes later). Logout only clears the cookie: a copied token stays valid until expiry (7 days) unless the user is banned. OAuth handshake uses a server session (JSESSIONID), so run a single backend instance or sticky sessions. Do not use spring-security-test `csrf()` in integration tests: it permanently swaps the CSRF repository on the shared context; use `AuthTestSupport.withCsrf`. Admin user-management UI is deferred (API only, by decision).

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
