# Deploying MLBB Gaming Buddies

Stack: **Neon** (Postgres) · **Render** (Spring Boot, Docker) · **Vercel** (React/Vite) · **Google OAuth**.
Do the steps in order; each one produces a value the next one needs. Secrets are only ever pasted into the provider dashboards, never committed.

## How the pieces connect (read once)

The browser only ever talks to the **Vercel origin**. `frontend/vercel.json` rewrites `/api/*`, `/oauth2/*` and `/login/oauth2/*` to Render, so:

- the auth cookie `mlbb_token` is **first-party** (`HttpOnly; Secure; SameSite=Lax; Path=/`, no `Domain` attribute) and works in Safari/Brave, which block third-party cookies;
- Google redirects back to the **Vercel** URL, which Vercel forwards to Render;
- CORS is not exercised in normal use. It is still configured (`FRONTEND_ORIGIN`, credentials allowed) as a safety net.

Do **not** point the frontend straight at the Render URL (`VITE_API_BASE_URL`): that would make the cookie cross-site and break login. Leave `VITE_API_BASE_URL` unset in Vercel.

```
Browser ──https──> Vercel (static SPA + rewrites) ──https──> Render (Spring Boot) ──TLS──> Neon
                         ▲  redirect back from Google lands here
```

## 1. Neon (Postgres)

1. neon.tech → create a project (region close to your Render region, e.g. Singapore / Frankfurt), Postgres 17.
2. Dashboard → **Connect**. Turn **Connection pooling OFF** and copy the *direct* host (no `-pooler` in the name). Flyway migrations and Hibernate need a direct connection.
3. Build the three values:
   - `DB_URL` = `jdbc:postgresql://<direct-host>/<dbname>?sslmode=require` (e.g. `jdbc:postgresql://ep-xxx.ap-southeast-1.aws.neon.tech/neondb?sslmode=require`). Do **not** paste the `postgresql://user:pass@…` string; JDBC wants user and password separately.
   - `DB_USERNAME` = the role (e.g. `neondb_owner`)
   - `DB_PASSWORD` = its password

Flyway creates the schema on first boot. Neon free compute auto-suspends; the first query after idle takes about a second.

## 2. Render (backend)

Pick either way. Region should match Neon.

**A. Blueprint (fastest):** Render → New → Blueprint → select the repo. It reads `render.yaml`. Fill in the secrets it asks for (table below).

**B. Manual:** New → Web Service → connect the GitHub repo, then:

| Field | Value |
|---|---|
| Runtime | Docker |
| Root Directory | `backend` |
| Dockerfile Path | `./Dockerfile` |
| Instance type | Free (or Starter, see warning) |
| Health Check Path | `/api/health` |

Then add the environment variables:

| Variable | Value | Required |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` | yes (Dockerfile already defaults to it) |
| `DB_URL` | from Neon step 3 | yes |
| `DB_USERNAME` | from Neon | yes |
| `DB_PASSWORD` | from Neon | yes |
| `JWT_SECRET` | output of `openssl rand -base64 48` (>= 32 bytes; app refuses to start otherwise). Changing it logs everyone out | yes |
| `GOOGLE_CLIENT_ID` | from step 3 | yes |
| `GOOGLE_CLIENT_SECRET` | from step 3 | yes |
| `FRONTEND_ORIGIN` | your Vercel URL, e.g. `https://mlbb-gaming-buddies.vercel.app`. Exact origin: `https`, no trailing slash, no path | yes |
| `COOKIE_SECURE` | `true` | yes (default) |
| `ADMIN_EMAILS` | comma-separated Google emails that become ADMIN at login | yes for first admin |
| `JWT_TTL` | e.g. `P7D` (default) | no |
| `CLOUDINARY_URL` | `cloudinary://<key>:<secret>@<cloud>` from the Cloudinary dashboard (API Keys). Needed for avatar uploads; when empty the upload endpoints answer 503 and everything else works | no |

Do not set `PORT`: Render injects it and the app reads it.

After the first deploy, note your backend URL (`https://mlbb-backend-xxxx.onrender.com`) and check it:

```bash
curl https://<render-host>/api/health
```

Expected: `{"status":"UP","time":"..."}`.

Warnings:
- **Free instances sleep after ~15 min idle.** The first request then takes 30–60 s and may fail through Vercel's proxy. Use a paid instance, or an uptime pinger on `/api/health`, for a real launch.
- **Run exactly one instance.** The Google handshake keeps a short-lived server session in memory; with several instances, login can fail randomly.

## 3. Google Cloud Console (OAuth client)

1. console.cloud.google.com → create/select a project → **APIs & Services → OAuth consent screen**: External, app name, support email. While the app is in *Testing*, add every person who must log in under **Test users** (or publish the app).
2. **Credentials → Create credentials → OAuth client ID → Web application**.
3. **Authorized JavaScript origins:** `https://<your-vercel-domain>`
4. **Authorized redirect URIs:** `https://<your-vercel-domain>/login/oauth2/code/google`
   This is the **Vercel** domain, not Render. It must match `FRONTEND_ORIGIN` + `/login/oauth2/code/google` exactly. Keep `http://localhost:5173/login/oauth2/code/google` as a second URI for local dev.
5. Copy the Client ID and Client secret into Render (`GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`). Changes in Google can take a few minutes to apply.

Chicken-and-egg: you need the Vercel domain for step 3 and the Render host for Vercel. Order: Neon → Render (first deploy can fail on missing Google values, that is fine) → Vercel (gives the domain) → Google → set Google/`FRONTEND_ORIGIN` values in Render → redeploy.

## 4. Vercel (frontend)

1. **Edit `frontend/vercel.json`**: replace the three `YOUR-BACKEND-HOST` occurrences with your Render host (no scheme), e.g. `mlbb-backend-xxxx.onrender.com`. Commit and push.
2. vercel.com → Add New → Project → import the repo and set:

| Field | Value |
|---|---|
| Root Directory | `frontend` |
| Framework Preset | Vite |
| Build Command | `npm run build` (default) |
| Output Directory | `dist` (default) |
| Environment Variables | none (leave `VITE_API_BASE_URL` unset) |

3. Deploy. Your URL (e.g. `https://mlbb-gaming-buddies.vercel.app`) is the value for `FRONTEND_ORIGIN` (Render) and the Google URIs (step 3). Use the **production** domain, not a per-deployment preview URL.
4. If you use a custom domain: update `FRONTEND_ORIGIN` in Render **and** both Google entries to the new domain, then redeploy Render.

## 5. Verify

1. `https://<render-host>/api/health` → `{"status":"UP",...}` (direct).
2. `https://<vercel-domain>/api/health` → same JSON (proves the rewrite).
3. Open `https://<vercel-domain>`, the home page shows backend health as UP.
4. Click Login → Google → you land back on the site logged in (header shows your name). `https://<vercel-domain>/api/me` returns your user.
5. DevTools → Application → Cookies (Vercel domain): `mlbb_token` is `HttpOnly`, `Secure`, `SameSite=Lax`.
6. Log out, then reload: logged out. If your email is in `ADMIN_EMAILS`, the Admin link shows after login.

## Troubleshooting

| Symptom | Cause / fix |
|---|---|
| Google: `redirect_uri_mismatch` | The Authorized redirect URI is not exactly `<FRONTEND_ORIGIN>/login/oauth2/code/google` (http vs https, trailing slash, wrong domain, or you used the Render host). |
| Google: "access blocked / app not verified" | Consent screen is in Testing and your account is not a test user. |
| Login works, then `/api/me` is 401 | Cookie not set: `COOKIE_SECURE` false on https, or the frontend calls Render directly (cross-site) instead of `/api` on the Vercel origin. Check `VITE_API_BASE_URL` is unset. |
| Browser CORS error | `FRONTEND_ORIGIN` differs from the real origin (trailing slash, http, preview URL). Fix it and redeploy Render. |
| `POST` returns 403 | CSRF: the SPA must send `X-XSRF-TOKEN` from the `XSRF-TOKEN` cookie (the app's `apiFetch` does). Happens when calling the API from another origin. |
| 502/504 right after idle | Render free instance is waking up. Retry after ~1 min, or use a paid instance/pinger. |
| Render deploy fails at startup: `Could not resolve placeholder 'X'` | Env var `X` is missing in Render (prod profile has no defaults for required values). |
| `JWT_SECRET` error at startup | Value shorter than 32 bytes; regenerate with `openssl rand -base64 48`. |
| Flyway/DB `SSL` or connection error | Missing `?sslmode=require`, used the `-pooler` host, or pasted the `postgresql://user:pass@` URL instead of the JDBC form. |
| Login loops back to `/login?error=failed` | Check Render logs for the Google token exchange error (wrong client secret, clock skew, unverified Google email). |
| `/login?error=banned` | The account is banned (by design). |

## If you ever need truly cross-site (not recommended)

Only if the frontend must call the backend on a different site without Vercel rewrites: cookie would need `SameSite=None; Secure`, Spring's CORS `allowed-origins` must be the exact frontend origin (already supported via `FRONTEND_ORIGIN`), the frontend must send `credentials: 'include'`, and Safari/Brave will still block the cookie. A shared parent domain (`app.example.com` + `api.example.com`) with `Domain=example.com` is the only robust variant. This needs code changes to `AuthCookies` and is out of scope for P4.

## Local production-image check

```bash
docker build -t mlbb-backend backend
docker run --rm -p 8080:8080 --env-file .env.prod.local mlbb-backend   # file with the variables above; never commit it
curl localhost:8080/api/health
```
