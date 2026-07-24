# API Documentation

Base URL: `https://careerpulse-ai-sq0a.onrender.com` (production) · `http://localhost:8080` (local)
Interactive docs: `/swagger-ui.html` · OpenAPI spec: `/api-docs`

All endpoints are prefixed `/api`. Except where noted "Public", every endpoint requires:

```
Authorization: Bearer <accessToken>
```

Access tokens expire in 15 minutes (`900000` ms); refresh tokens in 7 days (`604800000` ms) — see `jwt.access-token-expiration-ms` / `jwt.refresh-token-expiration-ms`.

---

## Authentication — `/api/auth`

### `POST /api/auth/register` — Public
Create a new user account.

```json
// Request
{ "name": "Jane Doe", "email": "jane@example.com", "password": "at-least-8-chars" }

// 201 Response
{
  "accessToken": "...", "refreshToken": "...", "tokenType": "Bearer",
  "userId": 1, "name": "Jane Doe", "email": "jane@example.com", "role": "USER"
}
```

### `POST /api/auth/login` — Public
```json
// Request
{ "email": "jane@example.com", "password": "..." }
// 200 Response — same shape as register
```

### `POST /api/auth/refresh` — Public
```json
// Request
{ "refreshToken": "..." }
// 200 Response — new access + refresh token pair
```

### `POST /api/auth/logout` — Auth required
Invalidates the current user's refresh token. `200 { "success": true, "message": "Logged out successfully" }`

### `POST /api/auth/forgot-password` — Public
Structure-only endpoint (Phase 4) — accepts an email, always returns a generic success message regardless of whether the email is registered (deliberate: never confirm/deny account existence).

```json
{ "email": "jane@example.com" }
// 200 { "success": true, "message": "If an account with that email exists, password reset instructions have been sent" }
```

---

## Resumes — `/api/resumes`

### `POST /api/resumes/upload` — Auth required
`multipart/form-data`, field name `file`. Accepts PDF/DOCX up to the configured size limit (5MB by default, `app.resume.max-size-kb`).

```json
// 201 Response
{ "id": 12, "fileName": "jane_resume.pdf", "fileType": "application/pdf", "fileSizeKb": 184, "uploadedAt": "2026-07-20T10:15:00" }
```

### `GET /api/resumes` — Auth required
List the current user's resumes. `200 [ResumeResponse, ...]`

### `GET /api/resumes/{id}` — Auth required
Single resume's metadata. `200 ResumeResponse` · `404` if not found or not owned by the caller.

### `DELETE /api/resumes/{id}` — Auth required
`204 No Content`

---

## Resume parsing — `/api/resumes/{id}/parse`

### `POST /api/resumes/{id}/parse` — Auth required
Extracts and structures text from a previously-uploaded resume (PDFBox for PDF, POI for DOCX).

```json
// 200 Response
{
  "resumeId": 12, "name": "Jane Doe", "email": "jane@example.com", "phone": "+1 555 0100",
  "education": "B.Tech Computer Science, ...", "skills": ["Java", "Spring Boot", "React"],
  "projects": "...", "experience": "...", "certifications": "...", "rawTextLength": 4213
}
```

---

## AI analysis — `/api/analysis`

### `POST /api/analysis/{resumeId}` — Auth required
Runs Gemini analysis on a resume (parses it first internally if not already parsed).

```json
// 201 Response
{
  "analysisId": 5, "resumeId": 12, "atsScore": 78,
  "strengths": ["Clear quantified achievements", "..."],
  "weaknesses": ["No summary section", "..."],
  "missingSkills": ["Docker", "Kubernetes"],
  "grammarSuggestions": ["..."], "formattingSuggestions": ["..."],
  "projectSuggestions": ["..."], "careerSuggestions": ["..."],
  "jobDescriptionId": null, "jobTitle": null,
  "skillMatchPercent": null, "keywordMatchPercent": null,
  "experienceMatchPercent": null, "interviewProbability": null,
  "analyzedAt": "2026-07-20T10:20:00"
}
```

### `POST /api/analysis/{resumeId}/match` — Auth required
Matches the resume against a specific job description (Phase 8). Same response shape as above, but with the job-match fields populated instead of null.

```json
// Request
{ "jobTitle": "Backend Engineer", "descriptionText": "We are looking for..." }
```

### `GET /api/analysis/{analysisId}` — Auth required
Fetch one previously-run analysis. `200 ResumeAnalysisResponse`

### `GET /api/analysis/resume/{resumeId}` — Auth required
List every analysis ever run against a given resume. `200 [ResumeAnalysisResponse, ...]`

---

## Analysis history — `/api/history`

### `GET /api/history` — Auth required
Query params (all optional): `search`, `minScore`, `maxScore`, `from`, `to` (ISO datetime), `page`, `size` (default 20), `sort` (e.g. `atsScore,desc`; default `createdAt,desc`).

```json
// 200 Response
{
  "content": [
    { "historyId": 30, "analysisId": 5, "resumeId": 12, "resumeName": "jane_resume.pdf", "atsScore": 78, "createdAt": "2026-07-20T10:20:00" }
  ],
  "page": 0, "size": 20, "totalElements": 1, "totalPages": 1, "last": true
}
```

### `DELETE /api/history/{id}` — Auth required
`204 No Content`

---

## Dashboard — `/api/dashboard`

### `GET /api/dashboard/summary` — Auth required (`USER` or `ADMIN`)
```json
{
  "totalResumes": 4, "averageAtsScore": 71.5, "highestAtsScore": 89,
  "recentAnalyses": [ /* AnalysisHistoryResponse[] */ ]
}
```

### `GET /api/dashboard/charts` — Auth required (`USER` or `ADMIN`)
```json
{
  "monthlyAnalysisChart": [ { "month": "2026-06", "count": 3 }, { "month": "2026-07", "count": 5 } ],
  "skillDistribution": [ { "skill": "React", "count": 9 }, { "skill": "Docker", "count": 2 } ]
}
```

---

## Reports — `/api/reports`

### `GET /api/reports/{analysisId}` — Auth required
Streams a generated PDF report. `Content-Type: application/pdf`, `Content-Disposition: attachment; filename="..."`.

---

## Error format

Validation and business-logic errors return a consistent shape from the global exception handler:

```json
{
  "timestamp": "2026-07-20T10:20:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Password must be between 8 and 72 characters",
  "path": "/api/auth/register"
}
```

| Status | Meaning |
|---|---|
| 400 | Validation failure (missing/malformed field) |
| 401 | Missing, invalid, or expired JWT |
| 403 | Valid JWT, insufficient role (e.g. non-admin hitting an admin route) |
| 404 | Resource not found, or found but not owned by the caller |
| 500 | Unexpected server error (includes Gemini API failures after retries are exhausted) |

## Roles

| Role | Access |
|---|---|
| `USER` | Everything under their own data — resumes, analyses, history, dashboard |
| `ADMIN` | Everything a `USER` can do, plus `/api/admin/**` (reserved for future platform-wide endpoints — none implemented yet) |

All resource-scoped endpoints (`resumes`, `analysis`, `history`) filter by the authenticated caller — there's no way to read or delete another user's data through these APIs, regardless of role.
