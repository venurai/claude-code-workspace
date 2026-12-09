# Library Management System

A REST API for a book library. A librarian logs in to manage books, copies and members, and to record checkouts, renewals, returns and fines.

## Spec

`docs/spec.md` (v5) is the source of truth. Status: reviewed and ready to build.
- Version 1 is the librarian-only slice in sections 3 and 4 of the spec.
- Everything under "Later" (section 12) and "Out of scope" (section 13) must not be built yet.
- If the spec does not say something, ask me. Do not invent rules.
- If the code and the spec disagree, stop and ask before changing either.
- If this file and the spec disagree, the spec wins. The rules below summarize the spec; the section numbers show where each one comes from.

## Stack

- Java 21
- Spring Boot 3.x (REST API), built with Maven
- Spring Security for librarian login (mechanism to be decided at the skeleton step)
- MySQL, with Liquibase for migrations
- Swagger / OpenAPI for API documentation

## Rules

Business rules (summary; the spec has the detail):
- A Book is a title and has no barcode. A Copy is a physical item with its own unique barcode. Loans and barcode scans always refer to a Copy, and availability is the number of Copies with status `available` (spec 5.1).
- The loan due date is checkout date + 4 calendar days. If it lands on a closed day (Sunday), it moves to the next open day. A renewal adds 4 days to the current due date, then the closed-day rule applies again. One renewal per loan (spec 6.4, 6.5).
- Late fine is $10 per day, counting only open days from the day after the due date up to and including the return date, capped at the book's cost (spec 9.1).
- A member cannot start a new loan if they have an unpaid fine or an overdue loan, but can still return books and pay fines. "Blocked" is derived, never stored (spec 9.2).
- A member can have at most 3 active loans (spec 6.6).
- Business hours are Monday to Saturday, 9:00 AM to 5:00 PM, in the library's local time (spec 8.1).
- Checkout, renewal, return and fine payment are refused on closed days (spec 7). Each of these has its own test.
- Every checkout, return, renewal, payment and status change records which librarian did it and when (spec 5.4).
- Every notification the app sends is stored after it is processed, with a system-generated ID, notification text, type (e.g. email, sms) and date of notify. All fields are mandatory, and the table has no relation to any other table (spec 5.5).

Engineering rules:
- Never read the current date or time directly (`LocalDate.now()`, `LocalDateTime.now()`, `Instant.now()`). Always take it from an injected `Clock` set to the library's time zone, so tests can fix "today". The acceptance examples use fixed dates and cannot be tested otherwise.
- Use `BigDecimal` for money. Never use `double` or `float`.
- Every endpoint except login requires an authenticated librarian. The Swagger UI and `/v3/api-docs` are open only in the local development profile and are switched off in any other profile.
- Every endpoint is documented in Swagger and has a test. Each acceptance example in spec section 11 must become an automated test.
- Database changes are Liquibase changesets only. Never edit the schema by hand, and never edit a changeset that has already been applied; add a new one instead. Hibernate must not change the schema: `spring.jpa.hibernate.ddl-auto` is `validate` or `none`.
- Librarian passwords are stored hashed. No secret (password, key, database credential) goes into git; they come from environment variables.

Working rules:
- Ask before deleting any file. Never edit `docs/spec.md` without asking first, even if it would make the code match.
- Build one spec action at a time (spec section 4). Keep each change small and finish it before starting the next.

## Commands

To be filled in once the project skeleton exists (build, test, run).

## Current step

Step 2: create the first agent, `spec-expert`, which answers questions about `docs/spec.md`. The Spring Boot skeleton (Java 21, MySQL connection, Swagger, librarian login) comes after that.