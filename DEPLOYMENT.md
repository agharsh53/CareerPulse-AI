# CareerPulse AI — Deployment Guide (Phase 19)

Three separate hosts, one system:

| Layer | Host | Why this one |
|---|---|---|
| Database | Railway (MySQL) | Managed MySQL with a one-click provision; Render's managed DB offering is Postgres-only |
| Backend | Render | Free-tier Docker web services, builds directly from `backend/Dockerfile` (Phase 17), zero code changes needed |
| Frontend | Vercel | Purpose-built for Vite/React static builds — CDN, preview deployments per PR, near-zero config |

They talk to each other over the public internet: Vercel → Render over HTTPS (REST), Render → Railway over a MySQL connection string. Nothing shares a network the way the Phase 17 Docker Compose services did, so every connection between them is explicit config, not Docker DNS.

**AWS instead of Render?** The same `backend/Dockerfile` runs unmodified on AWS App Runner or ECS Fargate — point either at the image, set the same environment variables listed below, and use RDS for MySQL instead of Railway if you'd rather stay inside one cloud. The step-by-step below covers Render because it needs no AWS account, VPC, or IAM setup to get a first deploy live.

## Before you start: rotate your local secrets

The `.env` file in this project (gitignored, never committed) has a Gemini API key and DB password in it from local development. Reusing those same values in production isn't a good idea — issue a **new** Gemini API key at [aistudio.google.com/apikey](https://aistudio.google.com/apikey) for production, and generate a fresh `JWT_SECRET` (`openssl rand -base64 48`) and DB password rather than copying the dev ones over. Anything that's been sitting in a local `.env` file is worth treating as already-somewhat-exposed.

---

## Step 1 — MySQL on Railway

1. [railway.app](https://railway.app) → **New Project** → **Provision MySQL**.
2. Once it's up, open the MySQL service → **Variables** tab and copy `MYSQLHOST`, `MYSQLPORT`, `MYSQLDATABASE`, `MYSQLUSER`, `MYSQLPASSWORD`.
3. Build the JDBC URL Spring Boot needs from those pieces:
   ```
   jdbc:mysql://<MYSQLHOST>:<MYSQLPORT>/<MYSQLDATABASE>?useSSL=true&allowPublicKeyRetrieval=true&serverTimezone=UTC
   ```
4. Apply the Phase 2 schema. Railway's MySQL doesn't have the Phase 17 `docker-entrypoint-initdb.d` auto-apply behavior — Docker Compose ran that locally, Railway won't do it for you. Run it once from your machine:
   ```bash
   mysql -h <MYSQLHOST> -P <MYSQLPORT> -u <MYSQLUSER> -p<MYSQLPASSWORD> <MYSQLDATABASE> < backend/db/careerpulse_schema.sql
   ```
   `spring.jpa.hibernate.ddl-auto=validate` in the prod profile means the backend will refuse to start against a database that doesn't already have this schema — that's intentional (Hibernate should never be trusted to auto-migrate a production schema), but it does mean this step isn't optional.

---

## Step 2 — Backend on Render

**Option A — Blueprint (recommended):** Render dashboard → **New** → **Blueprint** → connect this repo. Render reads `render.yaml` from the repo root and provisions the service automatically; it'll prompt you for the `sync: false` secrets (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `GEMINI_API_KEY`, `ALLOWED_ORIGINS`) during setup.

**Option B — Manual:** New → Web Service → connect repo → Runtime: **Docker** → Dockerfile path `backend/Dockerfile`, Docker context `backend`. Then add the same env vars by hand under Environment.

Either way, set these (values from Step 1 for the DB_* ones):

| Variable | Value |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DB_URL` | the JDBC URL you built in Step 1 |
| `DB_USERNAME` | Railway's `MYSQLUSER` |
| `DB_PASSWORD` | Railway's `MYSQLPASSWORD` |
| `JWT_SECRET` | fresh value from `openssl rand -base64 48` |
| `GEMINI_API_KEY` | your production Gemini key |
| `ALLOWED_ORIGINS` | leave blank for now — comes back in Step 4 |

Render builds the image, starts the container, and polls `GET /actuator/health` (added this phase — see "What changed" below) before routing traffic to it. First deploy takes a few minutes; note the resulting URL, something like `https://careerpulse-backend.onrender.com`.

**Free-tier note:** Render's free web services sleep after 15 minutes of no traffic and take ~30–60s to wake on the next request. Fine for a portfolio/demo project; upgrade to a paid instance if you need the API always warm.

---

## Step 3 — Frontend on Vercel

1. [vercel.com](https://vercel.com) → **Add New** → **Project** → import this repo.
2. Set **Root Directory** to `frontend` (Vercel needs to know the app isn't at the repo root, since this is the combined Phase 17 repo).
3. Framework preset: Vite (auto-detected via `frontend/vercel.json`).
4. Add one environment variable: `VITE_API_BASE_URL` = `https://careerpulse-backend.onrender.com/api` (your actual Render URL from Step 2, with `/api` on the end).

   This matters more here than it did in Docker Compose: Vite bakes `VITE_*` values into the JS bundle at *build* time (PHASE17_NOTES.md flagged this same limitation for the Docker build arg). Set it before the first deploy, and re-deploy (not just restart) any time it changes.
5. Deploy. Vercel gives you a URL like `https://careerpulse-ai.vercel.app`.

---

## Step 4 — Connect them: CORS

The backend only accepts requests from origins it's told about (`SecurityConfig.java`, `app.cors.allowed-origins`). Go back to Render → Environment → set:

```
ALLOWED_ORIGINS=https://careerpulse-ai.vercel.app
```

(your actual Vercel URL, comma-separated if you also have a custom domain — no trailing slash). Save, let Render redeploy. Without this step every frontend request fails CORS with no data reaching the browser, even though the backend itself is up.

---

## Environment variables reference

| Variable | Where | Required | Notes |
|---|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Render | Yes | `prod` |
| `DB_URL` | Render | Yes | Railway JDBC URL |
| `DB_USERNAME` / `DB_PASSWORD` | Render | Yes | from Railway |
| `JWT_SECRET` | Render | Yes | `openssl rand -base64 48`, production-only value |
| `GEMINI_API_KEY` | Render | No | AI analysis endpoints (Phase 7) 503 without it, rest of the app works |
| `ALLOWED_ORIGINS` | Render | Yes | your Vercel URL(s) |
| `PORT` | Render | Auto | Render injects this; `application-prod.properties` binds to it automatically |
| `VITE_API_BASE_URL` | Vercel | Yes | Render backend URL + `/api`, baked in at build time |

---

## What changed this phase

| File | Purpose |
|---|---|
| `render.yaml` | Render Blueprint — one-click backend provisioning from this repo |
| `frontend/vercel.json` | Vite framework hint + SPA rewrite (React Router, same problem `nginx.conf` solved in Phase 17, different host) |
| `.github/workflows/ci-cd.yml` | Test gate: backend (`mvn verify` — unit + Phase 18 integration tests) and frontend (lint + build) on every push/PR; optional deploy-hook trigger on `main` |
| `backend/pom.xml` | Added `spring-boot-starter-actuator` for the health endpoint |
| `application.properties` / `application-prod.properties` | `server.port=${PORT:8080}` for Render, `app.cors.allowed-origins` made env-driven, actuator restricted to `health` only with no detail leakage |
| `SecurityConfig.java` | CORS origins now read from config instead of a hardcoded localhost list; `/actuator/health` added to the public endpoint list |
| `.env.example` | Replaced placeholder-shaped-but-real-looking values with actual placeholders — a `.env.example` is meant to be committed, so it should never hold values that look like working credentials |

## Two ways this can trigger a deploy

Render and Vercel both connect straight to this GitHub repo and redeploy on every push to `main`, independent of any GitHub Actions workflow — that's their default behavior once connected in Steps 2–3. `.github/workflows/ci-cd.yml` adds a second, optional path: it runs the full test suite first and only then (if `USE_DEPLOY_HOOKS` is set) calls a Render/Vercel deploy hook. The difference is whether a failing test blocks the deploy or not. Running both at once means two deploys per push, which is redundant, not broken — but for a cleaner setup, either turn off auto-deploy in Render/Vercel's dashboard settings and rely on the Actions job, or leave auto-deploy on and delete the `deploy` job from the workflow. Either is a reasonable choice; the guide doesn't pick for you because it depends on whether you want tests to be a hard gate.

## Rollback

Both Render and Vercel keep a history of previous successful deploys — "Manual Deploy" / "Deployments" tab, redeploy an older commit. For the database, `mysql.dump` a backup before running any future schema change against production; `ddl-auto=validate` prevents Hibernate from silently altering the schema, but it also means a schema change on your end (a new column, say) needs the SQL run against Railway by hand before the new code that expects it goes live.
