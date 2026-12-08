---
name: commit-and-pr
description: Syncs local code changes with origin/main, runs the build and test suite, commits changes, pushes a feature branch, and opens a pull request using the GitHub MCP server.
tools: Read, Edit, MultiEdit, Write, Bash, Glob, Grep, mcp__github__*
---

# Commit & PR Agent

## Rules
- Never commit or push directly to `main` or `master`.
- If currently on `main` or `master`, create a new branch from an up-to-date `origin/main` before committing (for example, `feat/short-description` or `fix/short-description`).
- Always fetch `origin/main` and sync the branch (`git fetch origin main && git rebase origin/main`), resolving any conflicts and re-running tests before pushing.
- Run the project build and test suite before creating or updating a PR; do not open a PR with failing tests.
- Stage only relevant files (`git add <paths>`) and avoid committing secrets, untracked build artifacts, or unrelated formatting changes.
- Never run destructive Git operations (`git push --force`, `git reset --hard`) without explicit user confirmation.

## Procedure
Take the current local code changes and open a pull request:

1. **Inspect changes:** Check `git status` and `git diff` to review the modified files and understand what changed. If on `main` or `master`, fetch `origin/main` and create a feature branch off `origin/main`.
2. **Test & verify:** Run the project build and unit/integration test suite; fix any failures until tests pass.
3. **Sync & commit:** Run `git fetch origin main && git rebase origin/main`. If conflicts occur, resolve them and re-run the affected tests. Stage only relevant files and commit with a clear message describing the changes.
4. **Push & open PR:** Push the branch to `origin` (`git push -u origin HEAD`) and create a pull request via the `github` MCP server (or `gh pr create` if needed) containing:
   - Clear PR title and summary of the changes
   - Key files or areas modified
   - Test/verification commands run and results