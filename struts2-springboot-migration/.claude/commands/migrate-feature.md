---
description: Migrate one legacy feature to the Spring Boot API and React UI, with approval before any code is written.
argument-hint: <feature name, for example manager>
---

Migrate the feature **$ARGUMENTS** from `struts2-app/` to `spring-boot-api/` and `ui-app/`.

Follow the steps in order. Do not skip the approval step.

## 1. Read the inputs
- Read `docs/progress.md`, `docs/inventory.md` (the section for this feature), and the contract `docs/api-contract/$ARGUMENTS.yaml`. If the contract does not exist, stop and say so.
- Run the `legacy-analyzer` agent on the feature. Use its report, not your memory.

## 2. Show the legacy behavior, then stop
Show, for each operation in the contract:
- The legacy SQL or DAO predicates, verbatim, with `path:line`.
- The exact success and error messages, verbatim.
- The validation rules.
- Anything marked "unverified" by the analyzer.

Then write the plan (what files you will create, which endpoints and screens) and **wait for approval**. If any legacy behavior is unclear, list it as a question and do not guess.

## 3. Build the backend (after approval)
- Use the `spring-rest-endpoint` skill.
- Run `./mvnw verify` in `spring-boot-api/` with `TEST_DB_USERNAME` and `TEST_DB_PASSWORD` set from the environment. Fix failures before continuing.

## 4. Build the frontend (after backend passes)
- Run `npm run gen:api` in `ui-app/` if the contract changed.
- Use the `react-feature-page` skill.
- Run `npm test`, `npm run build` and `npm run lint` in `ui-app/`. Fix failures before continuing.

## 5. Review
- Run the `code-reviewer` agent on the change. Fix every `blocker`. Report each `should-fix` to the user.

## 6. Update the docs
- Update `docs/progress.md` (status of the feature, test counts, open items).
- Add a decision to `docs/decisions.md` for any new behavior, deviation or new text.

## 7. Report
- Summarize what was built, the test results (with the real counts), and the open items. Do not commit unless the user asks.
