# CLAUDE.md — ui-app

Guidance for work in this module. The repo-level `CLAUDE.md` (migration goal, golden rules) applies too. Frontend conventions are in `.claude/rules/frontend.md`.

## What this is

React UI that replaces the legacy JSP screens (`struts2-app/src/main/webapp/`, read-only). It calls the Spring Boot API in `spring-boot-api/`.

Current state: **skeleton only.** One placeholder home page and shared components. No Manager screens, hooks, login, or auth. Feature work starts after a plan is approved.

## Stack

- React 19, TypeScript 5.9 (strict), Vite 8
- React Router (`react-router-dom` 7), TanStack Query 5, Axios
- react-hook-form + Zod 4 (with `@hookform/resolvers`)
- MUI 9 (decision D-002 in `docs/decisions.md`)
- Vitest 5 + jsdom, Testing Library, MSW 3
- openapi-typescript 7 for types from `docs/api-contract/manager.yaml`

## Commands

Run from this directory:

- Dev server: `npm run dev` → `http://localhost:5173`. Start the API first (`spring-boot-api/`, port 8080).
- Tests: `npm test`
- Build (type-check and bundle): `npm run build`
- Lint: `npm run lint`
- Regenerate API types after any change to `docs/api-contract/manager.yaml`: `npm run gen:api` (writes `src/api/types.ts`)

## Configuration

- `.env.development`: `VITE_API_BASE_URL=http://localhost:8080`. No `/api` prefix (decision D-004).
- Production env files are not created yet. Set `VITE_API_BASE_URL` at build time when the deployment target is decided.
- No secrets belong in the frontend. Anything prefixed `VITE_` is public.

## Layout

- `src/api/client.ts`: the one Axios instance
- `src/api/types.ts`: generated. Do not edit by hand.
- `src/utils/errors.ts`: `ApiError`, `toApiError`, the legacy error text
- `src/components/`: AppLayout, DataTable, FormField, ConfirmDialog, `toast/` (provider and hook)
- `src/pages/HomePage.tsx`: placeholder
- `src/router.tsx`, `src/App.tsx`: routes and providers
- `src/test/`: Vitest setup and the MSW server (no handlers yet)

## Known limitations

- The UI has not been run against the running API yet. Its first real use will be the Manager screens.
- The empty-table text ("No records found") and the network error text are new strings, with no legacy equivalent. They are listed in `.claude/rules/frontend.md` §5.
- `typescript` is 5.9, not the scaffold's 6.0, because of `openapi-typescript` (decision D-005).
