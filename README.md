# CareerPulse AI

AI-powered resume analyzer and ATS score checker. Upload a resume, get a Gemini-powered ATS score with concrete suggestions, match it against a specific job description, and track improvement over time from a dashboard.

**Live:** [career-pulse-ai-omega.vercel.app](https://career-pulse-ai-omega.vercel.app/login) · API: `https://careerpulse-ai-sq0a.onrender.com` · [Swagger UI](https://careerpulse-ai-sq0a.onrender.com/swagger-ui.html)

> The backend is on Render's free tier and sleeps after 15 minutes idle — the first request after a while can take 30–60s to wake it up. That's expected, not a bug.

---

## Features

- **JWT authentication** — register/login, access + refresh tokens, role-based access (`USER` / `ADMIN`)
- **Resume upload** — PDF and DOCX, validated for size and format, stored with metadata in MySQL
- **Resume parsing** — Apache PDFBox/POI extraction of name, email, phone, education, skills, projects, experience, certifications
- **AI resume analysis** — Google Gemini scores the resume 0–100 and returns strengths, weaknesses, missing skills, and grammar/formatting/project/career suggestions
- **Job description matching** — paste a job listing, get skill match %, keyword match %, experience match %, and an interview-probability estimate against that specific role
- **Analysis history** — every run is saved; filterable by score range and date, searchable, sortable, paginated
- **Dashboard** — total resumes, average/highest ATS score, recent analyses, a monthly-analysis-volume chart, and a skill-distribution chart
- **PDF reports** — downloadable report per analysis
- **Fully Dockerized** — one `docker compose up` runs MySQL, backend, and frontend together

## Tech stack

| Layer | Technology |
|---|---|
| Frontend | React 18, React Router, Material UI, Axios, Chart.js, Vite |
| Backend | Java 21, Spring Boot 3, Spring Security, JWT, Spring Data JPA/Hibernate |
| Database | MySQL 8 |
| AI | Google Gemini API |
| Parsing | Apache PDFBox, Apache POI |
| Infra | Docker, Docker Compose, GitHub Actions, Swagger/OpenAPI |
| Hosting | Vercel (frontend), Render (backend), Railway (MySQL) |

## Architecture

```
┌──────────────┐     HTTPS / REST      ┌────────────────────┐     JDBC       ┌───────────────┐
│   React SPA   │ ───────────────────▶ │   Spring Boot API   │ ─────────────▶ │  MySQL         │
│   (Vercel)    │ ◀─────────────────── │      (Render)        │ ◀───────────── │  (Railway)     │
└──────────────┘   JWT in Authorization └─────────┬───────────┘                └───────────────┘
                          header                  │
                                                   │ HTTPS
                                                   ▼
                                          ┌───────────────────┐
                                          │ Google Gemini API │
                                          └───────────────────┘
```

Full request-flow, sequence diagrams, and the ER diagram are in [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md).

## Project structure

```
careerpulse-ai/
├── docker-compose.yml
├── render.yaml                 → Render Blueprint (backend)
├── .env.example
├── DEPLOYMENT.md                → Railway + Render + Vercel, step by step
├── .github/workflows/ci-cd.yml → test gate + optional deploy hooks
├── docs/
│   ├── ARCHITECTURE.md         → diagrams, request flow, ER diagram
│   ├── API_DOCUMENTATION.md    → every endpoint, request/response shapes
│   └── INTERVIEW_QA.md         → 50 Q&A covering this project's stack
├── backend/                    → Spring Boot app
│   ├── Dockerfile
│   ├── db/careerpulse_schema.sql
│   └── src/main/java/com/careerpulse/careerpulse_backend/
│       ├── controller/  service/  repository/  entity/  dto/
│       └── security/    config/   exception/
└── frontend/                   → React app
    ├── Dockerfile
    ├── vercel.json
    └── src/
        ├── pages/  components/  context/  routes/  api/  hooks/
```

## Getting started (Docker — recommended)

```bash
git clone <this-repo>
cd careerpulse-ai
cp .env.example .env
# edit .env — at minimum set JWT_SECRET (openssl rand -base64 48);
# GEMINI_API_KEY can stay blank until you want AI analysis to work

docker compose up --build
```

- Frontend: http://localhost
- Backend / Swagger: http://localhost:8080/swagger-ui.html

```bash
docker compose down       # stop, keep data
docker compose down -v    # stop, wipe volumes (full reset)
```

## Getting started (without Docker)

**Backend** — needs Java 21, Maven, a local MySQL:
```bash
cd backend
cp .env.example ../.env   # or export DB_USERNAME/DB_PASSWORD/JWT_SECRET directly
mysql -u root -p careerpulse_ai < db/careerpulse_schema.sql
./mvnw spring-boot:run
```

**Frontend** — needs Node 20:
```bash
cd frontend
npm install
npm run dev
```

## Testing

```bash
cd backend
./mvnw test      # unit tests only
./mvnw verify     # unit + Testcontainers-backed integration tests
```

```bash
cd frontend
npm run lint
```

CI runs both automatically on every push/PR — see `.github/workflows/ci-cd.yml`.

## Deployment

Live on Vercel (frontend) + Render (backend) + Railway (MySQL). Full step-by-step, environment variable reference, and rollback notes: [`DEPLOYMENT.md`](DEPLOYMENT.md).

## Documentation

- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — system architecture, ER diagram, sequence diagrams
- [`docs/API_DOCUMENTATION.md`](docs/API_DOCUMENTATION.md) — full REST API reference
- [`docs/INTERVIEW_QA.md`](docs/INTERVIEW_QA.md) — 50 interview Q&A on this project's stack and decisions
- Interactive API docs: [Swagger UI](https://careerpulse-ai-sq0a.onrender.com/swagger-ui.html)

## Resume project description (ATS-friendly)

- Architected and built a full-stack AI resume analyzer (Java 21, Spring Boot 3, React, MySQL) with JWT-secured REST APIs, deployed across Render, Vercel, and Railway with CI/CD via GitHub Actions.
- Integrated Google Gemini API and Apache PDFBox/POI to deliver automated ATS scoring, job-description matching, and skill-gap analysis from parsed resume content, cutting manual resume review time.
- Designed a normalized MySQL schema and paginated analysis-history/dashboard APIs supporting filtering, sorting, and aggregate reporting across thousands of stored analyses.

## Future enhancements

- Real password-reset email flow (Phase 4 currently ships the endpoint structure only)
- Resume version comparison — track ATS score change across edits of the same resume
- LinkedIn profile import as an alternate input source
- Multi-language resume support
- Recruiter-facing bulk-screening mode (rank many resumes against one job description)
- WebSocket-based live analysis progress instead of polling
- Admin analytics dashboard (platform-wide usage, not just per-user)

## License

Add a license of your choice (MIT is a common default for portfolio projects) — none is currently specified in this repo.
