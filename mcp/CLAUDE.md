# CLAUDE.md

Guidance for Claude Code in the `mcp/` folder. This folder holds the
`javadevmate-mcp` API work.

## Project: classicmodels REST API, one table at a time

Build a REST API for every table in the MySQL `classicmodels` database. Each
table is a separate unit of work, done in dependency order. The user starts
each one with `/next-table`.

- **Database:** MySQL 8.0 on `localhost:3306`, schema `classicmodels`. 8 tables,
  no views, routines, or triggers. Table and column names are camelCase and
  must match exactly.
- **Stack (same as `struts2-springboot-migration/spring-boot-api`):** Java 21,
  Spring Boot 4.2.0, Spring Web MVC, Spring Data JPA, Bean Validation,
  Actuator, springdoc-openapi, `mysql-connector-j`. Jakarta namespace only.
- **Interface:** REST over HTTP, JSON. Full CRUD per table: list, get by key,
  create, update, delete. The MCP project is not part of it.

## Decisions (agreed defaults, change only if the user says so)

- **Location:** `mcp/javadevmate-mcp/`, artifact `javadevmate-mcp`,
  base package `com.javadevmate.mcp` (see `javadevmate-mcp/CLAUDE.md` for the full tree).
- **Layout:** package by layer under the base package: `controller/`,
  `service/`, `repository/`, `entity/`, `dto/`, and `common/` for shared code.
  Each table has one class per layer, named after the table
  (`entity/Office`, `controller/OfficeController`, ...).
- **Relations:** foreign keys are plain fields in entities. No `@ManyToOne`.
- **Paging:** `pageNo` default 1, `rowCount` default 10, max 20.
- **JSON names:** same camelCase as the columns.
- **`productlines.image` (MEDIUMBLOB):** excluded from the API.
- **`orders.status`:** validated against the six values in the data.
- **Deletes:** exposed for every table; 409 when a foreign key blocks it.
- **URLs:** `/api/<table>` and `/api/<table>/{key}`; composite keys use
  `/api/<table>/{part1}/{part2}`.

## Build order and progress

Build parents before children. Tick a box only after `./mvnw verify` passes.

- [x] 0. scaffold (project, pom, application.yml, GlobalExceptionHandler,
      paging helper, `classicmodels_test` test config; no table code)
- [x] 1. `offices` (7 rows) — PK `officeCode`
- [ ] 2. `productlines` (7 rows) — PK `productLine`
- [ ] 3. `employees` (23 rows) — PK `employeeNumber`; FK `officeCode`, self-FK `reportsTo`
- [ ] 4. `customers` (122 rows) — PK `customerNumber`; FK `salesRepEmployeeNumber`
- [ ] 5. `products` (110 rows) — PK `productCode`; FK `productLine`
- [ ] 6. `orders` (326 rows) — PK `orderNumber`; FK `customerNumber`
- [ ] 7. `orderdetails` (2996 rows) — composite PK (`orderNumber`, `productCode`); FKs to `orders`, `products`
- [ ] 8. `payments` (273 rows) — composite PK (`customerNumber`, `checkNumber`); FK `customerNumber`

Full column definitions, nullability, and Java types are in
`.claude/skills/classicmodels-table-api/reference/tables.md`.

## Workflow for each table (`/next-table`)

Contract first, as in `spring-boot-api`:

1. Read the live column definitions. Compare with `tables.md`; stop if they differ.
2. Write the contract `<table>.yaml` (OpenAPI 3) and show it to the user.
3. Wait for approval. Do not write the controller before it is approved.
4. Generate entity, repository, DTOs, service, controller, and tests for that table only.
5. Run `./mvnw verify`, report the result, and tick the Progress box.

## Rules

- **No file deletion.** Existing files are read-only unless the user asks for a
  change. Exception: shared files (`pom.xml`, `common/`) may be extended when
  the current table needs it; say what you changed.
- **Do not touch `javadevmate-mcp/`** or any other MCP work.
- **Do not change the schema.** Use `ddl-auto: validate`. No Flyway, Liquibase,
  or DDL in code.
- **Secrets:** never write the database password into a file, command line, or
  log. Read it from `DB_MSSQL_PWD` for inspection and `SPRING_DATASOURCE_PASSWORD`
  in the app. `root` is the agreed local-only value.
- **Do not invent business rules.** Validate only what the schema enforces
  (NOT NULL, lengths, keys, foreign keys) plus the reference values in
  `tables.md`. Anything else is a question for the user.
- **Errors:** one `GlobalExceptionHandler` returns `{ "message": string }`.
  404 missing record, 400 invalid input, 409 delete blocked by a foreign key.
- **Responses are DTO records.** Never return JPA entities.
- **No Spring Security, no auth checks** yet (no 401 or 403).
- **Tests:** database tests run only against `classicmodels_test`. Each test
  writes its own rows and rolls back. Never point tests at `classicmodels`.