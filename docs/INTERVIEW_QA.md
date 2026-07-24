# Interview Questions & Answers

50 questions organized by topic, written against how this specific project (CareerPulse AI) actually implements each thing — not generic textbook answers. Good for interview prep or for explaining design decisions to a reviewer.

## Java & Spring Boot fundamentals

**1. Why Spring Boot over plain Spring MVC for this project?**
Auto-configuration removes the boilerplate of manually wiring a `DispatcherServlet`, view resolvers, and dozens of beans — `spring-boot-starter-web` gets an embedded Tomcat server and sensible defaults with one dependency. For a project targeting Docker deployment, an embedded server also means the artifact is a single runnable jar, no external servlet container to install.

**2. What's the difference between `@Component`, `@Service`, and `@Repository`?**
All three register a class as a Spring-managed bean; they're functionally identical at the container level but signal intent. `@Service` marks business logic (this project's `ResumeAnalysisService`, `JobMatchService`, etc.), `@Repository` marks data-access classes and additionally enables Spring's exception translation (JDBC exceptions become Spring's `DataAccessException` hierarchy), `@Component` is the generic catch-all the other two specialize.

**3. How does `@RequiredArgsConstructor` (Lombok) relate to dependency injection here?**
Every controller and service in this project uses constructor injection via `final` fields plus `@RequiredArgsConstructor`, which generates the constructor Spring uses for autowiring. Constructor injection over field injection (`@Autowired` on a field) makes dependencies explicit, immutable, and testable without reflection — you can `new AuthController(mockAuthService)` directly in a unit test.

**4. What does `@Valid` do on a controller parameter?**
Triggers Bean Validation (Jakarta Validation) against the annotations on the DTO — `@NotBlank`, `@Email`, `@Size`, etc. on `RegisterRequest`, for example. A failing validation throws `MethodArgumentNotValidException`, which the global exception handler catches and turns into the project's standard 400 error shape.

**5. Why DTOs instead of returning entities directly from controllers?**
Entities carry JPA proxies, lazy-loaded collections, and internal fields (like the bcrypt password hash on `User`) that shouldn't leave the API boundary. DTOs (`ResumeResponse`, `AuthResponse`, etc.) give explicit control over exactly what's serialized, decoupling the API contract from the database schema so one can change without breaking the other.

**6. What's `@Builder` (Lombok) doing on the response DTOs?**
Generates a fluent builder (`ResumeAnalysisResponse.builder().atsScore(78)...build()`) instead of a large constructor call or a bunch of setters. Reads clearly when a DTO has ten-plus optional-looking fields, like `ResumeAnalysisResponse` does — most of which are only populated for job-match analyses.

**7. What's the application's exception-handling strategy?**
A global `@RestControllerAdvice` catches specific exceptions (validation failures, not-found, unauthorized access to someone else's resource) and maps each to the right HTTP status and a consistent JSON error body — see `docs/API_DOCUMENTATION.md`'s error format section. Uncaught exceptions fall through to a 500 handler rather than leaking a stack trace to the client.

**8. Why Maven over Gradle?**
No strong technical requirement either way for a project this size — Maven was chosen for its more rigid, declarative `pom.xml` (versus Gradle's Groovy/Kotlin DSL), which keeps dependency management explicit and predictable, and it's what most Spring Boot tutorials and Spring Initializr default to.

## Spring Security & JWT

**9. Walk through what happens on a login request.**
`AuthController.login` delegates to `AuthService`, which loads the user by email, verifies the submitted password against the stored bcrypt hash via `PasswordEncoder.matches()`, and — if valid — generates a signed access token and refresh token pair via `JwtUtil`. The response includes both tokens plus basic user info; no session is created server-side (`SessionCreationPolicy.STATELESS`).

**10. How does the backend validate a token on every subsequent request?**
`JwtFilter`, registered before `UsernamePasswordAuthenticationFilter` in the security chain, extracts the `Authorization: Bearer <token>` header, verifies the signature and expiry via `JwtUtil`, and — if valid — loads the user and populates the `SecurityContext` so `@AuthenticationPrincipal User currentUser` resolves correctly in controllers.

**11. Why two tokens (access + refresh) instead of one long-lived token?**
A short-lived access token (15 min) limits the damage window if it's intercepted, while a longer-lived refresh token (7 days) lets the frontend silently get a new access token without forcing the user to log in again constantly. It's the standard tradeoff between security (short-lived) and UX (infrequent re-auth).

**12. Where are refresh tokens stored and how are they invalidated on logout?**
Refresh tokens are tracked server-side (tied to the user record) rather than being purely stateless, specifically so `/api/auth/logout` can invalidate one — a purely stateless JWT can't be "revoked" before its natural expiry, which is a real limitation of JWTs the refresh-token design works around.

**13. Why does `/api/auth/forgot-password` return the same message whether or not the email exists?**
To avoid user enumeration — if the response differed ("no account with that email" vs. "reset email sent"), an attacker could use the endpoint to check which emails are registered. Returning an identical generic message either way closes that side channel.

**14. How is password storage secured?**
BCrypt (`BCryptPasswordEncoder`), which is deliberately slow and includes a per-password salt automatically — unlike a fast hash like SHA-256, BCrypt's cost factor makes brute-forcing a stolen hash database computationally expensive.

**15. What's `@EnableMethodSecurity` doing, and how does role-based access actually get enforced?**
It enables method-level authorization annotations. In this project, role checks are mostly done at the URL level in `SecurityConfig`'s `authorizeHttpRequests` — `/api/admin/**` requires `ROLE_ADMIN`, `/api/dashboard/**` requires `USER` or `ADMIN` — rather than annotating every service method, which keeps the access rules in one readable place.

**16. How is CORS configured, and why did it change in the deployment phase?**
`SecurityConfig` exposes a `CorsConfigurationSource` bean listing allowed origins. During local development this was a hardcoded localhost list; once a real frontend existed on Vercel, it became `${app.cors.allowed-origins}`, driven by an `ALLOWED_ORIGINS` environment variable in Render — hardcoding a production domain into source code would mean a code change and redeploy every time the frontend's domain changes.

**17. Why not just set `Access-Control-Allow-Origin: *`?**
The API issues JWTs and returns resume/PII data behind `allowCredentials(true)`; browsers actually forbid combining a wildcard origin with credentialed requests, and even where they didn't, an open CORS policy on an authenticated API is unnecessary exposure for no real benefit.

**18. What does `csrf().disable()` mean here, and is it safe?**
CSRF protection defends against a browser automatically attaching *cookies* to a forged cross-site request. This API is stateless and cookie-free — auth is a bearer token the frontend explicitly attaches via an Axios interceptor, which a malicious site can't do on the victim's behalf — so CSRF isn't a relevant threat model here, and disabling it is standard practice for token-based stateless APIs.

## Database, JPA & Hibernate

**19. Walk through the core entity relationships.**
`User` 1-to-many `Resume` (a user can upload several); `Resume` 1-to-many `ResumeAnalysis` (each analysis run is a new row, preserving history); `JobDescription` 1-to-many `ResumeAnalysis` for match-type analyses; each `ResumeAnalysis` has a corresponding `AnalysisHistory` row for the dashboard/history views. Full diagram in `docs/ARCHITECTURE.md`.

**20. Why `ddl-auto=validate` instead of `update` in production?**
`update` lets Hibernate infer and apply schema changes automatically from entity classes — convenient locally, dangerous in production, where an unreviewed auto-generated `ALTER TABLE` against real data is exactly the kind of surprise you don't want. `validate` instead makes the app refuse to start if the entities and actual schema disagree, forcing schema changes to go through an explicit, reviewed SQL script (`careerpulse_schema.sql`) instead.

**21. How are the JSON-like fields (strengths, weaknesses, missing skills) stored in MySQL?**
As JSON columns (or serialized text, depending on the exact schema script) rather than separate join tables — these are inherently list-of-strings data with no need for relational querying into individual items, so a JSON column avoids an unnecessary one-to-many table explosion for what's really just structured output from a single Gemini call.

**22. Why is `jobDescriptionId` (and the match-percent fields) nullable on `ResumeAnalysis` rather than a separate table?**
A plain analysis (Phase 7) and a job-match analysis (Phase 8) share almost every field — score, strengths, weaknesses, suggestions — and only differ in a handful of match-specific fields. One table with nullable match columns avoids duplicating the shared columns across two tables and two services just to represent what's really the same entity used two ways.

**23. How does pagination work on the history endpoint?**
Spring Data's `Pageable`, bound automatically from `?page=0&size=20&sort=atsScore,desc` query params via `@PageableDefault`. The repository method returns a `Page<AnalysisHistory>`, which the service maps into the project's own `PageResponse<T>` DTO rather than exposing Spring's internal `Page` type directly on the API contract.

**24. Why maintain both `AnalysisHistory` and `ResumeAnalysis` as separate tables when they're closely related?**
`ResumeAnalysis` holds the full result payload (potentially large — several suggestion lists); `AnalysisHistory` is a lightweight summary row (score, resume name, timestamp) purpose-built for fast filtering/sorting/pagination on the history screen without pulling the full JSON payload of every row just to render a list.

**25. What indexes matter most on this schema, and why?**
`user_id` on `resume`, `resume_analysis`, and `analysis_history` (every query is scoped to "the current user's data"), plus `email` (unique) on `user` for login lookups. `created_at`/`analyzed_at` benefit from an index too, since history is sorted by recency by default.

**26. What's the risk of Hibernate's N+1 query problem here, and where might it show up?**
Fetching a `Resume` and then lazily accessing its `analyses` collection in a loop (e.g., rendering "list resumes with each one's latest score") triggers one query per resume rather than one join query. The dashboard summary/charts endpoints are the most at-risk spot for this and are where a `JOIN FETCH` or a dedicated aggregate query (rather than loading entities and summing in Java) matters most.

## REST API design

**27. Why `/api/resumes/{id}/parse` as a separate endpoint from upload, instead of parsing automatically on upload?**
Keeps upload fast and synchronous-feeling (just store the file, return immediately) while parsing — which does real text-extraction work — is a separate, explicit step the frontend can show progress for. It also lets a resume be re-parsed later without a redundant upload, and keeps the phases of the pipeline (Phase 5 upload, Phase 6 parsing, Phase 7 analysis) independently testable.

**28. Why does `POST /api/analysis/{resumeId}` return 201 rather than 200?**
It creates a new resource — a `ResumeAnalysis` row — rather than just computing and returning a value with no persisted side effect. 201 Created (with the new analysis's ID in the body) reflects that accurately, consistent with how `/api/resumes/upload` and `/api/auth/register` also return 201 for the same reason.

**29. How are ownership checks enforced so User A can't fetch User B's resume by guessing an ID?**
Every resource-scoped service method takes the authenticated `User currentUser` alongside the requested ID and checks the resource's owner matches before returning it — `resumeService.getForUser(id, currentUser)`, not a blind `findById`. A mismatch throws a not-found (not a 403, deliberately — 403 would confirm the resource exists at all, a smaller-scale version of the same enumeration concern as the forgot-password design).

**30. What HTTP status does resume upload return for an oversized or wrong-format file?**
400 Bad Request via a validation exception the global handler maps to the project's standard error shape, with a message identifying whether it was the size limit or the format allow-list (`pdf,docx` only) that failed.

**31. Why version the API implicitly via `/api/...` rather than `/api/v1/...`?**
No strong argument against `/v1` other than it wasn't deemed necessary yet — a single-consumer API (this project's own frontend) with no external API consumers to keep backward-compatible against doesn't have the versioning pressure a public API would. Worth adding if/when the API gets external consumers.

## Frontend (React)

**32. Why Context API for auth state instead of Redux?**
Auth state (current user, tokens) is a small, mostly-read piece of global state without complex derived-state logic or heavy update frequency — exactly what Context API handles well without pulling in Redux's boilerplate (actions, reducers, store setup) for a project this size.

**33. How does the Axios interceptor handle token attachment and expiry?**
A request interceptor reads the stored access token and attaches it as an `Authorization: Bearer` header on every outgoing request; a response interceptor watches for 401s, and on one, calls `/api/auth/refresh` with the stored refresh token and retries the original request once with the new access token — transparent to the rest of the app.

**34. Why Material UI over building components from scratch or Tailwind?**
Speed for a project scoped around backend/AI functionality rather than bespoke visual design — MUI's pre-built, accessible components (forms, tables, dialogs) cover the dashboard/upload/results UI needs without hand-building form validation states, responsive grids, etc. from zero.

**35. How does the drag-and-drop resume upload track progress?**
Axios's `onUploadProgress` callback reports bytes sent versus total during the multipart upload, driving a progress bar component — genuinely useful here since resume files (up to 5MB) and slower connections make a silent multi-second upload feel broken without feedback.

**36. Why protected routes implemented as a wrapper component (`ProtectedRoute`) rather than checking auth in every page?**
Centralizes the "redirect to login if not authenticated" logic in one place instead of repeating an auth check at the top of every dashboard/resume/analysis page — add a new authenticated page by wrapping it in `<ProtectedRoute>`, not by remembering to copy a check.

**37. What's the tradeoff of storing JWTs in memory/localStorage versus an httpOnly cookie?**
localStorage is simpler for a decoupled SPA + API architecture (no cookie/CORS credential complexity) but is readable by any JS running on the page, making it vulnerable if an XSS vulnerability exists elsewhere in the app. An httpOnly cookie is immune to that specific read, at the cost of needing CSRF protection back and more CORS/cookie configuration across two different domains (Vercel + Render). This project trades toward the simpler option; a security-hardened version would reconsider this.

## AI integration (Google Gemini)

**38. How is the Gemini API called, and what's actually sent to it?**
The extracted resume text (and, for job matching, the job description text alongside it) is sent as the prompt in a structured request to `gemini.api.url`; the service is instructed via prompt engineering to return a specific JSON shape (score, strengths, weaknesses, suggestion arrays) which the service then deserializes directly into `ResumeAnalysisResponse`.

**39. What happens if the Gemini API call fails or times out?**
`spring-retry` wraps the call with a configurable retry policy (`gemini.api.max-retries`, `gemini.api.retry-backoff-ms`) for transient failures; if retries are exhausted, the service throws, and the global exception handler returns a 500 with a message distinguishing "AI service unavailable" from a generic server error, rather than a raw stack trace.

**40. Why prompt engineering to force JSON output rather than parsing free-form text?**
Free-form natural-language output would require fragile regex/NLP parsing on the backend to extract a score and separate suggestion categories — asking the model to return structured JSON directly (with a schema described in the prompt) makes the response deserialize straight into the DTO, with far fewer edge cases to handle.

**41. What's a risk of trusting the AI's ATS score directly as a stored value?**
LLM outputs aren't perfectly deterministic or bounds-guaranteed — the service should (and does) validate the returned score is actually an integer 0–100 before persisting it, rather than trusting the model's output shape unconditionally, since a malformed or out-of-range response would otherwise corrupt downstream aggregates (the dashboard's average score, for instance).

**42. Where does the Gemini API key live, and how is it kept out of the frontend?**
Only in the backend's environment variables (`GEMINI_API_KEY`, injected via Render in production, `.env` locally) — the frontend never sees it. All Gemini calls are proxied through the backend, which is the only reason a key that powerful is safe to use at all in a browser-facing application.

## Docker & DevOps

**43. Why a multi-stage Dockerfile for the backend?**
Stage one (`maven:3.9-eclipse-temurin-21`) has the full JDK and Maven needed to build the jar; stage two (`eclipse-temurin:21-jre-jammy`) only needs a JRE to run it. Discarding the build tools from the final image keeps it meaningfully smaller and reduces the attack surface of what ships to production.

**44. Why does the backend container run as a non-root user?**
Standard container hardening — if the JVM process were ever compromised, running as an unprivileged `spring` user limits what an attacker could do inside the container versus running as root, at effectively zero cost to set up.

**45. How does the frontend container serve a client-side-routed React app correctly?**
Nginx's `try_files $uri $uri/ /index.html` falls back to `index.html` for any path that doesn't match a real file on disk — necessary because a direct request to, say, `/analysis/7` has no matching file; React Router needs to load the app shell and handle that route client-side instead of Nginx returning its own 404.

**46. Why is `VITE_API_BASE_URL` a Docker build arg instead of a runtime environment variable?**
Vite bakes `import.meta.env.VITE_*` values into the static JS bundle at build time — there's no server-side process reading env vars at runtime the way the Spring Boot backend does with `DB_URL`. Changing it requires rebuilding the image, which is exactly what passing it as a `docker build --build-arg` (or Vercel's build-time env var) does correctly and a runtime `docker run -e` would not.

## Testing

**47. What's the difference between the unit tests and integration tests in this project, and how does CI distinguish them?**
Unit tests (Surefire, run via `mvn test`) mock dependencies (Mockito) and test one class in isolation — a service's business logic without a real database. Integration tests (Failsafe, `**/*IntegrationTest.java`, run via `mvn verify`) spin up a real MySQL instance via Testcontainers and exercise the actual repository/controller layer end-to-end. Separating them lets CI/local dev run the fast unit suite constantly and the slower integration suite less frequently if needed.

**48. Why Testcontainers over an in-memory database like H2 for integration tests?**
H2 doesn't perfectly replicate MySQL's SQL dialect, constraint behavior, or JSON column handling — subtle bugs can pass against H2 and fail against real MySQL in production. Testcontainers spins up an actual MySQL Docker container for the test run, so integration tests validate against the same database engine production actually uses.

## Deployment (Phase 19) & system design

**49. Walk through what happens end-to-end when this app is deployed and a user hits the login page.**
Vercel serves the pre-built static React bundle from its CDN. The browser loads it, and on a login submit, Axios calls the Render-hosted API's public URL directly (baked into the bundle via `VITE_API_BASE_URL` at build time). Render's Spring Boot container — woken from sleep if it had been idle — validates credentials against Railway's MySQL over a JDBC connection using the `DB_URL` env var, returns a signed JWT, and CORS (`ALLOWED_ORIGINS` on Render matching the Vercel domain) is what actually allows the browser to accept that cross-origin response at all.

**50. Why three separate hosting providers instead of one platform for everything?**
Each was picked for what it's specifically good at rather than optimizing for having a single dashboard: Vercel for zero-config static/Vite hosting with CDN and preview deploys per PR; Render for straightforward Docker-based web services without needing a full cloud account (VPC, IAM, etc.); Railway because Render's managed database offering is Postgres-only and this project's schema is MySQL. The cost is more moving pieces to wire together (CORS, env vars, JDBC URLs across three dashboards); the benefit is each layer runs on infrastructure actually suited to it. `DEPLOYMENT.md` documents the reasoning and the alternative (all on AWS, same Dockerfile, RDS instead of Railway) for anyone who'd rather consolidate.
