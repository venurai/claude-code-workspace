# Progress

## Manager API (docs/api-contract/manager.yaml)

- F1 manager search: contract drafted.
- F2 manager activate/deactivate: contract drafted.
- Auth deferred, API open for now.
- Out of scope: add/edit/save (blocked by `saveManager` `5/0`, inventory §6.1).

## Spring Boot skeleton (spring-boot-api/)

- Done: Boot 4.2.0 (Java 21), springdoc 3.2.1, profiles local/dev/prod, CORS for http://localhost:5173, GlobalExceptionHandler (`{ message }`), Swagger UI, Actuator health. No entities, repositories or controllers.
- `./mvnw verify`: 8 tests passing.
- Open: dev/prod missing env vars are not named in the error (see spring-boot-api/CLAUDE.md, Known limitations).
- Open: CORS not checked live until an application endpoint exists.
