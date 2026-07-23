# CareerPulse AI — Backend (Phase 3 skeleton)

This is the Phase 3 project skeleton: build configuration, dependency wiring,
and the Spring Boot bootstrap class only. **No business logic yet** — the
package folders below are empty on purpose and will be filled in over the
next phases:

| Package | Filled in |
|---|---|
| `security/`, `config/` (security parts) | Phase 4 — Authentication |
| `entity/`, `repository/`, `dto/`, `controller/` (resume upload) | Phase 5 |
| `service/` (parsing) | Phase 6 |
| `service/` (Gemini integration) | Phase 7 |
| `service/`, `controller/` (job match) | Phase 8 |
| `repository/`, `service/`, `controller/` (history) | Phase 9 |
| `controller/` (dashboard) | Phase 10 |

## Requirements
- Java 21
- Maven 3.9+
- MySQL 8.x (run the Phase 2 `careerpulse_schema.sql` first)

## Running locally
```bash
export DB_USERNAME=root
export DB_PASSWORD=your_password
export JWT_SECRET=some-long-random-string
export GEMINI_API_KEY=your_gemini_key   # not used until Phase 7

mvn spring-boot:run
```

The app starts on `http://localhost:8080`. Swagger UI will be available at
`/swagger-ui.html` once controllers exist (Phase 4+).

## Configuration
- `src/main/resources/application.properties` — local/dev defaults, values
  overridable via environment variables.
- `src/main/resources/application-prod.properties` — production profile,
  everything sourced from environment variables (activate with
  `SPRING_PROFILES_ACTIVE=prod`).
