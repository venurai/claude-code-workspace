---
name: spring-rest-endpoint
description: Build a Spring Boot REST endpoint for one approved feature (controller, service, DTOs, repository, DB tests) in spring-boot-api, following the approved manager code. Use only after the feature's contract in docs/api-contract/ is approved and the legacy behavior is confirmed.
---

# spring-rest-endpoint

Builds the backend part of one feature. The approved manager code is the reference:
- `spring-boot-api/src/main/java/employee/api/manager/` (search, activation)
- `spring-boot-api/src/test/java/employee/api/manager/` (DB test base and tests)

The templates in `templates/` are generic copies of that code with placeholders.

## Inputs (all required)
- The approved contract: `docs/api-contract/<feature>.yaml`. Every operation has `x-source-action`.
- Legacy SQL and messages, as shown and approved in the plan.
- The feature name, for example `manager`.

## Placeholders
| Placeholder | Example | Meaning |
|---|---|---|
| `{{feature}}` | `manager` | Package and file name stem |
| `{{Feature}}` | `Manager` | Class name stem |
| `{{route}}` | `/managers` | Base path from the contract |
| `{{Entity}}` | `Manager` | JPA entity class |
| `{{entityId}}` | `Integer` | Primary key type |
| `{{behavior}}` | `activation` | Test package named after the behavior group |
| `{{Behavior}}` | `Activation` | Test class stem for that group |

## Steps
1. Read the contract and the legacy action for each operation.
2. Create `employee.api.{{feature}}.{entity,repository,dto,service,web}` classes from the templates.
3. Services are `@Transactional` (read-only for queries). Controllers only map HTTP to the service.
4. Errors: throw `ResourceNotFoundException` (404) or `InvalidRequestException` (400). Do not build error bodies in controllers. `GlobalExceptionHandler` returns `{ "message": ... }`.
5. Responses are DTO records. Never return JPA entities.
6. Write a DB test base (`ManagerDbTestSupport` pattern) and one test class per rule. Each test writes its own rows and rolls back. The test schema must be `*_test`.
7. Run `./mvnw verify` in `spring-boot-api/` with `TEST_DB_USERNAME` and `TEST_DB_PASSWORD` set from the environment. Never write the values into a file.

## Rules that always apply
- Do not change the schema. Entities map existing columns. `ddl-auto: validate` must pass.
- Do not invent rules. Keep legacy messages verbatim, including typos.
- Do not add endpoints that are not in an approved contract.
- No Spring Security, no auth checks, no 401 or 403 responses (auth is deferred).
