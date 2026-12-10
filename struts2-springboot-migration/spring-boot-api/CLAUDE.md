# CLAUDE.md — spring-boot-api

Guidance for work in this module. The repo-level `CLAUDE.md` (migration goal, golden rules, schema rules) also applies. Module conventions are in `.claude/rules/backend.md`.

## What this is

Spring Boot REST API that replaces the Struts 2 app (`struts2-app/`, read-only). It serves the React UI in `ui-app/` on `http://localhost:5173`.

Current state: **skeleton only.** There are no entities, repositories, or controllers yet. Feature work is one feature per task, after the plan is approved (see `docs/api-contract/manager.yaml` for the first feature contract, F1/F2).

## Stack

- Java 21, Spring Boot 4.2.0 (Maven parent), Spring Web MVC, Spring Data JPA, Bean Validation, Actuator
- springdoc-openapi 3.2.1 (matches Boot 4) for Swagger UI and `/v3/api-docs`
- MySQL driver `mysql-connector-j` (runtime scope)
- No Spring Security yet. Auth is deferred; the API is open for now.

## Commands

Run from this directory:

- Build and test: `./mvnw verify` (on Windows Git Bash, `sh ./mvnw verify` if the wrapper is not executable)
- Run locally (default profile `local`, needs MySQL on `localhost:3306`): `./mvnw spring-boot:run`
- Run the packaged jar: `./mvnw -DskipTests package`, then `java -jar target/api-0.0.1-SNAPSHOT.jar`

## Profiles and configuration

All settings are in `src/main/resources/application.yml`, one shared section plus one section per profile.

| Profile | Database | Secrets | Swagger UI / API docs | Health details |
|---|---|---|---|---|
| `local` (default) | `jdbc:mysql://localhost:3306/employee_management`, user `root`, password `${DB_PASSWORD:root}` | `DB_PASSWORD` optional | on / on | shown |
| `dev` | `${SPRING_DATASOURCE_URL}` | `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `APP_CORS_ALLOWED_ORIGINS` required | on / on | hidden |
| `prod` | `${SPRING_DATASOURCE_URL}` | same as dev | off / off | hidden |

Rules that apply in every profile:
- `spring.jpa.hibernate.ddl-auto: validate`. The app never changes the schema. The schema is owned by the existing database (see the root `CLAUDE.md` §5).
- `spring.jpa.open-in-view: false`.
- Actuator exposes only `health` and `info`.
- CORS: `app.cors.allowed-origins`, default `http://localhost:5173`. Credentials are not allowed.

Endpoints:
- Health: `http://localhost:8080/actuator/health`
- Swagger UI (local, dev): `http://localhost:8080/swagger-ui/index.html`

## Known limitations

- **Missing env vars in dev/prod are not reported clearly.** An unset `SPRING_DATASOURCE_URL` fails with `'url' must start with "jdbc"`. An unset `SPRING_DATASOURCE_USERNAME` or `SPRING_DATASOURCE_PASSWORD` is sent literally to MySQL, which then fails with "Access denied". The app still does not start in either case, but the message does not name the missing variable. A startup check is an open decision.
- **CORS is not checked live yet.** There are no application endpoints to call. `CorsConfigTest` covers `/ping` in a test context. Actuator endpoints do not use the MVC CORS mapping.
- **Error bodies:** `GlobalExceptionHandler` returns `{ "message": "..." }` for every error, using the `Error` schema in `docs/api-contract/manager.yaml`. Keep that shape for new endpoints.

## Things to know

- Package root is `employee.api`. Shared code: `config/` (CORS), `exception/` (error model and handler). Feature code will go in its own sub-package, not in these.
- The database is MySQL 8, `utf8mb4`, existing schema. Do not add a migration tool or generate DDL.
- Tests do not need a database. Keep it that way for the skeleton; database tests need an approved decision (H2 in test scope or a running MySQL).
- This module has no Spring Security dependency. Adding one is a separate, approved task.
