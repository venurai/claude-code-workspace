# Database – Library Management System (v1)

Source: docs/architecture.md (v1), derived from docs/spec.md (v5).
Schema name: book-library (from the owner's request; not in the architecture document).

Status of this file: sections 1–6 summarise the architecture. Section 7 holds the table definitions. These were chosen by the architect (not the owner) to be buildable. They are not in the spec or architecture. Anything in section 7 can change through a new decision, but changing an applied changeset is not allowed.

## 1. Engine and connection
- Database: MySQL 8.0 or later, InnoDB engine, character set `utf8mb4`, collation `utf8mb4_0900_ai_ci` (architecture 2).
- Connection details and credentials come from environment variables and are never stored in git (architecture 6.2).

## 2. Schema management
- Liquibase is the only way the schema changes (architecture 2, 6.3).
- Never edit an applied changeset. Add a new one (architecture 6.3).
- `spring.jpa.hibernate.ddl-auto` is `validate` or `none`. Hibernate never changes the schema (architecture 6.3).
- Changelog master file: `src/main/resources/db/changelog/db.changelog-master.xml`. Changesets go in `src/main/resources/db/changelog/changes/`.

## 3. Entities (architecture 4)
- Book: title (required), author, ISBN (optional, unique when given), cost (> 0), tags. No barcode.
- Copy: belongs to one Book; barcode (required, unique across all Copies); shelf label; status (`available`, `on_loan`, `lost`, `damaged`; `held` is Later); version field (9.3 B).
- Member: Member ID (UUID, unique, never reused; 9.1 item 3); name (required); phone; email; address. Phone and email may be shared. Version field (9.3 B).
- Loan: Copy, Member, checkout date, due date, renewal count (max 1), return date, outcome (`returned`, `lost`, `damaged`); status derived from these. Version field (9.3 B).
- Fine: one per Loan, created only when amount > 0. Fields: loan, amount ($), status (`unpaid`, `paid`), paid date. Always paid in full. Version field (9.3 B).
- Audit entry: actor (librarian), action, timestamp, affected record (spec 5.4). Storage decided in section 7.

Relationships:
- Book 1 to many Copy.
- Copy 1 to many Loan; at most one active loan per Copy.
- Member 1 to many Loan.
- Loan 0..1 Fine.

## 4. Derived values (never stored; architecture 4)
- Book availability = count of its Copies with status `available`.
- Member blocked = has an unpaid fine or an overdue loan. No stored "blocked" flag.
- Overdue loan = not returned and today is after the due date.
- Active loans = loans not returned, lost or damaged.

## 5. Concurrency (architecture 6.4, 9.3 B, 10.8)
- Optimistic locking with a `version` column on Copy, Member, Loan and Fine.
- A losing save is refused with `CONCURRENT_UPDATE`, HTTP 400, message from architecture 10.8.
- Book has no version column (architecture does not list it).

## 6. Security data (architecture 6.2, 9.3 D)
- Librarian passwords are stored as BCrypt hashes.
- The first librarian account is created outside the app by inserting a BCrypt hash. Setup steps are to be documented (9.3, "First librarian account").

## 7. Table definitions (architect decisions)

Conventions:
- Primary keys: `id BIGINT UNSIGNED AUTO_INCREMENT` unless stated otherwise.
- Foreign keys: `ON DELETE RESTRICT`. Records are never deleted in v1.
- Money: `DECIMAL(10,2)`, matching `BigDecimal` in code (architecture 6.1).
- Dates: `DATE` for business dates (library local time). Audit timestamps: `DATETIME(6)` in UTC.
- Status and outcome columns: `VARCHAR` with a `CHECK` constraint, not `ENUM`, so values can change in a later changeset.
- Table names are singular snake_case, with the same names as the entities.

### 7.1 book
| Column | Type | Null | Rules |
|---|---|---|---|
| id | BIGINT UNSIGNED | no | PK, auto increment |
| title | VARCHAR(255) | no | required |
| author | VARCHAR(255) | yes | |
| isbn | VARCHAR(20) | yes | UNIQUE (MySQL allows many NULLs) |
| cost | DECIMAL(10,2) | no | CHECK (cost > 0) |
| tags | VARCHAR(500) | yes | comma-separated list in v1 |

### 7.2 copy
| Column | Type | Null | Rules |
|---|---|---|---|
| id | BIGINT UNSIGNED | no | PK, auto increment |
| book_id | BIGINT UNSIGNED | no | FK to book.id |
| barcode | VARCHAR(50) | no | UNIQUE |
| shelf_label | VARCHAR(50) | yes | |
| status | VARCHAR(20) | no | CHECK (status IN ('available','on_loan','lost','damaged')) |
| version | INT UNSIGNED | no | DEFAULT 0 |

### 7.3 member
| Column | Type | Null | Rules |
|---|---|---|---|
| member_id | BINARY(16) | no | PK; UUID stored as 16 bytes, shown as text in the API |
| name | VARCHAR(255) | no | required |
| phone | VARCHAR(30) | yes | may be shared |
| email | VARCHAR(254) | yes | may be shared; 254 is the maximum valid email length |
| address | VARCHAR(500) | yes | |
| date_of_birth | DATE | yes | optional, default null, no backfill |
| version | INT UNSIGNED | no | DEFAULT 0 |

### 7.4 loan
| Column | Type | Null | Rules |
|---|---|---|---|
| id | BIGINT UNSIGNED | no | PK, auto increment |
| copy_id | BIGINT UNSIGNED | no | FK to copy.id |
| member_id | BINARY(16) | no | FK to member.member_id |
| checkout_date | DATE | no | |
| due_date | DATE | no | |
| renewal_count | TINYINT UNSIGNED | no | DEFAULT 0; CHECK (renewal_count <= 1) |
| return_date | DATE | yes | empty until returned |
| outcome | VARCHAR(20) | yes | CHECK (outcome IN ('returned','lost','damaged')) or NULL |
| version | INT UNSIGNED | no | DEFAULT 0 |

Index: `copy_id`, `member_id`, and `(member_id, return_date)` for the active-loan count. "At most one active loan per Copy" is enforced in code, not by a database constraint, because MySQL has no partial unique index.

### 7.5 fine
| Column | Type | Null | Rules |
|---|---|---|---|
| id | BIGINT UNSIGNED | no | PK, auto increment |
| loan_id | BIGINT UNSIGNED | no | FK to loan.id; UNIQUE (one fine per loan) |
| amount | DECIMAL(10,2) | no | CHECK (amount > 0) |
| status | VARCHAR(10) | no | CHECK (status IN ('unpaid','paid')) |
| paid_date | DATE | yes | set when paid |
| version | INT UNSIGNED | no | DEFAULT 0 |

### 7.6 librarian
Needed for login (section 6) and as the actor in the audit entry. The architecture does not list it, so this is a decision.

| Column | Type | Null | Rules |
|---|---|---|---|
| id | BIGINT UNSIGNED | no | PK, auto increment |
| username | VARCHAR(50) | no | UNIQUE |
| password_hash | VARCHAR(100) | no | BCrypt hash (60 characters) with room to spare |
| display_name | VARCHAR(255) | no | |

### 7.7 audit_entry
Storage for spec 5.4. The architecture leaves storage open, so this is a decision. It is append-only; no update or delete is allowed.

| Column | Type | Null | Rules |
|---|---|---|---|
| id | BIGINT UNSIGNED | no | PK, auto increment |
| librarian_id | BIGINT UNSIGNED | no | FK to librarian.id |
| action | VARCHAR(50) | no | e.g. CHECKOUT, RETURN, RENEWAL, PAYMENT, STATUS_CHANGE |
| occurred_at | DATETIME(6) | no | UTC |
| affected_type | VARCHAR(30) | no | e.g. COPY, MEMBER, LOAN, FINE |
| affected_id | VARCHAR(36) | no | the affected record's id as text (UUID for member) |

Index: `(affected_type, affected_id)`.

### 7.8 notification_log
Spec 5.5. Append-only, no relation to any other table, so no foreign keys and no version column. Date of notify is library local time as the spec says (an exception to the UTC audit convention). Type is free text in v1 (spec says "for example"). No index until a query needs one.

| Column | Type | Null | Rules |
|---|---|---|---|
| id | BIGINT UNSIGNED | no | PK, auto increment |
| notification | VARCHAR(1000) | no | the notification message text |
| type | VARCHAR(20) | no | channel, e.g. email or sms; no CHECK in v1 |
| date_of_notify | DATETIME(6) | no | library local time (America/New_York) |

## Decisions the architect made (for the owner to review)
- Surrogate `BIGINT` keys for all tables except `member`, which uses its UUID as the key.
- `version` is `INT UNSIGNED`, starts at 0, and is added to Copy, Member, Loan and Fine only. Book has no version column, because the architecture does not list it.
- Tags are stored as one `VARCHAR(500)` in v1 instead of a separate table.
- Status and outcome use `VARCHAR` plus `CHECK`, not `ENUM`.
- Sizes: names 255, email 254, phone 30, address 500, barcode 50, ISBN 20.
- Audit timestamps are UTC. Loan dates are library-local business dates.
- The `librarian` and `audit_entry` tables were added, since the architecture needs them but does not define them.

## Open items
- Schema name `book-library`: not covered by the architecture. It contains a hyphen, so it must be quoted (`` `book-library` ``) in SQL.
- Whether the architecture should list the tables above: the owner decides. The architecture and spec are not edited without asking.
