# Decisions

Log of decisions and deferred ideas for the migration. Newest entries are added at the end.

## D-001 Money columns: keep DOUBLE in the existing schema, target DECIMAL

**Date:** 2026-12-10
**Status:** Decided. Target is DECIMAL. No schema change in this migration.

**Context**
- `employee.emp_salary` and `manager.mngr_allowance` are `DOUBLE`. `DOUBLE` has binary rounding errors, which is a problem for money.
- The project overview (`docs/EmployeeManagementSystem.md` §4) recommends `DECIMAL`.
- The schema must not change during the migration (root `CLAUDE.md` §2 and §5). Entities must map to existing columns under `ddl-auto: validate`.

**Decision**
- Entities keep these fields as `Double`, to match the `DOUBLE` columns. Mapping them as `BigDecimal` against `DOUBLE` columns breaks `validate`.
- The target type is `DECIMAL`. Scale is not yet decided. The overview suggests `DECIMAL(10,2)` or `DECIMAL(10,3)` depending on the currency.
- Changing the column type is a schema change. It is logged here and is not done during the migration. It needs a separate, approved change.

**Revisit when**
- A schema change is approved. Then the column type and the Java mapping (`BigDecimal`) change together, in one task.
- The currency and scale are confirmed.

**Related:** `spring-boot-api/CLAUDE.md`, `.claude/rules/backend.md` §3; `docs/inventory.md` §6.11 (salary cannot be typed with decimals in the legacy UI).

## D-002 UI kit: MUI

**Date:** 2026-12-10
**Status:** Decided.

**Decision:** `ui-app/` uses MUI (`@mui/material` 9, with `@emotion/react` and `@emotion/styled`) for the shared components and theme.

**Why:** MUI covers the shared components directly (table, dialog, snackbar-based toast, text field), so less custom code is needed.

**Alternatives considered:** Ant Design (its visual style differs most from the legacy Bootstrap look of the JSPs); shadcn/ui (needs Tailwind setup, and the table and toast would be built from primitives).

## D-003 React 19 instead of React 18

**Date:** 2026-12-10
**Status:** Decided.

**Decision:** React 19 (`react`, `react-dom` 19.x, with `@types/react` 19.x). This replaces the React 18 stated in the earlier `frontend.md`.

**Why:** The Vite scaffold and npm's current release are React 19. Nothing in this project needs React 18.

## D-004 API base URL has no `/api` prefix

**Date:** 2026-12-10
**Status:** Decided.

**Decision:** The UI calls the API at `VITE_API_BASE_URL=http://localhost:8080`. The `servers: /api` block was removed from `docs/api-contract/manager.yaml`. Spring Boot serves at the root, so Actuator and Swagger stay at `/actuator` and `/swagger-ui`.

**Why:** Adding `server.servlet.context-path=/api` would also move Actuator and Swagger, and the contract never had a working `/api` in the backend.

## D-005 TypeScript 5.9 instead of the scaffold's 6.0

**Date:** 2026-12-10
**Status:** Decided. Revisit when openapi-typescript supports TypeScript 6.

**Decision:** `typescript` is `~5.9.3`. The scaffold had `~6.0.3`.

**Why:** `openapi-typescript` 7.13 (the latest version) declares a peer dependency of `typescript ^5.x`, so npm refuses to install both with TypeScript 6. TypeScript 5.9 is the newest 5.x release.

## D-006 Database tests use a separate `employee_management_test` schema

**Date:** 2026-12-10
**Status:** Decided. The schema name is a deviation from the wording of the brief; confirm it.

**Context**
- The brief said to use a local MySQL schema "employee_management, separate from dev data". The same name would mean the tests write to the dev database.

**Decision**
- Tests use `employee_management_test` on the local MySQL server. It is created on first run and gets the same tables and collation as the live schema (`src/test/resources/db/test-schema.sql`).
- Credentials come only from `TEST_DB_USERNAME` and `TEST_DB_PASSWORD`, with no defaults. They are never committed.
- Each test writes its own rows and rolls back. A guard fails the suite if the schema name does not end with `_test`.
- Testcontainers was not used: the Docker Desktop engine is not running. H2 was not added.

**Revisit when:** the team wants tests that run without a local MySQL server.

## D-007 Zero (`0`) rules are per field

**Date:** 2026-12-10
**Status:** Decided for text, integer and decimal fields. The boolean row is **pending legacy verification** (requests V-02, V-05 in `docs/legacy-verification.md`). Matches the legacy `ManagerDao.isNotEmpty` behavior (inventory §4.2, §6.10).

| Field type | Blank | `0` | Other |
|---|---|---|---|
| Text (name, email, gender, addressCity) | no filter | no filter (string `"0"`) | equality |
| Integer (id, cpr, age, mobile, degree, addressId, addressBuilding, addressRoad, addressBlock) | no filter | no filter (`"0"`, and `"00"` since it parses to 0) | equality |
| Decimal (salary, allowance) | no filter | **filter** on `0` | equality |
| Boolean (active, addressActive) | no filter | no filter (`"0"`), **pending V-02/V-05**. Legacy may instead convert `"0"` to `false` (filter) or fail with an error. The contract and code follow the legacy result once known. | `true`/`false` (case-insensitive); anything else is 400 |

**Why:** Legacy ignores an `Integer` 0 but filters on a `Double` 0.0. The contract and the code follow that exactly.

**Known legacy quirk:** `"00"` on an integer field is no filter, because it parses to 0.

## D-008 Equality is under the column collation

**Date:** 2026-12-10
**Status:** Decided. No `LIKE`/contains search.

- All text columns of `employee`, `manager` and `address` use `utf8mb4_unicode_ci` (checked in `information_schema`; the database default is the same).
- Under this collation, equality is case-insensitive and accent-insensitive (`hasan` = `HASAN`; `Hasán` = `Hasan`). Trailing spaces are ignored (PAD SPACE).
- `ManagerSearchCollationTest` pins this behavior. If the collation changes, that test fails.
- The contract says "equality under the column collation", not "exact match".

## D-009 React search form behavior

**Date:** 2026-12-10
**Status:** Decided. Matches the legacy behavior except where noted.

- **Empty fields are left out of the query.** Legacy submitted empty salary and allowance as `managerSearch.salary=` (empty string). Struts 2 converts that to null for `Double`, and `isNotEmpty(null)` is false, so no filter applies. This is inferred from the framework and the code, not run against the legacy app.
- A typed `0` is sent as typed. For salary and allowance it filters on 0. For text and integer fields the server treats it as no filter.
- Client rules are the legacy `common.js` rules (name needs three tokens, mobile starts with 6 or 3 and has 8 digits, cpr has 9 digits, email pattern). They apply only to non-empty values. A name of `0` fails the three-token rule, as it does in legacy.
- Numeric inputs accept only digits (legacy keypress rule), so salary and allowance take whole numbers only (inventory §6.11).
- Paging controls follow the legacy conditions: First and Previous when `pageNo != 1`, Next and Last when `pageNo != pageCount`. With zero rows, Next and Last still appear (legacy behavior).
- **Deviation:** changing Rows or paging reuses the filters of the last Search click. Legacy re-submitted whatever was typed in the form.
- **Deviation:** after an activation the list re-runs with the filters of the last Search click (see D-013). Legacy redirect state is lost (V-19 to confirm).
- With zero rows, Next and Last still appear, as legacy does. This is kept for now and listed under "Later cleanups" (D-014).
- The Address Active and Active selects: "Active" (the default) sends nothing, "Yes" sends `true`, "No" sends `false`.

## D-010 New text without a legacy equivalent

**Date:** 2026-12-10
**Status:** Decided. Listed here so the wording can be changed in one place.

- `Invalid request`: the 400 message for malformed or out-of-range query values (x-new, see `docs/api-contract/manager.yaml`).
- `No records found`: the empty-table message on the list page (`DataTable` default).
- `Cannot reach the server. Check your connection and try again.`: the network error (`ui-app/src/utils/errors.ts`).

## D-011 Activate/deactivate (F2) behavior

**Date:** 2026-12-10
**Status:** Decided. Matches `docs/api-contract/manager.yaml` (`PATCH /managers/{id}/active`).

- **Writes `emp_active` only.** Legacy `ManagerDao.updateManagerActive` is a bulk update on the inherited `active` property. A manager has no active column of its own, so deactivating a manager also deactivates the employee row.
- **`emp_update_date` is no longer auto-updated (schema change, approved).** The live `employee.emp_update_date` was changed in MySQL from `DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` to `TIMESTAMP NULL DEFAULT NULL`, with no `ON UPDATE` clause. The test schema (`spring-boot-api/src/test/resources/db/test-schema.sql`) matches. Activation now leaves every `employee`, `manager` and `address` column unchanged except `emp_active`, and the test checks that strictly. Note: this differs from the legacy app, which left MySQL to update `emp_update_date`. `manager`, `address` and `certificate` still have the old `ON UPDATE` clause; this change covers `employee` only.
- **404 when the manager row is missing (x-new).** The check is on the `manager` table, so an employee without a manager row also gets 404. Legacy returned the success message even when 0 rows changed.
- **400 unless `active` is a JSON boolean (x-new).** Jackson would coerce `"true"`, `"false"`, `1` and `0` into booleans by default. The request field is typed `Object` and checked with `instanceof Boolean`, so those values are rejected.
- **Messages keep the legacy typo:** `Manger {id} has been activated successfully` and `Manger {id} has been deactivated successfully`. The UI shows the server's message in the toast.
- **UI:** the row button and the confirm dialog are disabled while the request is pending. The dialog text is the legacy text (`Are you sure to activate Manager`, without the id).
- **Not checked live:** the PATCH was tested only against the test schema. It was not run against the dev data, because that would change dev rows.

## D-012 Prettier for formatting, and the Claude tooling under `.claude/`

**Date:** 2026-12-10
**Status:** Decided.

- **Prettier 3.10.2** (exact version) is a dev dependency of `ui-app/`. Config: `ui-app/.prettierrc.json` (no semicolons, single quotes, width 100, trailing commas), to match the existing code. Script: `npm run format`. It was not run across existing files, so the existing `ui-app/` source is unchanged.
- **Formatting hook:** `.claude/hooks/format-ui.mjs` runs after each `Edit` or `Write`. It formats `.ts`, `.tsx`, `.js`, `.jsx`, `.json` and `.css` files under `ui-app/` only.
- **Tooling:** `.claude/commands/migrate-feature.md`, skills `spring-rest-endpoint` and `react-feature-page` (with generic templates), and read-only agents `code-reviewer` and `legacy-analyzer` (tools `Read`, `Grep`, `Glob`).
- **Deny rule kept:** `Edit(struts2-app/**)` and `Write(struts2-app/**)`. The folder is `struts2-app/`, not `legacy-struts2/`.

## D-013 Filters are kept after an activation (deliberate UI difference)

**Date:** 2026-12-11
**Status:** Decided (UI behavior, F1 list and F2 activation). To be checked against the legacy run (V-19).

- After Activate or Deactivate, the list re-runs with the filters and paging of the last Search click, so the user stays on the same result set.
- Legacy: `toSuccessUpdateManagerActive` calls `searchManagers()` on a new action instance, so the search form state is not carried over. The list likely loses its filters and shows the unfiltered list. This is a deliberate difference, not a migration gap.
- The API has no state for this. The UI sends the same `GET /managers` query again. Contract: `docs/api-contract/manager.yaml`, `searchManagers` description.

## D-014 Later cleanups (not in this migration)

**Date:** 2026-12-11
**Status:** Deferred. Listed so they can be done in one pass later. Each needs its own decision.

- **Next and Last with zero rows.** Legacy shows Next and Last when `pageNo != pageCount`. With zero rows `pageCount` is 0, so they still appear although there is no next page. Kept as legacy (D-009). Later: hide them when `pageCount` is 0 or `pageNo >= pageCount`.

## D-015 `creationDate` comes from `emp_creation_date`

**Date:** 2026-12-11
**Status:** Decided. Corrects the earlier contract text, which used `mngr_creation_date`.

- The legacy list shows `Manager.getCreationDate()`, which is not overridden and returns `Employee.emp_creation_date` (inventory §6.7, corrected).
- The API `creationDate` uses `emp_creation_date` so it matches what legacy displays. `creationUser`, `updateDate` and `updateUser` keep the `mngr_*` columns, as the legacy getters do.
- The current code (`ManagerDto.from` reads `Manager.getCreationDate()` from `mngr_creation_date`) does not match this yet. Changing it is a code change and is waiting for approval.

## D-016 Out-of-range paging is a 400, not a clamp

**Date:** 2026-12-11
**Status:** Decided. x-new (legacy has no equivalent).

- `pageNo` below 1, or `rowCount` outside 1 to 20, returns 400 `Invalid request`.
- The current code does this (`ManagerSearchParams`: `@Min`/`@Max` with `@Valid`). It does not clamp. Earlier wording of "keep the paging clamp" described something that is not in the code; this entry follows the code.
- Legacy accepts any integer (`pageNo=0` gives a negative offset). Requests V-12 and V-13 record the legacy result.
