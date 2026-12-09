---
description: Branch, test, commit, sync with main, push and open a pull request (never merges)
argument-hint: <short PR title, e.g. "Add Books endpoints">
allowed-tools: Bash(git status:*), Bash(git diff:*), Bash(git branch:*), Bash(git log:*), Bash(gh pr view:*)
---
Raise a pull request for my current local changes. PR title: $ARGUMENTS

Follow these steps in order. Stop at the first problem, say what went wrong, and do nothing further.

1. **Check the branch.** Run `git branch --show-current`.
   - If it is `main` or `master`, create a new branch first: `feature/<short-slug-from-the-title>`. Never commit on `main`.
2. **Look at the changes.** Run `git status` and `git diff --stat`.
   - If there is nothing to commit, say so and stop.
   - If any changed file looks like a secret (`.env`, `*.pem`, `*.key`, or contains a password or token), stop and list it. Do not stage it.
3. **Run the tests.**
   - If `pom.xml` exists, run `mvn test`. If anything fails, stop and show the failure.
   - If there is no `pom.xml` yet, say "no tests to run" and continue.
4. **Commit.** Stage the changes and write a clear commit message: a short imperative subject (under 72 characters), then one or two lines saying why. Name the spec section when it applies (for example "spec 6.4").
5. **Sync with main.** Run `git fetch origin`, then `git rebase origin/main`.
   - If there are conflicts, stop. Run `git rebase --abort`, tell me which files conflict, and do not try to resolve them.
6. **Push the branch.** `git push -u origin <branch>`. Never push `main`. Never force push. If the push is rejected, stop and report.
7. **Open the pull request** with `gh pr create --base main`, using the title above and this body:
   - **What changed:** 2 to 4 bullets.
   - **Spec:** the section numbers this covers.
   - **Acceptance examples covered:** the numbers from spec section 11, or "none".
   - **How it was tested:** the test result, or "docs only".
   - **Open questions:** anything I should decide.
8. **Print the PR link and stop.** Do not merge. Do not approve. I review and merge on GitHub.