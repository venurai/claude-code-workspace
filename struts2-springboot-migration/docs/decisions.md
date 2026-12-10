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
