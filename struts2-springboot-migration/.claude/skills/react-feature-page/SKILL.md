---
name: react-feature-page
description: Build a React list or action screen for one approved feature in ui-app (feature hooks, page, confirm dialog, toast, MSW tests), following the approved manager screen. Use only after the backend contract is approved and the UI behavior is confirmed.
---

# react-feature-page

Builds the frontend part of one feature. The approved manager screen is the reference:
- `ui-app/src/features/managers/` (hooks, search form rules)
- `ui-app/src/pages/ManagerListPage.tsx` and its test

The templates in `templates/` are generic copies with placeholders.

## Inputs (all required)
- The approved contract `docs/api-contract/<feature>.yaml`, and the generated types in `ui-app/src/api/types.ts` (run `npm run gen:api` after any contract change).
- The legacy screen (JSP) and its client validation (`js/common.js`), as shown in the plan.

## Placeholders
| Placeholder | Example | Meaning |
|---|---|---|
| `{{feature}}` | `managers` | Folder name under `src/features/` |
| `{{Feature}}` | `Manager` | Type and component stem |
| `{{pageTitle}}` | `Manager Management` | Legacy page title, verbatim |
| `{{route}}` | `managers` | Route path in `src/router.tsx` |

## Steps
1. Read the generated types. Do not write duplicate interfaces.
2. Feature hooks go in `src/features/{{feature}}/`. Reads use `useQuery`. Writes use `useMutation` and invalidate the affected query key.
3. Calls go through `apiClient` only. Errors are shown with `getErrorMessage(error)`.
4. Forms: react-hook-form with a Zod schema. Legacy rules apply only to non-empty values (as in `common.js`). Use `FormField` with `inputRef`.
5. Writes that change data use `ConfirmDialog` (cancel text "Close") and show the server's message with `useToast`. Disable the trigger while pending.
6. Add the page to `src/router.tsx`.
7. Test with MSW: one test per behavior, including the error and cancel paths. Mock every API call. Unhandled requests fail the test.
8. Run `npm test`, `npm run build` and `npm run lint` in `ui-app/`.

## Rules that always apply
- Keep legacy text verbatim, including typos. New text (no legacy equivalent) must be listed in `docs/decisions.md`.
- Do not add Edit, Add or Save controls unless the contract and the plan approve them.
- No auth headers (auth is deferred).
- Prettier runs automatically after each edit (`.claude/hooks/format-ui.mjs`).
