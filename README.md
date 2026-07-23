# CareerPulse AI

AI-powered resume analyzer & ATS score checker. Java/Spring Boot backend
+ React frontend + MySQL, fully Dockerized as of Phase 17.

This is the point where the two previously-separate deliverables
(`careerpulse-backend/`, `careerpulse-frontend/` from Phases 3–16) come
together into one repo, since Docker Compose is inherently about
running them as one system.

## Quick start

Requires Docker and Docker Compose (Docker Desktop includes both).

```bash
cp .env.example .env
# edit .env — at minimum set JWT_SECRET; GEMINI_API_KEY can stay blank
# until you want the AI analysis endpoints to work

docker compose up --build
```

Then visit:
- Frontend: http://localhost
- Backend API / Swagger UI: http://localhost:8080/swagger-ui.html

First startup takes longer (building both images, MySQL initializing
and running the Phase 2 schema script). Subsequent `docker compose up`
runs are much faster thanks to Docker's layer caching.

## What's running

| Service | Image | Port | Notes |
|---|---|---|---|
| `mysql` | `mysql:8.0` | 3306 | Schema auto-applied from `backend/db/careerpulse_schema.sql` on first start only |
| `backend` | built from `backend/Dockerfile` | 8080 | Spring Boot, `prod` profile, waits for MySQL's healthcheck before starting |
| `frontend` | built from `frontend/Dockerfile` | 80 | Vite build served by Nginx, with SPA fallback routing |

All three sit on one Docker network (`careerpulse-net`) and reach each
other by service name — the backend's DB URL is
`jdbc:mysql://mysql:3306/...`, not `localhost`, since `localhost` inside
a container means the container itself, not the host machine or a
sibling container.

## Data persistence

Two named volumes:
- `mysql_data` — the MySQL data directory. Survives `docker compose down`; only removed with `docker compose down -v`.
- `resume_uploads` — the backend's local resume file storage (Phase 5). Same persistence behavior.

## Rebuilding after code changes

```bash
docker compose up --build          # rebuild anything that changed
docker compose up --build backend  # rebuild just one service
```

## Stopping

```bash
docker compose down          # stops containers, keeps volumes (your data survives)
docker compose down -v       # also deletes volumes — full reset, including the database
```

## Project structure

```
careerpulse-ai/
├── docker-compose.yml
├── .env.example
├── backend/               → Spring Boot app (Phases 3–10, 16)
│   ├── Dockerfile
│   ├── .dockerignore
│   └── db/
│       └── careerpulse_schema.sql   → Phase 2 schema, auto-applied by MySQL on first start
└── frontend/              → React app (Phases 11–16)
    ├── Dockerfile
    ├── nginx.conf
    └── .dockerignore
```

Each subproject keeps its own `README.md` with details specific to that
half of the stack (running it standalone outside Docker, folder
structure, phase-by-phase design notes, etc.).
