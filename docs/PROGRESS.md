# Progress — MLBB Gaming Buddies

Update this file at the end of every task. Newest entry on top.

## Current status
- Phase: 3 (auth and roles done)
- Next prompt: P4 (note: the P1 log said "P2 (auth)"; auth was run as P3, so confirm what P2 was meant to be)

## Log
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
