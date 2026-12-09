# Product Spec — MLBB Gaming Buddies

## Goal
One place for a Messenger-based MLBB community's monthly auction tournaments: permanent player profiles, registration + verification, live IPL-style auction with imaginary coins, team pages, match results with pick/ban and K/D/A, MPL-style hero stats, live stream, awards and hall of fame. Mobile-first.

## Roles
| Role | Who | Can |
|---|---|---|
| Visitor | anyone | view profiles, teams, tournaments, results, live, hero stats |
| Player | every registered user | edit own profile & contacts, register for tournaments, see own stats |
| Team Leader | approved leader of one tournament (also a playing member) | team name/logo, browse player pool + private shortlist/notes, bid in auction, team announcement & group link |
| Caster | commentator | caster profile, assigned matches |
| Admin | moderators (also players) | ONLY admins create/host tournaments; all settings, verification, run auction, enter results/pick-ban/stats, awards, live links, roles, bans |

A user can hold several roles. Leader role is tied to a team in one tournament.

## 1. Player profile (permanent)
- IGN, MLBB User ID + Zone ID (pair unique), avatar photo
- Main + secondary game role: GOLD, EXP, MID, JUNGLE, ROAM
- 3–5 favourite heroes; highest rank and current rank (Warrior … Mythical Immortal + stars)
- Contacts: Facebook URL, WhatsApp number (opens wa.me). Visibility per player: PUBLIC / LOGGED_IN / TEAM_AND_ADMIN (default LOGGED_IN)
- Zone ID visibility toggle; bio
- Auto career: tournaments, teams, auction prices, total K/D/A, MVPs, trophies, hero pool (games + win rate per hero)
- Edit history of ID/IGN/rank changes, visible to admins

## 2. Search
Search by IGN, User ID or name; filter by role, rank, hero; paginated. Leaders get a tournament "player pool" view with category, role, rank, past stats, private shortlist & notes.

## 3. Tournament (admin only)
Admin sets: name, season, dates, registration deadline, rules text, team count, main players per team (default 5), substitutes per team (0–2), leader counts as a main player (yes), category list (name, order, base price, max per team), budget per team, bid increment(s), bid timer, max seconds per player lot, auction start time, match format (Bo1/Bo3/Bo5, groups/round-robin/knockout), bans per side, live YouTube channel/link.
Status flow: DRAFT → REG_OPEN → VERIFYING → AUCTION → ONGOING → COMPLETED.

## 4. Registration & verification
1. Leader applies + payment proof (bKash TrxID and/or screenshot) → admin approves/rejects.
2. Player registers: profile auto-fills; current in-game profile screenshot is mandatory.
3. Admin verification queue: screenshot beside data → approve / reject with reason → assign category.

## 5. Auction
- Leaders bid in coins (imaginary). Each team buys (main + subs − 1 leader) players.
- Admin picks next player (category order, random or manual). Card shows photo, IGN, role, rank, fav heroes, base price.
- Bid = current + increment (or custom ≥ that). Timer resets on each bid; hard cap per lot (max seconds).
- Timer end → SOLD to highest bidder, else UNSOLD.
- UNSOLD players return in a later round at lower base price; if still unsold → LOTTERY: randomly assigned to teams that still have empty slots (price 0 unless admin sets otherwise).
- Server rules: maxBid = budgetLeft − (emptySlots − 1) × lowestBasePrice; no bids when team full or category quota reached; concurrent bids → first valid one wins; every bid logged and visible after auction.
- Admin controls: start/pause/resume, undo last sale, force sold/unsold, change timer/increment live (logged).
- Views: leader auction room, public spectator view, transparent OBS overlay page. Export summary (image/CSV).
- Reconnect restores full state.

## 6. Team page
Header (logo, name, leader 👑, spent / budget left, standing) · roster split MAIN/SUB with photo, IGN, game role, rank, category, price → profile link · contact buttons per visibility · team stats (W-L, game WR, kills, avg KDA, MVPs) · fixtures & match history · team hero pool (most picked, most banned against) · leader announcement + Messenger group link (team members only) · trophies · shareable team card image.

## 7. Matches, results, pick/ban
- Fixture/bracket generation; schedule; caster assignment.
- Per game: blue/red team, bans per team (ordered), each player's hero pick, K/D/A, MVP, winner, screenshots.
- Fast input UI (click hero icons; screenshot beside form).
- Match page: draft board, scoreboard, screenshots, casters, VOD. Publishing a result notifies users and creates a share card.

## 8. Hero statistics (MPL style)
Per hero: picks, bans, win rate, P+B presence %, blue vs red win rate. Tournament and all-time views, sortable, role filter, min-games threshold for top WR. Player hero pool and team hero pool.

## 9. Live
Live page embeds YouTube on the site: channel `live_stream` embed or admin-set per-match link (fallback "Watch on YouTube"). Shows current score/draft and next match. Homepage LIVE banner. After the stream the link stays as VOD.

## 10. Stats & awards
Leaderboards (kills, KDA, MVPs, assists). Awards: Champion, Runner-up, Tournament MVP, best per role, Best Value Pick (performance ÷ price). Suggested best-player score = avg (K + 0.7A)/max(D,1) + MVP bonus + win bonus (weights admin-editable); final pick by admin. Winner page, Hall of Fame, auto tournament recap.

## 11. Caster & community
Caster profile (photo, YouTube, FB, matches cast). Community YouTube/FB links in header/footer.

## 12. Extras (later, one by one)
Player card image (FIFA-style) · auto share images · season ranking + Season MVP · badges · market value graph · auction recap · fan prediction poll · fan MVP vote · bracket challenge · leader record · profile completeness · homepage countdown · Bangla/English · PWA + push.

## Out of scope (for now)
Head-to-head records, post-auction trades, real-money payments inside the site, native mobile app.

## Open decisions (defaults used until changed)
Lottery players cost 0 · WhatsApp default visibility LOGGED_IN · fee tracked as proof only · best player chosen by admin with suggested score.
