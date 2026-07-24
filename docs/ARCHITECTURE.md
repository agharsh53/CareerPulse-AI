# Architecture

## System overview

```mermaid
flowchart LR
    subgraph Client
        FE[React SPA<br/>Vercel]
    end

    subgraph Backend[Spring Boot API — Render]
        SEC[JwtFilter / SecurityConfig]
        CTRL[Controllers]
        SVC[Services]
        REPO[Spring Data JPA Repositories]
    end

    DB[(MySQL<br/>Railway)]
    GEMINI[Google Gemini API]

    FE -- HTTPS + JWT --> SEC --> CTRL --> SVC --> REPO --> DB
    SVC -- resume text --> GEMINI
    GEMINI -- ATS score + suggestions --> SVC
```

Three independently-deployed pieces (Phase 19): the React SPA on Vercel, the Spring Boot API on Render, and MySQL on Railway. The API is the only piece that talks to Gemini — the API key never reaches the browser.

## Entity relationship diagram

```mermaid
erDiagram
    USER ||--o{ RESUME : uploads
    RESUME ||--o{ RESUME_ANALYSIS : "analyzed into"
    JOB_DESCRIPTION ||--o{ RESUME_ANALYSIS : "matched against"
    RESUME_ANALYSIS ||--|| ANALYSIS_HISTORY : "logged as"

    USER {
        bigint id PK
        varchar name
        varchar email UK
        varchar password_hash
        varchar role
        datetime created_at
    }
    RESUME {
        bigint id PK
        bigint user_id FK
        varchar file_name
        varchar file_type
        int file_size_kb
        varchar storage_path
        datetime uploaded_at
    }
    JOB_DESCRIPTION {
        bigint id PK
        bigint user_id FK
        varchar job_title
        text description_text
        datetime created_at
    }
    RESUME_ANALYSIS {
        bigint id PK
        bigint resume_id FK
        bigint job_description_id FK "nullable — null for a plain analysis"
        int ats_score
        json strengths
        json weaknesses
        json missing_skills
        json grammar_suggestions
        decimal skill_match_percent
        decimal keyword_match_percent
        decimal experience_match_percent
        decimal interview_probability
        datetime analyzed_at
    }
    ANALYSIS_HISTORY {
        bigint id PK
        bigint user_id FK
        bigint analysis_id FK
        bigint resume_id FK
        int ats_score
        datetime created_at
    }
```

Full column definitions, indexes, and constraints: `backend/db/careerpulse_schema.sql` (Phase 2).

## Authentication flow

```mermaid
sequenceDiagram
    participant U as User
    participant FE as React SPA
    participant API as Spring Boot API
    participant DB as MySQL

    U->>FE: submits email + password
    FE->>API: POST /api/auth/login
    API->>DB: look up user by email
    DB-->>API: user row (bcrypt hash)
    API->>API: verify password, sign JWT (access + refresh)
    API-->>FE: 200 { accessToken, refreshToken, ... }
    FE->>FE: store tokens (Axios interceptor attaches accessToken)
    FE-->>U: redirect to dashboard

    Note over FE,API: every subsequent request
    FE->>API: Authorization: Bearer <accessToken>
    API->>API: JwtFilter validates signature + expiry
    API-->>FE: 200 (or 401 if expired → FE calls /api/auth/refresh)
```

## Resume analysis flow (Phases 5–8)

```mermaid
sequenceDiagram
    participant U as User
    participant FE as React SPA
    participant API as Spring Boot API
    participant DB as MySQL
    participant AI as Gemini API

    U->>FE: uploads resume (PDF/DOCX)
    FE->>API: POST /api/resumes/upload
    API->>DB: save file metadata
    API-->>FE: 201 { resumeId, ... }

    FE->>API: POST /api/resumes/{id}/parse
    API->>API: PDFBox/POI text extraction
    API-->>FE: 200 { name, email, skills, ... }

    FE->>API: POST /api/analysis/{resumeId}
    API->>AI: prompt: resume text → structured JSON
    AI-->>API: ATS score, strengths, weaknesses, suggestions
    API->>DB: persist ResumeAnalysis + AnalysisHistory
    API-->>FE: 201 ResumeAnalysisResponse

    opt Job description matching
        FE->>API: POST /api/analysis/{resumeId}/match { jobTitle, descriptionText }
        API->>AI: prompt: resume + JD → match metrics
        AI-->>API: skill/keyword/experience match %, interview probability
        API->>DB: persist as a second ResumeAnalysis row
        API-->>FE: 201 ResumeAnalysisResponse
    end
```

## Deployment topology

See [`../DEPLOYMENT.md`](../DEPLOYMENT.md) for the full Railway → Render → Vercel setup, environment variables, and CORS wiring. Short version: Vercel builds `frontend/` with `VITE_API_BASE_URL` baked in at build time; Render builds `backend/Dockerfile` and binds to the `PORT` it injects; both connect to a single Railway MySQL instance whose JDBC URL is passed to Render as `DB_URL`.
