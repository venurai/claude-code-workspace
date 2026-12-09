# Architecture – Library Management System (v1)

Derived from `docs/spec.md` (v4) and `CLAUDE.md`. Where the spec is silent, this document says so instead of inventing a rule. The spec wins on any conflict.

## 1. Scope

Version 1 is a librarian-only REST API (spec 3, 4). The librarian logs in and manages books, copies, members, checkouts, renewals, returns, fines and lost/damaged status. Members do not log in (spec 2). Everything under "Later" (spec 12) and "Out of scope" (spec 13) is not built.

## 2. Technology Stack

| Concern | Choice | Source |
|---|---|---|
| Language | Java 21 | CLAUDE.md |
| Framework | Spring Boot 3.x (REST API) | CLAUDE.md |
| Build | Maven | CLAUDE.md |
| Authentication | Spring Security form login with server-side session cookie; BCrypt password hashing (9.3 D) | CLAUDE.md, spec 2 |
| Database | MySQL | CLAUDE.md |
| Migrations | Liquibase (the only way the schema changes) | CLAUDE.md |
| API docs | Swagger / OpenAPI | CLAUDE.md |

## 3. Logical Components

The spec defines these areas. The package layout is not decided yet.

1. **Auth** – librarian login and logout (spec 4.1). One role; every logged-in user has full access (spec 2). No screens for creating accounts or resetting passwords in v1 (spec 2, 12.11).
2. **Catalog** – Books (title, author, ISBN, cost, tags) and Copies (barcode, shelf label, status) (spec 4.2–4.4, 5.1, 5.3).
3. **Members** – create, edit, search, and view a member's current loans, overdue loans and unpaid fines (spec 4.9–4.12, 5.2).
4. **Lending** – checkout, renewal, return, fine payment, and the overdue-loan list (spec 4.13–4.17, 6).
5. **Fines** – late-fine calculation, the fine record, and payment (spec 9.1).
6. **Calendar** – open days, business hours and the closed-day rule (spec 7, 8.1). Used by due dates, renewals, returns and fine calculation.
7. **Audit** – records which librarian did each checkout, return, renewal, fine payment and status change, and when (spec 5.4).

## 4. Domain Model

```
Book 1 ──< Copy 1 ──< Loan (one active loan per Copy) >── 1 Member
                             │
                             └── 0..1 Fine (one per loan, only if amount > 0)
```

- **Book**: title (required), author, ISBN (optional, unique when given), cost (> 0), tags. No barcode (spec 5.1, 5.3).
- **Copy**: belongs to one Book; barcode (required, unique across all Copies); shelf label (text); status (`available`, `on_loan`, `lost`, `damaged`; `held` is Later). Loans and scans refer to a Copy, never a Book (spec 5.1).
- **Member**: system-generated Member ID (UUID, unique, never reused); name (required), phone, email, address, date of birth (optional, DATE, default null). Phone and email may be shared between members (spec 5.2, 5.3).
- **Loan**: Copy, Member, checkout date, due date, renewal count (max 1), return date, outcome (`returned`, `lost`, `damaged`), status derived from these (spec 6).
- **Fine**: one per loan, created only if the amount is above 0. Fields: loan, amount, status (`unpaid` or `paid`), paid date. Always paid in full; partial payments are not allowed (spec 9.1).
- **Audit entry**: actor (librarian), action, timestamp, and the affected record (spec 5.4). The spec does not say how audit entries are stored or queried.

### Derived values (never stored)

- **Availability of a Book** = count of its Copies with status `available` (spec 5.1).
- **Member is blocked from borrowing** = has any unpaid fine, or has an overdue loan (spec 9.2). The spec forbids storing a "blocked" flag (spec 5.2).
- **Overdue loan** = not returned and today's date is after the due date (spec 9.2).
- **Active loans** = loans not yet returned, lost or damaged (spec 6.6, 10.1).

## 5. Key Flows

### 5.1 Checkout (spec 6.6, 6.4)
1. Look up the Copy by barcode. Refuse if unknown.
2. Look up the Member by Member ID. Refuse if unknown.
3. Refuse if the Copy is not `available`.
4. Refuse if the member is blocked (unpaid fine or overdue loan; see Derived values).
5. Refuse if the member has 3 active loans.
6. Otherwise: due date = checkout date + 4 calendar days, then the closed-day rule. Copy becomes `on_loan`. Write the loan and audit entry in one transaction.

### 5.2 Renewal (spec 6.5, 7)
1. Refuse on a closed day.
2. Refuse if the loan is overdue or already renewed.
3. New due date = current due date + 4 days, then the closed-day rule again. Record the renewal and audit entry.

### 5.3 Return (spec 6.7, 9.1, 7)
1. Refuse on a closed day.
2. Refuse if the barcode is unknown or the Copy is not `on_loan`.
3. Close the loan. Late fine = $10 × open days from the day after the due date up to and including the return date, capped at the Book's cost. If above 0, create an `unpaid` fine.
4. Copy becomes `available`. Record the audit entry.

### 5.4 Mark lost / damaged (spec 4.7, 10.1)
- If the Copy is `on_loan`, the loan closes with outcome `lost` or `damaged`. Late fine is calculated up to that date (capped). The loan leaves the member's active count.
- Copy becomes `lost` or `damaged`. Audit entry recorded.

### 5.5 Mark available again (spec 4.8)
- Copy `lost` or `damaged` becomes `available`. Audit entry recorded.

### 5.6 Fine payment (spec 9.1)
1. Refuse on a closed day.
2. Mark one fine `paid` with the paid date. Audit entry recorded.

## 6. Cross-Cutting Concerns

### 6.1 Calendar and time
- Open days: Monday to Saturday. Closed: Sunday, fixed in code (spec 8.1; librarian decision).
- Business hours: 9:00 AM to 5:00 PM, library local time (spec 8.1). Library local time is America/New_York (spec 2).
- The app never reads the current time directly. Use an injected `Clock` set to the library's time zone (CLAUDE.md). Tests fix "today" through this `Clock`.
- All money uses `BigDecimal` (CLAUDE.md).

### 6.2 Security
- Every endpoint except login requires an authenticated librarian (CLAUDE.md, spec 2).
- Passwords stored hashed (CLAUDE.md).
- Secrets (passwords, keys, database credentials) come from environment variables. None go into git (CLAUDE.md).
- Swagger UI and `/v3/api-docs` are open only in the local development profile and are off in every other profile (CLAUDE.md).

### 6.3 Persistence
- Schema changes are Liquibase changesets only. Never edit an applied changeset; add a new one (CLAUDE.md).
- Hibernate must not change the schema: `spring.jpa.hibernate.ddl-auto` is `validate` or `none` (CLAUDE.md).

### 6.4 Concurrency
- Desk operations on the same record use optimistic locking (version field, Liquibase changeset). A conflicting save is refused with `CONCURRENT_UPDATE` (10.8). See 9.3 B.

### 6.5 Errors
- Every refusal (unknown barcode, unknown member, closed day, limit reached, etc.) returns HTTP **400** (librarian decision, 9.1). Message text is still open (9.2 C).

## 7. API Documentation and Testing

- Every endpoint is documented in Swagger/OpenAPI and has a test (CLAUDE.md).
- Each acceptance example in spec section 11 becomes an automated test (CLAUDE.md). The 11 examples cover: borrowing limit, copy not available, due date, closed-day due date, late fine, fine cap, unpaid fine blocks borrowing, overdue blocks borrowing, renewal, renewal when overdue, availability.
- Each closed-day refusal (checkout, renewal, return, fine payment) has its own test (CLAUDE.md, spec 7).

## 8. Build Order

Built one spec action at a time (spec section 4; CLAUDE.md). Each action is small and finished before the next starts.

Current step (CLAUDE.md): step 2, the `spec-expert` agent. Next: the Spring Boot skeleton (Java 21, MySQL connection, Swagger, librarian login).

## 9. Decisions and Open Questions

### 9.1 Answered by the librarian owner

| # | Question | Answer | Status vs. spec |
|---|---|---|---|
| 1 | Library time zone | EST | Resolved in round 2: America/New_York (see 9.2, item 3). |
| 2 | Desk actions limited to business hours? | Yes | **Not in spec.** Spec 8.1 defines hours but no rule limits desk actions to them. Spec 7 only forbids closed days. |
| 2b | Return after 5:00 PM on the due date counts as on time? | Yes | **Conflicts with spec 6.4**, which says on time means returning *on or before closing time*. Also, if desk actions are limited to hours (answer 2), a return after 5:00 PM cannot be recorded at all. |
| 3 | Member ID format | UUID | Not in spec (spec says only "unique, never reused"). Compatible with spec. |
| 4 | Sunday closed: fixed code or configuration? | Fixed code | Not in spec, but matches spec 8.1 (Sunday closed; holidays Later). |
| 5 | HTTP status and message for each refusal | 400 for all refusals | Not in spec. Messages were not answered (see 9.2, item C). |
| 6 | Way to read the audit trail in v1 | No | Consistent with spec section 4, which has no audit-reading action. |

### 9.2 Decisions made in the second round

| # | Question | Decision | Spec change |
|---|---|---|---|
| 1 | On-time return | Keep spec 6.4: on time means on or before 5:00 PM on the due date. | None needed. |
| 2 | Add "desk actions limited to hours" to the spec? | No. | None. See 9.3, item A. |
| 3 | Currency and time zone | Fines in US dollars ($). Time zone America/New_York. | Applied: spec 2, 9.1, 11 (examples 5 and 6); CLAUDE.md fine rule. |
| 4 | Refusal messages | Provide text for each refusal (section 10). | None. |

### 9.3 Architect decisions on the remaining items

The librarian owner delegated these. Each one has a reason. Items marked **spec amendment needed** cannot be built until the spec is changed, and per CLAUDE.md the spec is changed only with your approval.

| # | Item | Decision | Why | Spec amendment needed? |
|---|---|---|---|---|
| A | Desk-hour limit | **Enforce in code**: checkout, renewal, return and fine payment are refused outside Monday–Saturday 9:00 AM–5:00 PM America/New_York. The check uses the injected `Clock`. | The librarian said yes. It is the only reading that keeps spec 6.4 without a contradiction. Spec 8.1 already defines the hours. | **Done.** Added to spec section 7 with your approval: "Checkout, renewal, return and fine payment can only be recorded during business hours (8.1)." |
| B | Concurrent desk actions | **Optimistic locking** (a version field on Copy, Member, Loan and Fine, added by Liquibase changeset). A save that loses the race is refused with code `CONCURRENT_UPDATE`, HTTP 400, and the message in 10.8. | Two librarians can act on one Copy at the same time. Locking stops a double checkout without locking rows for the whole desk session. The 400 status keeps the librarian's "400 for refusals" decision. | No. |
| C | Lost copy with a fine | **Yes, created as `unpaid`**, the same as a normal return. | Spec 10.1 says the late fine is "calculated up to that date", and spec 9.1 says a fine record is created whenever the amount is above $0. | No. |
| D | Auth mechanism | **Spring Security form login with a server-side session cookie** (`HttpOnly`, `Secure`, `SameSite=Strict`), with CSRF protection on state-changing requests. Passwords hashed with BCrypt. Bad credentials return **401**, not 400, because 401 is the standard status for authentication failures and not a business refusal. | Simplest option for a single-role desk app. No tokens to store or revoke. Swagger can test it with the login endpoint. | No. |

Why the decisions are made this way:
- **Item A and the time of day.** Under the spec's day-based rules, a return at 5:30 PM on the due date gives the same fine (zero) and is not overdue. So the time of day only matters for the desk-hour check itself, not for any fine or due-date calculation.
- **First librarian account.** Spec 2 says it is created outside the app. The setup steps will document how to insert it with a BCrypt hash. No password goes into git.

## 10. Refusal Messages

All refusals return **HTTP 400** (9.1). Each refusal has a stable error code for tests and a message for the librarian. Codes are proposed here. Placeholders in `{braces}` are filled in by the app. Amounts use `$`. Times in messages use EST/America/New_York.

### 10.1 Checkout

| Code | When | Message |
|---|---|---|
| `BARCODE_UNKNOWN` | No Copy has this barcode | No copy found with barcode {barcode}. Check the barcode and try again. |
| `MEMBER_UNKNOWN` | No member has this Member ID | No member found with ID {memberId}. Check the ID and try again. |
| `COPY_ON_LOAN` | Copy is on loan | Copy {barcode} is already on loan to another member. |
| `COPY_LOST` | Copy is marked lost | Copy {barcode} is marked lost and cannot be borrowed. |
| `COPY_DAMAGED` | Copy is marked damaged | Copy {barcode} is marked damaged and cannot be borrowed. |
| `MEMBER_UNPAID_FINE` | Member has an unpaid fine | {memberName} has unpaid fines of ${total}. Record the payment before borrowing. |
| `MEMBER_OVERDUE_LOAN` | Member has an overdue loan | {memberName} has an overdue book ({bookTitle}, due {dueDate}). Return it before borrowing. |
| `MEMBER_LOAN_LIMIT` | Member has 3 active loans | {memberName} already has 3 books on loan. The limit is 3. Return a book before borrowing another. |

If a member has both an unpaid fine and an overdue loan, return the unpaid-fine message first. The spec does not say which to show first; this order is a proposal.

### 10.2 Renewal

| Code | When | Message |
|---|---|---|
| `LOAN_UNKNOWN` | No loan with this ID | No loan found with ID {loanId}. |
| `LOAN_OVERDUE` | Loan is overdue | This loan is overdue, so it cannot be renewed. Return the book and pay any fine. |
| `LOAN_ALREADY_RENEWED` | Loan was already renewed | This loan has already been renewed. A loan can be renewed only once. |

### 10.3 Return

| Code | When | Message |
|---|---|---|
| `BARCODE_UNKNOWN` | No Copy has this barcode | No copy found with barcode {barcode}. Check the barcode and try again. |
| `COPY_NOT_ON_LOAN` | Copy is not on loan | Copy {barcode} is not on loan, so it cannot be returned. If it was lost and has been found, mark it available instead. |

### 10.4 Fine payment

| Code | When | Message |
|---|---|---|
| `FINE_UNKNOWN` | No fine with this ID | No fine found with ID {fineId}. |
| `FINE_ALREADY_PAID` | Fine is already paid | This fine has already been paid. |

### 10.5 Closed day (checkout, renewal, return, fine payment)

| Code | When | Message |
|---|---|---|
| `LIBRARY_CLOSED` | Today is Sunday | The library is closed on Sundays. {action} cannot be recorded today. |

`{action}` is one of: Checkout, Renewal, Return, Fine payment.

### 10.6 Desk hours (decision 9.3 A; spec amendment needed)

| Code | When | Message |
|---|---|---|
| `OUTSIDE_BUSINESS_HOURS` | Desk action outside Monday–Saturday 9:00 AM–5:00 PM | {action} can only be recorded between 9:00 AM and 5:00 PM (America/New_York). It is now {currentTime}. |

### 10.8 Concurrency (decision 9.3 B)

| Code | When | Message |
|---|---|---|
| `CONCURRENT_UPDATE` | Another librarian changed the same Copy, Member, Loan or Fine first | This record was just changed by another librarian. Check the current details and try again. |

### 10.7 Catalog and members

| Code | When | Message |
|---|---|---|
| `TITLE_REQUIRED` | Book title is empty | A book title is required. |
| `COST_INVALID` | Cost is 0 or less | The book cost must be greater than $0. |
| `ISBN_DUPLICATE` | ISBN is already used by another book | Another book already has ISBN {isbn}. |
| `BOOK_UNKNOWN` | Adding a copy to a book that does not exist | No book found with ID {bookId}. |
| `BARCODE_REQUIRED` | Copy barcode is empty | A barcode is required for each copy. |
| `BARCODE_DUPLICATE` | Barcode is already used by another copy | Barcode {barcode} is already used by another copy. |
| `COPY_NOT_LOST_OR_DAMAGED` | "Make available" on a copy that is not lost or damaged | Only a lost or damaged copy can be made available again. Copy {barcode} is {status}. |
| `MEMBER_NAME_REQUIRED` | Member name is empty | A member name is required. |
| `MEMBER_UNKNOWN` | Editing or viewing a member that does not exist | No member found with ID {memberId}. |
