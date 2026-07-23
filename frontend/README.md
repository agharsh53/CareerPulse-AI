# CareerPulse AI — Frontend (Phase 15: AI Result Page)

React + Vite + Material UI. The full user journey now works end to end:
sign up → log in → upload a resume → analyze it → read the ATS score,
strengths/weaknesses, missing skills, and suggestions → optionally
match it against a job description in place.

## Stack

- React 18 + Vite
- React Router (nested routes under `DashboardLayout`: `/`, `/resumes/upload`, `/analysis/:analysisId`)
- Material UI (custom theme in `src/theme.js` — Space Grotesk + Inter, teal/amber palette)
- Chart.js + react-chartjs-2 (dashboard charts)
- Axios (`src/api/`, with upload progress via `onUploadProgress`)
- Context API (`src/context/AuthContext.jsx`)

## Folder structure

```
src/
├── api/
│   ├── axiosClient.js        → base instance + auth header + refresh-on-401 interceptor
│   ├── authApi.js            → register/login/logout calls
│   ├── dashboardApi.js       → summary/charts calls                        (Phase 13)
│   ├── resumeApi.js          → upload/list/delete calls                    (Phase 14)
│   └── analysisApi.js        → run/fetch/match analysis calls              (Phase 15)
├── components/
│   ├── AuthLayout.jsx        → shared split-screen branded layout          (Phase 12)
│   ├── DashboardLayout.jsx   → sidebar + navbar + profile menu shell       (Phase 13)
│   ├── StatCard.jsx          → summary metric card                        (Phase 13)
│   ├── RecentAnalysesList.jsx → links through to the result page          (Phase 13/15)
│   ├── ResumeDropzone.jsx    → drag & drop + client-side validation        (Phase 14)
│   ├── ResumeList.jsx        → uploaded-resumes list, analyze is now live  (Phase 14/15)
│   ├── ScoreGauge.jsx        → semicircular ATS score gauge                (Phase 15)
│   ├── analysis/
│   │   ├── BulletCard.jsx       → strengths/weaknesses/missing skills
│   │   ├── SuggestionsTabs.jsx  → grammar/formatting/project/career, tabbed
│   │   ├── MatchMetrics.jsx     → skill/keyword/experience match + interview probability
│   │   └── JobMatchForm.jsx     → paste-a-JD, run match in place
│   └── charts/
│       ├── chartSetup.js
│       ├── MonthlyAnalysisChart.jsx
│       └── SkillDistributionChart.jsx
├── pages/
│   ├── auth/                 → LoginPage, SignupPage                       (Phase 12)
│   ├── dashboard/
│   │   └── DashboardPage.jsx                                               (Phase 13)
│   ├── resume/
│   │   └── ResumeUploadPage.jsx → upload flow + resumes list, analyze wired (Phase 14/15)
│   └── analysis/
│       └── AnalysisResultPage.jsx → the full result page                  (Phase 15)
├── context/
│   └── AuthContext.jsx
├── routes/
│   ├── AppRoutes.jsx
│   └── ProtectedRoute.jsx
├── hooks/
│   └── useAuth.js
├── utils/
│   ├── tokenStorage.js
│   ├── formatFileSize.js
│   └── scoreColor.js         → shared ATS-score-to-color thresholds        (Phase 15)
├── theme.js
└── main.jsx
```

## Running locally

```bash
npm install
cp .env.example .env.local   # adjust VITE_API_BASE_URL if your backend runs elsewhere
npm run dev
```

Opens on `http://localhost:5173`. Expects the backend (Phases 3–10)
running on `http://localhost:8080`.

## AI result page notes

- **No dedicated "job description matching" phase exists** anywhere in
  the 20-phase plan's frontend track (11–16) — Phase 8 built the
  backend, but the only frontend field it's ever explicitly asked for
  is "Keyword Match" in this phase's spec. So the job-match UI (paste a
  JD, get match percentages) lives inside this page rather than getting
  its own: it's a collapsed `JobMatchForm` at the bottom that expands on
  click, and match data displays via `MatchMetrics` — but only when
  `skillMatchPercent` etc. are non-null, i.e. only for analyses that
  actually went through the match endpoint.
- **Running a match creates a new analysis** (that's how the Phase 8
  backend is designed — one row per analysis event), so submitting the
  form navigates to the new analysis's URL rather than mutating the
  page in place. Falling back to the browser's back button returns to
  the plain analysis, which is still there.
- **"Download report" is a visible, disabled button**, not a hidden
  feature — tooltip says "PDF reports arrive in Phase 16", same honest-stub
  pattern used for previous phases' not-yet-built features.
- **Four suggestion categories (grammar/formatting/project/career) share
  one tabbed card** instead of four separate cards — same data, much
  less vertical space, and nothing is hidden by default (each tab shows
  its item count).
- **The gauge is a genuine SVG arc**, not a disguised MUI component —
  continues the "vital sign" motif from the Phase 12 branding (a pulse
  reading, not an arbitrary progress bar), colored via the same
  success/warning/error thresholds used on the dashboard's recent
  analyses list (now shared from `utils/scoreColor.js` instead of
  being defined twice).
- **The dashboard's recent-analyses rows are now clickable**, linking
  straight into this page — a small Phase 13 revisit, but it's the
  first moment there's somewhere useful for them to lead to.

## Resume upload notes

- **Client-side validation mirrors the backend, doesn't replace it.**
  `ResumeDropzone` checks extension (pdf/docx) and size (5 MB) before
  ever hitting the network — instant feedback instead of a round trip
  to find out a file is rejected. The backend (Phase 5) independently
  re-validates everything regardless; the frontend check is a UX
  nicety, not the security boundary.
- **"Analyze" now actually analyzes.** It calls the live Gemini
  integration (Phase 7) on the backend, which can take a few seconds —
  the button shows an inline spinner rather than blocking the whole
  page, and success navigates straight to the result page with the
  freshly-returned data already in hand (no extra fetch).
- **Upload progress is real, not simulated** — `resumeApi.js` passes
  Axios's `onUploadProgress` callback through to a `LinearProgress`
  bar, driven by actual bytes-sent-so-far from the multipart request.

## Dashboard notes

- **Routing is nested on purpose.** `/` renders `DashboardLayout`
  (sidebar/navbar shell) with `DashboardPage` as its `index` route.
  Phase 14's resume upload page and Phase 15's analysis result page can
  be added as sibling `<Route>`s under the same parent and automatically
  inherit the shell — no restructuring needed when that happens.
- **Sidebar nav includes a disabled "Upload resume" item** (tooltip:
  "Coming soon") pointing at `/resumes/upload`, a route that doesn't
  exist until Phase 14. This previews the intended navigation structure
  without shipping a broken link.
- **Empty-state copy, not blank charts.** A brand-new account has no
  analyses yet — both charts and the recent-analyses list show a short
  explanatory message instead of an empty canvas, so the dashboard
  doesn't look broken on first login.
- **Profile** lives in the navbar's avatar menu (name, email, log out)
  rather than a separate page — there's no dedicated profile page in
  the project plan, and a dropdown is proportionate to how little
  profile management exists so far.

## Auth flow notes (from Phase 12, still relevant)

- **Token storage**: both access and refresh tokens live in
  `localStorage` (see the tradeoff comment at the top of
  `utils/tokenStorage.js` — httpOnly cookies would be the hardened
  alternative, but the backend doesn't issue cookies).
- **No `/me` endpoint exists yet**, so "am I logged in" on page load is
  optimistic: if a token is in storage, we trust it until the first API
  call proves otherwise (a 401 triggers the refresh flow; if that also
  fails, you're bounced to `/login`).
- **Concurrent 401s** (e.g. several dashboard requests failing at once
  as a token expires) share a single in-flight refresh call rather than
  each independently racing to refresh — see `axiosClient.js`.

## Why Vite over Create React App

CRA is no longer actively maintained; Vite is the current standard for
new React projects — faster dev server (native ES modules, no bundling
in dev), faster builds, and a much smaller, simpler config surface.
