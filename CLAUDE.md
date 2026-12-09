# MLBB Gaming Buddies

Community website for an MLBB (Mobile Legends) Messenger group that runs monthly IPL-style auction tournaments.
Product spec: `docs/SPEC.md` · Decisions & data model: `docs/ARCHITECTURE.md` · Progress log: `docs/PROGRESS.md` (read it at the start of every task).

## Commands
- DB: `docker compose up -d db` (Docker must be running; Testcontainers needs it too)
- Backend: `cd backend && ./gradlew verify` (tests) · `./gradlew spring-boot:run`
- Frontend: `cd frontend && npm run dev | lint | typecheck | test | build`
- API types (backend running): `cd frontend && npm run gen:api`
- E2E: `cd frontend && npm run e2e`

## Stack gotchas
- Spring Boot 4.x on Java 25: Jackson 3, modular starters (e.g. `spring-boot-starter-webmvc`), Spring Security 7. Check current docs instead of copying Spring Boot 3 snippets.
- Tailwind v4 is configured in CSS (`@theme`). Use theme tokens only — the visual design is decided later.
- Hooks run through bash (Git Bash on Windows).

## Decisions you can't see in the code
- The server is the only source of truth for auction state, timers and coins. Clients only render.
- Coins are imaginary `int`s. No real payments happen on the site.
- Only ADMIN can create or host tournaments.
- Contact info and Zone ID are filtered by viewer in the DTO mapper, never in the frontend.
- Times are stored as UTC `Instant` and shown in Asia/Dhaka.
- Frontend API types are generated from OpenAPI.

## Conventions
- Backend: feature packages; `record` DTOs (never return entities); Bean Validation; RFC 7807 ProblemDetail errors; `@PreAuthorize` for every protected endpoint; one new Flyway migration per DB change (applied migrations are never edited); `ddl-auto=validate`.
- Frontend: feature folders; TanStack Query; React Hook Form + Zod; mobile-first; accessible (labels, focus, keyboard, contrast); every screen has loading, empty and error states.
- Secrets only in env vars; keep `.env.example` current.

## Definition of done
1. New logic has tests (service tests + at least one integration test on Testcontainers Postgres; component tests for UI logic).
2. Run the relevant checks and paste the command output as evidence.
3. Update `docs/PROGRESS.md` (done, next, known issues).
4. Commit on the task's feature branch using Conventional Commits.

## Compact instructions
Keep: modified files, failing tests and their output, test commands, and the current task's done-when list.
