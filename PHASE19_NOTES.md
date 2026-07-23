# CareerPulse AI — Phase 19: Deployment

## What changed

| File | Purpose |
|---|---|
| `render.yaml` | Render Blueprint — provisions the backend web service straight from this repo |
| `frontend/vercel.json` | Vite preset + SPA rewrite for Vercel |
| `.github/workflows/ci-cd.yml` | CI (backend `mvn verify`, frontend lint+build) on every push/PR; optional deploy-hook job gated on tests passing, on `main` only |
| `backend/pom.xml` | `spring-boot-starter-actuator` added |
| `application.properties`, `application-prod.properties` | `server.port=${PORT:8080}`, env-driven `app.cors.allowed-origins`, `management.endpoints.web.exposure.include=health` |
| `SecurityConfig.java` | CORS origins read from `app.cors.allowed-origins` instead of a hardcoded list; `/actuator/health` made public |
| `.env.example` | Real-looking values swapped for actual placeholders (see below) |
| `DEPLOYMENT.md` | The step-by-step: Railway (MySQL) → Render (backend) → Vercel (frontend) |

Full walkthrough, environment variable reference, and rollback notes are in `DEPLOYMENT.md` rather than duplicated here — this file stays focused on *why*, that one covers *how*.

## Design decisions worth knowing about

**Three different hosts, not one.** Render doesn't offer managed MySQL (Postgres only), so the database goes to Railway instead. Vercel over Render-for-everything for the frontend specifically because static Vite builds get a CDN and per-PR preview deployments there essentially for free — running the Phase 17 Nginx container on Render would work too, just with none of that.

**`ddl-auto=validate`, not `update`.** The prod profile already had this from Phase 3 — worth restating here because it has a real consequence for deployment: the backend refuses to boot against a database that doesn't already match the entity model. Railway's MySQL doesn't get the Phase 17 `docker-entrypoint-initdb.d` auto-apply behavior Docker Compose had, so the Phase 2 schema has to be applied by hand once, before the first deploy (see `DEPLOYMENT.md` Step 1.4). Trusting Hibernate to auto-migrate a production schema is the kind of shortcut that's fine locally and not fine once real data exists.

**CORS origins moved out of code.** `SecurityConfig.java` had `http://localhost` variants hardcoded directly in the `@Bean`. That was fine while the only consumer was local dev and Docker Compose; it breaks the moment a real frontend URL exists. Now it's `${app.cors.allowed-origins}`, defaulting to the same localhost list for dev, overridden by `ALLOWED_ORIGINS` in Render. Deliberately did *not* default this to `*` in prod — an open CORS policy on an API that issues JWTs and returns resume/PII data isn't a reasonable default even temporarily.

**Actuator added, but only `health` is exposed.** Render (and most hosting platforms) need something to poll to know the container is actually serving traffic, not just that the process started. `management.endpoints.web.exposure.include=health` with `show-details=never` gives them exactly that endpoint and nothing else — not `/actuator/env`, `/actuator/beans`, or anything else Actuator exposes by default, which would otherwise hand an unauthenticated caller a map of the app's internals.

**`PORT` vs `server.port`.** Render assigns a container's public port dynamically and injects it as `$PORT`; the app has to bind to whatever value that turns out to be, or Render's health checks never succeed. `server.port=${PORT:8080}` in the prod profile handles that while falling back to a fixed 8080 anywhere `PORT` isn't set (Railway, ECS with an explicit port mapping, `docker run -p`).

**The `.env.example` fix is a genuine, not cosmetic, security fix.** `.env.example` is meant to be committed to git — that's the whole point of it, a template for what `.env` should look like. The one in this repo had a real-shaped Gemini API key and what looks like a personal password in it instead of placeholders. A `.env.example` with working-looking credentials in it is a leak waiting to happen the moment someone reuses a repo's example values as-is (which happens more than it should) or a secret-scanner flags it in a public repo. Swapped for actual placeholders; see the note at the top of `DEPLOYMENT.md` about rotating the values that were in the *actual* (gitignored) `.env` too, since anything that's sat in a local file is worth treating as already somewhat exposed.

**GitHub Actions gates deploys; it doesn't replace Render/Vercel's own git integration.** Both platforms already redeploy on push to `main` on their own once connected — that's not something this workflow adds. What it adds is a test-gated *alternative* path via deploy hooks, off by default (`USE_DEPLOY_HOOKS` repo variable). Running both isn't broken, just redundant; `DEPLOYMENT.md`'s "Two ways this can trigger a deploy" section explains the tradeoff instead of picking one, since it depends on whether failing tests should be able to block a deploy.

## Running it

Full instructions in `DEPLOYMENT.md`. Short version:

```bash
# 1. Railway → provision MySQL → apply backend/db/careerpulse_schema.sql
# 2. Render → New Blueprint → this repo → fill in the secret env vars
# 3. Vercel → import repo → Root Directory: frontend → set VITE_API_BASE_URL
# 4. Render → set ALLOWED_ORIGINS to the Vercel URL → redeploy
```

*Next: Phase 20 — README, architecture diagram, API docs, resume bullet points, and interview Q&A for the finished project.*
