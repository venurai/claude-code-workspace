---
paths:
  - "ui-app/**"
---

# Frontend rules – `ui-app/` (React 19 + TypeScript + Vite)

These rules add to `CLAUDE.md` (repo root) and `ui-app/CLAUDE.md`. The goal is **screen-for-screen parity** with the legacy JSPs, not a redesign.

## 1. Stack
- React 19, TypeScript 5.9 (`strict: true`), Vite 8.
- React Router (`react-router-dom` 7), TanStack React Query 5, Axios.
- Forms: react-hook-form with Zod (`zod` 4, `@hookform/resolvers`).
- UI: MUI 9 (`@mui/material`, `@emotion/react`, `@emotion/styled`). Decision D-002.
- Tests: Vitest 5 (`jsdom`), Testing Library (`@testing-library/react`, `@testing-library/dom`), MSW 3.
- API types: `openapi-typescript` 7.
- Anything beyond this list must be recorded in `docs/decisions.md` first. Keep the dependency list small.

## 2. Structure
- `src/api/client.ts`: the one Axios instance. Base URL from `VITE_API_BASE_URL`. No auth yet.
- `src/api/types.ts`: **generated** by `npm run gen:api` from `docs/api-contract/manager.yaml`. Never edit by hand. Regenerate after every contract change.
- `src/utils/errors.ts`: `ApiError` and `toApiError`. Every API failure reaches the UI as an `ApiError`.
- `src/components/`: shared components only (AppLayout, DataTable, FormField, ConfirmDialog, toast/).
- `src/pages/`: one folder or file per screen. Placeholder home page only for now.
- `src/router.tsx`: all routes. `src/App.tsx`: providers (QueryClient, MUI theme, toast, router).
- Feature hooks (`useXxx`) go in `src/features/<feature>/` once approved. Do not put request code inside components.

## 3. API access
- Call the API only through `apiClient`. Do not use `fetch` or a second Axios instance.
- Use the generated types from `src/api/types.ts` for request and response bodies. Do not write duplicate interfaces.
- Reads use TanStack Query (`useQuery`). Writes use `useMutation` and then invalidate the affected queries.
- Paths and methods come from the contract. The UI does not invent endpoints.
- Errors: show `error.message` from `ApiError`. Do not show raw Axios messages or status codes to users.

## 4. Forms
- Use react-hook-form with a Zod schema (`zodResolver`). Schemas encode the rules that exist in the legacy `common.js` client validation (see inventory §3.2), with the same messages:
  - `Please enter {label}` for required fields.
  - `{label} should contain three tokens` for Name.
  - `{label} should start with 6 or 3` and `{label} should contain 8 digits` for Mobile.
  - `{label} should contain 9 digits` for Cpr.
  - `{label} is not valid` for Email.
- Legacy rules are client-side only. The server does not enforce them. Keep the same rules on the UI and do not add new ones.
- Use `FormField`. Pass the `register()` ref as `inputRef`, not `ref`, so focus and validation reach the `<input>`.
- Keep legacy input limits as `inputProps.maxLength`, using the same numbers as the legacy JSPs.
- Money and numeric inputs: legacy only lets users type whole numbers (inventory §6.11). Keep the same behavior unless the user decides otherwise.

## 5. Messages and text
- Keep legacy text verbatim, including typos. Example: `Manger {id} has been activated successfully`.
- New text that has no legacy equivalent (for example the empty-table text and the network error) must be listed in `docs/decisions.md` or flagged in the task summary.
- The page title is "Manager Management", as in the legacy layout.

## 6. Shared components
- `DataTable<T>`: columns with `header` and `render`, `getRowId`, `emptyMessage`.
- `ConfirmDialog`: used for activate/deactivate and save confirmations. Dismiss button text is "Close", as in the legacy modals.
- Toast: `useToast().showToast(message, severity)`. Inside `ToastProvider` only.
- Do not add a second UI kit or ad-hoc styling systems. Use MUI `sx` for layout tweaks.

## 7. Tests
- `npm test` must pass before a task is done. Build (`npm run build`) and lint (`npm run lint`) must pass too.
- Test behavior, not implementation: render the screen, interact, assert what the user sees.
- Mock every API call with an MSW handler in the test that needs it. Unhandled requests fail the test (`onUnhandledFrame: 'error'` in `src/test/setup.ts`).
- Test names describe behavior, for example `renders the placeholder home page inside the layout`.

## 8. Out of scope until approved
- Manager activation screen (F2 in `docs/api-contract/manager.yaml`). The F1 search and list page is built at `/managers`.
- Add, edit and save screens. Blocked by the legacy `saveManager` `5/0` (inventory §6.1).
- Employee screens. There is no legacy screen for them (inventory §7).
- Login, roles and any auth header handling.
