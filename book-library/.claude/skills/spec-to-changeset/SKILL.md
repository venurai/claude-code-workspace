---
name: spec-to-changeset
description: Turns table definitions and other database changes in library-liquebase/library-spec.md into Liquibase changesets, adds them to the master changelog, validates them, and applies them to MySQL only when the user says so. Use whenever the user asks to create, change, add, drop or apply database tables, columns, constraints, indexes or migrations for the Library Management System, or mentions library-spec.md, changesets, changelog, Liquibase, schema or the book-library database, even if they don't say "changeset".
---

# Spec to Liquibase changeset

This skill makes the database match `library-liquebase/library-spec.md`. It writes Liquibase changesets and never edits the schema by hand. The rules come from `CLAUDE.md` (Database changes, Working rules) and `docs/architecture.md` (6.3 Persistence).

## Rules that always apply

- Liquibase is the only way the schema changes. Hibernate never changes it (`ddl-auto` is `validate` or `none`).
- Never edit a changeset that has already been applied. Add a new changeset instead. To check whether one has been applied, use `mvn liquibase:status` (see step 5).
- Never create a changeset whose meaning can't be read from `library-spec.md` or `docs/architecture.md`. If the spec and the request disagree, stop and ask. Do not invent rules.
- Do not edit `docs/spec.md` without asking. Do not delete files without asking.
- Build one table or one spec change at a time. Finish one before starting the next.
- Passwords and database credentials never go into a changeset or into git. They come from `DB_MSSQL_PWD` and the properties files.
- Applying a changeset (`liquibase:update`) changes the real database. Only run it when the user has asked for it in this conversation.

## Where things live

- Project: `book-library/library-liquebase/` (Maven, Java 21, Liquibase 5.0.4, MySQL Connector/J).
- Master changelog: `src/main/resources/db/changelog/db.changelog-master.xml`. It is empty today. Each new changeset file is added to it with an `<include>`.
- Changeset files: `src/main/resources/db/changelog/changes/`. The `.gitkeep` is already there.
- Connection: `liquibase.properties` (local profile, default) and `liquibase-dev.properties` (dev profile, placeholders). Password comes from `DB_MSSQL_PWD`. Schema name: `book-library`.
- Source of table definitions: `library-liquebase/library-spec.md`, section 7 (7.1 book to 7.7 audit_entry).

## Step 1: Read the change

1. Read `library-spec.md`. Find the table or change the user means. If the user refers to a section number, use the same section.
2. Read `docs/architecture.md` (sections 4 and 6.3) to confirm the entity and its fields.
3. Compare them. If a field, type, size or rule appears in one document but conflicts with the other, stop and report the conflict. Do not pick one.
4. Check the existing changelog and changes folder. Never reuse a number or a changeset id.

## Step 2: Choose the file and the id

- File name: `NNN-create-<table>.xml` for a new table, or `NNN-<short-description>.xml` for a change. `NNN` is the next three-digit number (`001`, `002`, ...).
- One file per table. Create tables in dependency order: `librarian`, `book`, `copy`, `member`, `loan`, `fine`, `audit_entry`. A table must come after the tables it references.
- Changeset id: the file name without `.xml` (for example `001-create-book`). Author: `architect`.

## Step 3: Write the changeset

Use this shape. Use the `sql` change type for column-level rules that Liquibase's `createTable` doesn't express clearly (CHECK constraints, `UNSIGNED`, `DATETIME(6)`, character set and engine).

```xml
<?xml version="1.0" encoding="UTF-8"?>
<databaseChangeLog
        xmlns="http://www.liquibase.org/xml/ns/dbchangelog"
        xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
        xsi:schemaLocation="http://www.liquibase.org/xml/ns/dbchangelog
                            https://www.liquibase.org/xml/ns/dbchangelog/dbchangelog-latest.xsd">

    <changeSet id="001-create-book" author="architect">
        <createTable tableName="book">
            <column name="id" type="BIGINT UNSIGNED" autoIncrement="true">
                <constraints primaryKey="true" nullable="false"/>
            </column>
            <column name="title" type="VARCHAR(255)">
                <constraints nullable="false"/>
            </column>
            <!-- remaining columns exactly as in library-spec.md section 7 -->
        </createTable>
        <sql>ALTER TABLE book ADD CONSTRAINT chk_book_cost CHECK (cost &gt; 0)</sql>
        <rollback>
            <dropTable tableName="book"/>
        </rollback>
    </changeSet>
</databaseChangeLog>
```

Rules for the content:
- Copy every column, type, size, nullability, default and UNIQUE rule from `library-spec.md` section 7. Do not add or drop columns.
- Money is `DECIMAL(10,2)`. Member id is `BINARY(16)`. Dates are `DATE`; audit time is `DATETIME(6)`.
- Status and outcome columns are `VARCHAR` with a `CHECK ... IN (...)`, not `ENUM`.
- Foreign keys use `ON DELETE RESTRICT`. Name each constraint (`fk_<table>_<ref>`, `uq_<table>_<column>`, `chk_<table>_<column>`) so it can be dropped later.
- Each changeset has a `<rollback>` that undoes it. For a table, that is `dropTable`, and it must run after any child tables are dropped.
- Put the `version` columns on Copy, Member, Loan and Fine only, with `DEFAULT 0`. Book has no version column.
- Keep the table options that MySQL needs: InnoDB and `utf8mb4` (see `library-spec.md` section 1), for example `<modifySql dbms="mysql"><append value=" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"/></modifySql>`.

## Step 4: Add it to the master changelog

Add one `<include>` per new file, in order, to `db.changelog-master.xml`:

```xml
<include file="changes/001-create-book.xml" relativeToChangelogFile="true"/>
```

Never reorder or remove an include that has already been applied.

## Step 5: Validate, then stop before applying

1. Offline check: from `library-liquebase/`, run `mvn -B validate`. It must say BUILD SUCCESS.
2. Changelog check: `mvn liquibase:validate` connects to MySQL, so it needs `DB_MSSQL_PWD`. Run it only if the user has set the variable.
3. Status check (read-only): `mvn liquibase:status`. This lists which changesets are pending.
4. Report: the files created, the changeset ids, the pending list from `liquibase:status`, and whatever checks ran or could not run.

Do not run `mvn liquibase:update` unless the user has asked you to apply the changesets. When the user asks, run `liquibase:status` first, confirm the list with them, then run `liquibase:update`.

## APPLY (only when told the human approved)
1. Run: `mvn liquibase:update -Plocal` (in `library-liquebase/`).
2. Run: `mvn liquibase:status -Plocal`.
3. Only if both succeed, copy `library-spec.md` to `db-state/library-spec.applied.md` (in `library-liquebase/`). Create the `db-state/` folder if it does not exist. If `library-spec.applied.md` already exists, stop and ask before overwriting it.
4. On failure, report the error and stop. Do not retry, and do not change any changeset.

## Things this skill does not do

- It does not change `docs/spec.md` or `docs/architecture.md`. If the table definitions need a new decision, record it in `library-spec.md` section 7 and say so in the reply.
- It does not write Java entities or repositories.
- It does not roll back applied changes. A rollback is a new changeset, or a `liquibase:rollback` the user asks for.

## Final reply format

- Files created or changed, with links.
- Changeset ids in order.
- Anything from `library-spec.md` that was not clear, and what was done about it.
- Which checks were run and what they returned.
- Whether anything was applied to the database (normally: nothing).

## Never
- Edit or delete an applied changeset.
- Run anything against dev.
