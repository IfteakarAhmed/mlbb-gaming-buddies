# Architecture — MLBB Gaming Buddies

## Stack
| Part | Choice |
|---|---|
| Backend | Spring Boot 4.x (latest stable), Java 25 (LTS), Gradle |
| Auth | Google OAuth2 login → app-issued HS256 JWT (`sub` = user id) in httpOnly, Secure, SameSite=Lax cookie `mlbb_token`; roles PLAYER/CASTER/ADMIN. The browser talks only to the frontend origin (Vite proxy / Vercel rewrites) so the cookie is first-party. Every request re-loads the user: bans and role changes apply to existing tokens immediately (authorities come from the DB, not the token). CSRF: XSRF-TOKEN cookie + `X-XSRF-TOKEN` header |
| DB | PostgreSQL, Flyway, JPA (`ddl-auto=validate`) |
| Realtime | Spring WebSocket + STOMP (auction, live score) |
| API docs | springdoc-openapi → frontend types via openapi-typescript |
| Images | Cloudinary signed direct upload from browser (compress client-side first) |
| Tests | JUnit 5, Mockito, Testcontainers (Postgres), MockMvc; frontend Vitest + Testing Library; Playwright E2E |
| Frontend | React + Vite + TypeScript (latest stable), Tailwind v4 (theme tokens only), shadcn/ui, React Router, TanStack Query, React Hook Form + Zod |
| CI | GitHub Actions: backend `./gradlew check`, frontend lint/typecheck/test/build |
| Deploy | Frontend Vercel · Backend Docker on Render/Railway · DB Neon (check free-tier limits before launch) |
| Monitoring | Sentry (free tier), Spring Actuator health |

## Backend packages (`com.mlbbgamingbuddies`)
`common` (errors, security, config) · `auth` · `user` · `profile` · `hero` · `caster` · `media` · `tournament` · `registration` · `auction` · `team` · `match` · `stats` · `award` · `notification` · `audit`
Each feature: `XController`, `XService`, `XRepository`, `dto/`, `domain/` (entities), tests mirror the package.

## Frontend structure
`src/app` (router, providers, layout) · `src/features/<feature>` (pages, components, hooks) · `src/components/ui` (shared) · `src/api` (client + generated schema) · `src/lib`.
Shared components: PlayerCard, TeamCard, HeroIcon, HeroPicker, DraftBoard, BidPanel, RankBadge, RoleBadge.

## Data model
| Entity | Key fields |
|---|---|
| User | id, email, name, avatarUrl, roles, banned |
| PlayerProfile | userId, ign, mlbbUserId, zoneId (unique pair), zonePublic, mainRole, secondaryRole, highestRank, currentRank, bio, facebookUrl, whatsapp, contactVisibility |
| ProfileChange | profileId, field, oldValue, newValue, changedAt |
| Hero | id, name, roleType, imageUrl, active |
| PlayerFavHero | profileId, heroId, order |
| CasterProfile | userId, displayName, photo, youtubeUrl, fbUrl |
| Tournament | id, name, season, status, createdBy, teamCount, mainPlayers, subPlayers, leaderCountsAsMain, budget, bidIncrement, bidTimerSec, maxLotSec, auctionStartAt, bestOf, format, bansPerSide, liveChannelId, rules |
| Category | tournamentId, name, sortOrder, basePrice, maxPerTeam |
| LeaderApplication | tournamentId, userId, paymentProofUrl, trxId, status, note |
| PlayerRegistration | tournamentId, userId, screenshotUrl, status, rejectReason, categoryId, verifiedBy |
| Team | tournamentId, leaderUserId, name, logoUrl, budgetLeft, announcement, groupLink, version |
| TeamMember | teamId, userId, price, isLeader, slot (MAIN/SUB), gameRole, acquiredBy (AUCTION/LOTTERY/LEADER) |
| AuctionLot | tournamentId, registrationId, round, status (PENDING/LIVE/SOLD/UNSOLD/LOTTERY), currentBid, currentTeamId, endsAt, soldToTeamId, soldPrice, version |
| Bid | lotId, teamId, amount, createdAt |
| AuctionEvent | tournamentId, type, payload, actorId, createdAt (audit + undo) |
| Match | tournamentId, stage, round, teamAId, teamBId, bestOf, winnerTeamId, scheduledAt, liveUrl, vodUrl, status |
| MatchCaster | matchId, casterId |
| MatchGame | matchId, gameNo, blueTeamId, redTeamId, winnerTeamId, screenshotUrls |
| GameBan | gameId, teamId, heroId, banOrder |
| PlayerGameStat | gameId, userId, teamId, heroId, kills, deaths, assists, isMvp |
| Award | tournamentId, type, teamId, userId |
| Notification | userId, type, payload, read, createdAt |
| AuditLog | actorId, action, entityType, entityId, before, after, createdAt |

Hero/player/team stats are computed by queries over PlayerGameStat + GameBan (cache later if needed).

## Auction design
- `AuctionEngine` = pure domain logic (no Spring): validate bid, compute maxBid, decide SOLD/UNSOLD, next round, lottery. 100% unit tested.
- `AuctionService` = transactions + persistence; optimistic locking (`@Version`) on lot and team; first valid bid wins, others get a clear error.
- Server-side scheduler owns the timer (`endsAt`); on restart, live lots are restored from DB.
- STOMP topics: `/topic/auction/{tournamentId}` (state), user queue for errors. REST `GET /api/auctions/{id}/state` returns a full snapshot for reconnect.
- Every action is an `AuctionEvent` (enables undo + public history).

## Security
Server-side role checks; leader endpoints check the user leads that team in that tournament; rate-limit bid & auth endpoints; validate uploads (type/size); CORS limited to frontend origin; contact fields filtered by visibility in the DTO mapper.
