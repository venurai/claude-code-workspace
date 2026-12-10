---
paths:
  - "ui-app/**"
---

# Frontend rules – `ui-app/` (React 18 + TypeScript + Vite)

These rules add to `CLAUDE.md`. The goal is **screen-for-screen parity** with the legacy JSPs,
not a redesign.

## 1. Stack
- React 18, TypeScript (`strict: true`), Vite, React Router, TanStack React Query.
- Forms: React Hook Form + Zod (`@hookform/resolvers/zod`). Tests: Vitest + React Testing Library + MSW.
- Anything beyond this (UI kit, state library, etc.) must be recorded in `docs/decisions.md` before use. Keep the dependency list small.

## 2. Project structure (by feature)
```
src/
├── app/            # router, providers (QueryClient), layout, error boundary
├── shared/         # api client, ui primitives, hooks, utils, formatters
└── features/
    ├── employees/
    │   ├── api/        # fetch functions + React Query hooks
    │   ├── components/ # forms, tables, dialogs
    │   ├── pages/      # route-level components
    │   ├── schemas/    # Zod schemas (validation)
    │   └── types.ts
    ├── addresses/
    ├── certificates/
    ├── managers/
    └── reports/
```
- A feature never imports from another feature's internals; use its public `index.ts` or move shared code to `shared/`.
- Route components are thin: fetch, compose, render. Logic lives in hooks and utils.

## 3. Parity with the legacy UI
- Before building a screen, read its JSP and Action: field order, labels, required markers, default values, dropdown contents, button names, confirmation prompts, success/error messages, sort order, search criteria.
- Keep the same screen flow (list → view → edit, search → results, etc.) and the same user-visible text, verbatim.
- If the legacy app has i18n, Arabic text or RTL layout, preserve it (check the JSPs and resource bundles). If unclear, ask.
- Plain, consistent styling is fine; do not spend effort on visual redesign. Ideas go in `docs/decisions.md`.
- Deactivate actions show the same confirmation as legacy (or none, if legacy has none).

## 4. API access
- The API contract in `docs/api-contract/` is the source of truth. TypeScript types mirror it exactly; don't invent fields.
- One API client in `shared/api/` wrapping `fetch`: base URL from `import.meta.env.VITE_API_BASE_URL`, JSON handling, and conversion of non-2xx responses into a typed `ApiError` (`status`, `title`, `detail`, `errors: Record<string,string>`).
- No raw `fetch`/`axios` calls inside components.
- Dev: proxy `/api` to the backend in `vite.config.ts`. No hard-coded URLs.

## 5. Data fetching (React Query)
- Query keys from a per-feature key factory, e.g. `employeeKeys.list(filters)`, `employeeKeys.detail(id)`.
- One hook per operation: `useEmployees`, `useEmployee`, `useCreateEmployee`, `useDeactivateEmployee`, ...
- After a mutation, invalidate the affected keys (including list queries and related features, e.g. promoting a manager affects the employee detail and manager reports).
- Handle all three states in every screen: loading, error, empty. Don't render stale or partial data silently.

## 6. Forms and validation
- Zod schemas replicate the legacy validation rules **exactly**: same required fields, lengths, formats, ranges, and same message text.
- The backend is the authority. Always display server-side field errors (`ApiError.errors`) on the matching fields via `setError`, and show a form-level message for non-field errors.
- Disable the submit button while submitting; prevent double submits.
- Don't add client-side rules the legacy app lacks, and don't drop ones it has.

## 7. Data types and formatting
- **CPR is a string**, never a number (leading zeros, no arithmetic). Don't trim or reformat it unless legacy does.
- Salary and allowance are plain numbers from the API (backend uses `Double`). Do arithmetic only where legacy does it on screen; display format (decimals, currency text) must match legacy. Total pay = salary + allowance.
- Dates: format as legacy displays them. Don't depend on the user's browser locale unless legacy did.
- Active flag is a boolean in the UI; show "Active/Inactive" with the legacy wording.

## 8. TypeScript style
- No `any`. Use `unknown` and narrow. No non-null assertions (`!`) without a comment explaining why.
- Prefer `type` for data shapes and unions; avoid enums (use string-literal unions or `as const` objects).
- Function components only, typed props, named exports (default export only for lazy-loaded pages).
- Keep components under ~150 lines; extract hooks and subcomponents.
- ESLint + Prettier must pass with no warnings.

## 9. Routing
- React Router with routes mirroring legacy screens, e.g. `/employees`, `/employees/new`, `/employees/:id`, `/employees/:id/edit`.
- Invalid ids → a "not found" screen. API 401/403 → follow the legacy auth behavior (ask if unclear).
- Lazy-load route components per feature.

<!-- ## 10. Security and accessibility
- Never use `dangerouslySetInnerHTML`. Render all server data as text.
- Don't store PII (CPR, salary, addresses) in `localStorage`/`sessionStorage`, URLs, or console logs.
- Labeled inputs (`<label htmlFor>`), keyboard-operable controls, semantic HTML (`table`, `button`, `form`), visible focus, error messages associated with fields (`aria-describedby`). -->

## 11. Testing
- Vitest + React Testing Library; MSW to mock the API using the contract's shapes.
- Per feature, cover: list/search renders, create/edit happy path, **each validation message**, server error display, deactivate flow.
- Query by role/label/text like a user would; no testing of implementation details.
- A feature is not done until `cd ui-app && npm test` passes, and `npm run lint` and `npm run build` are clean.

## 12. Don'ts
- Don't add screens, fields, filters or flows the legacy app doesn't have.
- Don't change business rules, validation text or calculations "while we're here".
- Don't call the database or legacy app directly; only the new API.
- Don't edit anything in `struts2-app/`.