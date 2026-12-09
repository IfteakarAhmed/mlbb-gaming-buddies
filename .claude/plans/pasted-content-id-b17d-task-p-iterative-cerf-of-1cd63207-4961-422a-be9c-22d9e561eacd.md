# Plan: Scaffold MLBB Gaming Buddies Monorepo

## Context
This task establishes the foundation for the MLBB Gaming Buddies project. It involves setting up the backend (Spring Boot 4.x/Java 25) and frontend (React/Vite/TS/Tailwind 4) with necessary configurations, dependencies, and CI/check scripts as defined in `docs/ARCHITECTURE.md` and `CLAUDE.md`.

## Implementation Approach
1. **Repository Structure**: Organize into `backend/` and `frontend/` directories.
2. **Backend Setup**:
   - Initialize Maven project with required starters (`webmvc`, `security`, `data-jpa`, `validation`, `flyway`, `websocket`, `actuator`, `springdoc`).
   - Configure global error handling with `ProblemDetail` (RFC 7807).
   - Implement `GET /api/health` endpoint.
   - Set up `Testcontainers` base class for integration tests.
   - Configure `application.yml` profiles (`dev`, `test`, `prod`) and `.env.example`.
3. **Infrastructure**:
   - Create `docker-compose.yml` for PostgreSQL.
4. **Frontend Setup**:
   - Initialize React + Vite + TypeScript.
   - Configure Tailwind v4.
   - Integrate `shadcn/ui`, `React Router`, `TanStack Query`.
   - Implement app shell (Header/Footer/Nav).
   - Create Home page showing `/api/health` status.
   - Set up `npm` scripts (`dev`, `lint`, `typecheck`, `test`, `build`).
5. **Verification**:
   - Ensure `docker compose up -d db` works.
   - Run `mvn verify` and `npm` scripts to confirm everything passes.
   - Update `docs/PROGRESS.md`.

## Critical Files
- `backend/pom.xml`
- `docker-compose.yml`
- `backend/src/main/java/com/mlbbgamingbuddies/common/config/GlobalExceptionHandler.java`
- `backend/src/main/java/com/mlbbgamingbuddies/common/controller/HealthController.java`
- `frontend/package.json`
- `frontend/tailwind.config.ts`
- `frontend/src/App.tsx`

## Verification
- Verify database connectivity via Docker.
- Execute `./mvnw verify` for backend.
- Execute `npm run lint`, `npm run typecheck`, `npm test`, `npm run build` for frontend.
- Confirm site shell renders and health check is visible.
