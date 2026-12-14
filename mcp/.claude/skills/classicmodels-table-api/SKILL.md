---
name: classicmodels-table-api
description: Build the REST API (contract, entity, repository, DTOs, service, controller, DB tests) for ONE classicmodels table at a time, contract first. Use when the user names a table to generate, or asks for the next classicmodels table in the build order. Do not use for other databases or for the MCP project.
---

# classicmodels-table-api

Generates the full CRUD API for one table of the MySQL `classicmodels` database. It does one table per run. The workflow is contract first, the same as `struts2-springboot-migration/.claude/skills/spring-rest-endpoint`.

Reference for the stack and conventions: `mcp/CLAUDE.md`. Column definitions: `reference/tables.md` in this skill folder.

## Inputs (ask if missing)

1. **Table name.** One of: `offices`, `productlines`, `employees`, `customers`, `products`, `orders`, `orderdetails`, `payments`. Refuse a second table in the same run.
2. **Target project folder.** Where the generated code goes. It is still undecided, so ask the user. Do not create it without approval.
3. **Paging.** Default `pageNo` 1, `rowCount` 10, maximum 20. Change only if the user says so.

## Steps

### 1. Check the live schema

Run the read-only queries in `classicmodels-schema-inspect`. Compare the columns, types, nullability, keys, and foreign keys of the table with `reference/tables.md`.

- If they match, continue.
- If they differ, stop and report the difference. Do not guess.

### 2. Write the contract (no code yet)

Write `<table>.yaml` (OpenAPI 3) in the target project's `docs/api-contract/` folder. Show it to the user and wait for approval.

Each table gets these operations, under the base path in the table below:

| Operation | Method and path | Success | Errors |
|---|---|---|---|
| List (paged) | `GET {base}` with `pageNo`, `rowCount` | 200 | 400 |
| Get one | `GET {base}/{key}` | 200 | 404 |
| Create | `POST {base}` | 201 | 400, 409 if key exists |
| Update | `PUT {base}/{key}` | 200 | 400, 404 |
| Delete | `DELETE {base}/{key}` | 204 | 404, 409 if a foreign key blocks it |

Base paths use kebab-case plural nouns: `/offices`, `/product-lines`, `/employees`, `/customers`, `/products`, `/orders`, `/order-details`, `/payments`.

Composite keys go in the path: `/orders/{orderNumber}/details/{productCode}` and `/customers/{customerNumber}/payments/{checkNumber}`.

Each operation carries an `x-source-action` field. Write `none (new API, no legacy action)` for classicmodels.

### 3. Generate after approval only

Create these in the target project under base package `com.javadevmate.mcp`, one class per layer per table, in the packages `entity`, `repository`, `dto`, `service`, `controller` (for `offices`: `entity/Office`, `repository/OfficeRepository`, `dto/OfficeRequest` and `dto/OfficeResponse`, `service/OfficeService`, `controller/OfficeController`). Shared code goes in `common/`. See `javadevmate-mcp/CLAUDE.md`, "Package structure":

- **Entity:** maps the table exactly. Column names as in the database. `@Id` or `@EmbeddedId` as the key requires. `ddl-auto: validate` must pass.
- **Repository:** Spring Data `JpaRepository`.
- **DTOs:** Java records for request and response. Bean Validation on requests for NOT NULL and length limits only. Do not invent rules.
- **Service:** `@Transactional`, read-only for queries. Throws `ResourceNotFoundException` (404) or `InvalidRequestException` (400). Maps a foreign-key violation on delete to 409 (`ConflictException`).
- **Controller:** maps HTTP to the service only. No error bodies in the controller.
- **Errors:** `GlobalExceptionHandler` returns `{ "message": string }`. Create it once, in the first table's run, and reuse it.

Rules:
- No JPA entities in responses.
- No changes to the schema, and no DDL.
- No endpoints beyond the approved contract.
- No Spring Security.

### 4. Tests

- One DB test class per table, against `classicmodels_test` only. Refuse to run if the schema name does not end with `_test`.
- Each test writes its own rows and rolls back.
- Cover: list paging and limits, get found and not found, create success and duplicate key, update not found, delete success, delete blocked by a foreign key (409), and any reference value rules.

### 5. Verify

- Run `./mvnw verify` in the target project with `TEST_DB_USERNAME` and `TEST_DB_PASSWORD` taken from the environment. Never write these values into a file.
- Report the result. If anything fails, show the output and do not mark the table done.

## Done when

- The contract was approved by the user.
- `./mvnw verify` passes.
- The table's row in the build order in `mcp/CLAUDE.md` is noted as done in the target project's README or docs. Do not edit `mcp/CLAUDE.md` for this.
