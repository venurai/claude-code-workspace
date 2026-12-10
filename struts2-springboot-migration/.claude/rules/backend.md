---
paths:
  - "backend-api/**"
---

# Backend rules – `backend-api/` (Spring Boot 3.x, Java 21)

These rules add to `CLAUDE.md`. If they conflict with the legacy behavior, legacy behavior wins
for **business rules** and this file wins for **code structure**.

## 1. Package structure (by feature, not by layer)
```
<base.package>
├── common/        # base entities, exception handling, config, shared utils
├── employee/      # controller, service, repository, entity, dto, mapper
├── address/
├── certificate/
├── manager/
└── report/        # read-only queries, no entities of its own
```
- Inside a feature: `XController` → `XService` → `XRepository`. Controllers never touch repositories.
- A feature may call another feature's **service**, never its repository.
- No circular dependencies between feature packages. If two features need each other, extract to `common/`.

## 2. API contract first
- The contract lives in `docs/api-contract/` (OpenAPI). Update it **before** writing the controller, and keep it in sync after.
- Base path `/api/v1`. Plural nouns: `/employees`, `/addresses`, `/employees/{id}/certificates`, `/managers`, `/reports/...`.
- Use HTTP verbs normally: `GET` read, `POST` create, `PUT` update, `DELETE` = deactivate (soft delete) unless legacy does a real delete.
- Lists are paged: `page`, `size`, `sort` params; response is `{ content, page, size, totalElements, totalPages }`.
- Search/filter criteria must match the legacy search screen exactly (same fields, same matching: exact vs `LIKE`, case sensitivity, default sort).
- Do not add endpoints the legacy app has no feature for.

## 3. DTOs and mapping
- Never expose entities from controllers. Use **Java records** for request/response DTOs.
- Separate request and response DTOs (`EmployeeCreateRequest`, `EmployeeUpdateRequest`, `EmployeeResponse`).
- Audit columns are read-only in responses; clients never send them.
- Map with plain mapper classes or MapStruct (pick one, record it in `docs/decisions.md`, stay consistent). No mapping logic in controllers.

## 4. JPA / persistence
- `spring.jpa.hibernate.ddl-auto: validate`. **Never** use `update`/`create`, never add Flyway/Liquibase migrations that alter the schema.
- Mapping rules from `CLAUDE.md` §5 are mandatory:
  - `Manager` → `@OneToOne` + `@MapsId` to `Employee`.
  - `Employee` → `@ManyToOne(fetch = LAZY)` to `Address` (shared by several employees).
  - `Certificate` → `@ManyToOne(fetch = LAZY)` to `Employee`.
  - `emp_salary`, `mngr_allowance` → `Double`. Do **not** change to `BigDecimal`.
  - `*_active` → `Boolean`. `manager` has no active flag.
  - `*_creation_date`, `*_update_date` → `insertable = false, updatable = false` (MySQL sets them).
- Put the four audit columns in a `@MappedSuperclass` per table prefix only if the column names are identical; otherwise map them per entity. Column names must match the DB exactly (`@Column(name = "...")`), no naming-strategy guesses.
- Entities: no `@Data`, no Lombok `@EqualsAndHashCode` on associations. Implement `equals`/`hashCode` on the id only (null-safe) or not at all. Keep `toString` free of lazy associations.
- All associations `LAZY`. Avoid N+1: use `@EntityGraph` or fetch-join queries for list screens.
- Derived queries for simple cases, `@Query` (JPQL) for the rest. Native SQL only when legacy used SQL that JPQL cannot express; add a comment pointing to the legacy file.
- **Soft delete**: "delete" sets `*_active = false`. List/search queries filter on active **exactly as the legacy does** (check each screen; some may show inactive rows).
- Audit users: `*_creation_user` and `*_update_user` are set in the service layer from the current user, replicating how the legacy app obtains and stores it. If unclear, ask.
- FKs are `RESTRICT`. Deactivating is fine; a real delete of a referenced row must fail cleanly (see §6).

## 5. Validation and business rules
- Port every rule from the legacy validation XML and Action classes. Same rule, same message text, same order of checks.
- Simple field rules (required, length, range, regex) → Bean Validation annotations on request records. Message text goes in `messages.properties`, copied verbatim from legacy.
- Cross-field and DB-dependent rules (e.g. "employee must exist", "already a manager", degree → allowance) → in the **service**, not in the controller or entity.
- Calculations (total pay = salary + allowance, age, report aggregates) must produce the same numbers as legacy, including rounding and null handling. Write a test with legacy-derived expected values.
- Known schema issues (CPR not unique, stored age, nullable required fields): replicate the legacy behavior, log in `docs/decisions.md`, do not fix.

## 6. Error handling
- One `@RestControllerAdvice` in `common/` returning RFC 7807 `ProblemDetail`.
- Mapping:
  - Bean Validation / `MethodArgumentNotValidException` → `400` with a `errors` map `{ field: message }`.
  - Business rule violation → `400` or `409` (pick per rule, document in the contract).
  - Not found → `404`.
  - `DataIntegrityViolationException` from an FK `RESTRICT` → `409` with the legacy user-facing message.
- Never leak stack traces, SQL or entity names to the client. Log the details server-side.
- Use small custom exceptions (`NotFoundException`, `BusinessRuleException`); do not throw `RuntimeException` directly.

## 7. Transactions
- `@Transactional` on service methods only. Use `readOnly = true` for queries.
- One use case = one transaction. No transactions in controllers or repositories.
- Do not rely on open-session-in-view: set `spring.jpa.open-in-view: false` and return DTOs built inside the transaction.

<!-- ## 8. Security and logging
- Replicate the legacy authentication/authorization model (internal network, logged-in user). Do not invent roles or new auth schemes; if the legacy behavior is unclear, ask.
- CORS: allow only the UI origin per profile (config, not code).
- No secrets in the repo. DB URL/user/password come from environment variables; `application-local.yml` is git-ignored.
- SLF4J only (`@Slf4j` or a `Logger`), no `System.out`. **Never log CPR numbers, salaries or full addresses.** Log ids instead. -->

## 9. Code style
- Constructor injection only (no `@Autowired` on fields). Make dependencies `final`.
- Java 21 is fine: records, `switch` expressions, pattern matching, `Optional` return types from finders. No preview features.
- Methods small and named after the business action (`promoteToManager`, `deactivateCertificate`).
- No magic numbers or strings for degrees, status flags, etc. Use constants/enums that map to the legacy values.
- Keep public API of each feature small; helpers are package-private.

## 10. Testing
- JUnit 5 + AssertJ + Mockito.
- **Service tests**: unit tests with mocked repositories; one test per business rule and per validation message.
- **Repository tests**: `@DataJpaTest` against **Testcontainers MySQL 8.0** loaded with the existing DDL. Do **not** use H2: `validate`, `TINYINT(1)`, `DOUBLE` and MySQL default timestamps behave differently.
- **Controller tests**: `@WebMvcTest` for status codes, validation errors and JSON shape against the contract.
- **Characterization tests**: for non-trivial legacy logic (calculations, reports, search), derive expected values from the legacy code or data and assert the new code returns the same.
- A feature is not done until `cd backend-api && ./mvnw verify` passes.

## 11. Don'ts
- Don't change the DB schema or add columns "for convenience".
- Don't change `Double` to `BigDecimal`, or "fix" known schema issues.
- Don't add features, endpoints or fields the legacy app doesn't have.
- Don't edit anything in `struts2-app/`.
- Don't swallow exceptions or return `null` for "not found".