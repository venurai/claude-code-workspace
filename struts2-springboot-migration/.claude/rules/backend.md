---
paths:
  - "spring-boot-api/**"
---

# Backend rules – `spring-boot-api/` (Spring Boot 4.2 + Java 21)

These rules add to `CLAUDE.md` (repo root) and `spring-boot-api/CLAUDE.md`. The goal is **same functionality, same rules, same validations** as the Struts 2 app (`struts2-app/`, read-only).

## 1. Stack
- Java 21, Spring Boot 4.2.0. Jakarta namespace (`jakarta.persistence`, `jakarta.validation`). Do not use `javax.*`.
- Spring Web MVC, Spring Data JPA, Bean Validation, Actuator, springdoc-openapi 3.2.1, `mysql-connector-j`.
- Anything beyond this (new starter, library, Spring Security) must be recorded in `docs/decisions.md` first and approved.

## 2. Packages
- `employee.api` – application class only.
- `employee.api.config` – cross-cutting configuration (CORS, OpenAPI). Not feature code.
- `employee.api.exception` – shared error model (`ErrorResponse`), `ResourceNotFoundException`, `GlobalExceptionHandler`.
- Feature packages (added per approved feature), each with its own `controller`, `service`, `repository`, `entity`, `dto` sub-packages. Example: `employee.api.manager.*`.

## 3. Database and entities (`ddl-auto: validate`)
- The schema exists and is owned by the database. Never change it from code: no `ddl-auto: update/create`, no Flyway/Liquibase migrations, no DDL in code.
- Entities map to existing tables exactly. Names and types must match the real columns, or startup fails under `validate`.
- Primary keys: `emp_id`, `addr_id`, `cert_id` are auto-increment (`GenerationType.IDENTITY`). `mngr_id` is not auto; it equals `emp_id` (`@MapsId` with `@OneToOne`, see root `CLAUDE.md` §5).
- Audit columns: `*_creation_date` and `*_update_date` are set by MySQL defaults → `insertable = false, updatable = false`. `*_creation_user` and `*_update_user` are filled from the logged-in user, as in the legacy app. Until auth exists, they keep the legacy value `"Test"`; this is a decision to record, not a choice to make silently.
- `emp_salary` and `mngr_allowance` are `DOUBLE` → map as `Double`. Do not change to `BigDecimal` (breaks `validate`). The overview recommends `DECIMAL`; log that in `docs/decisions.md`, do not fix it.
- `*_active` is `TINYINT(1)` → `Boolean`. Delete = set active flag to 0, unless legacy does a real delete (check first). `manager` has no active column of its own (the flag is `emp_active`).
- Foreign keys are `RESTRICT`. Deleting a referenced address or employee fails; handle that case as the legacy app does.

## 4. API contract and errors
- Contract first: each feature's endpoints are written to `docs/api-contract/<feature>.yaml` (OpenAPI 3) and approved before the controller is written. Each operation names its legacy Struts action in `x-source-action`.
- Every error response uses the `Error` shape `{ "message": string }`. Errors are produced by `GlobalExceptionHandler`. Controllers do not build error bodies themselves.
- Use `ResourceNotFoundException` for missing records (404). Use Bean Validation annotations on request DTOs for input rules that exist in legacy; do not invent new rules.
- Keep legacy messages verbatim, including typos (for example "Manger" in the manager activation message), until the user decides otherwise.
- Paging: `pageNo` default 1, `rowCount` default 10, both minimum 1 and `rowCount` maximum 20 (see `manager.yaml`).
- Requests and responses use DTOs. Never return JPA entities from controllers (lazy loading and cycles).
- Do not add endpoints that have no legacy action and no approved contract. Employee endpoints are not approved yet.

## 5. Configuration and secrets
- Profiles: `local` (default), `dev`, `prod`. Settings in `application.yml` only (no `.properties` files).
- Secrets come from environment variables. Never commit a real password. The `local` default `root` / `${DB_PASSWORD:root}` is the agreed local-only value.
- `dev` and `prod` read `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `APP_CORS_ALLOWED_ORIGINS` with no defaults.
- Swagger UI and `/v3/api-docs` are off in `prod`. Health shows details only in `local`.
- Actuator exposes `health` and `info` only.

## 6. Security
- No Spring Security yet. Auth is deferred, so endpoints are open. Do not add a partial auth filter or per-endpoint checks.
- When auth is added, it is a separate approved task. Do not add 401/403 responses to contracts before that.

## 7. Tests
- `./mvnw verify` must pass before a task is done.
- Skeleton tests need no database: MockMvc standalone for error handling, a small MVC context for CORS.
- Database tests run only against the separate `employee_management_test` schema (decision D-006). They need `TEST_DB_USERNAME` and `TEST_DB_PASSWORD` in the environment. Never commit those values, and never point `TEST_DB_URL` at the dev schema.
- Each database test writes only its own rows and rolls back. A guard fails the suite if the schema name does not end with `_test`.
- Keep the collation test (`ManagerSearchCollationTest`). It pins the case and accent behavior of equality search (D-008). Do not add H2 silently.
- Test names describe behavior (`resourceNotFoundReturns404WithErrorShape`). Keep tests on the public behavior, not on private helpers.

## 8. Out of scope until approved
- Entities, repositories, and controllers for features that are not approved. F1 (manager search) is approved and built; F2 (activate/deactivate) is not.
- Employee endpoints (no legacy Struts action exists for them; see `docs/inventory.md` §7).
- Add, edit, and save manager endpoints. Blocked by the `5/0` in legacy `saveManager` (`docs/inventory.md` §6.1).
- Reports, login, and roles.
