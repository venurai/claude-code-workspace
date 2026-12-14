---
name: classicmodels-schema-inspect
description: Read-only inspection of the live MySQL classicmodels schema (columns, keys, foreign keys, delete rules, row counts, reference values) and comparison with the documented reference. Use before generating or changing any classicmodels table, or when the user asks what is in the database. Never writes to the database.
---

# classicmodels-schema-inspect

Read-only. Every query is a `SELECT` against `information_schema` or the `classicmodels` tables. Never run `INSERT`, `UPDATE`, `DELETE`, `DROP`, `ALTER`, or DDL through this skill.

## Connection

- Server: MySQL 8.0 on `localhost:3306`. Schema: `classicmodels`. User: `root`.
- Use the `DB_MSSQL_PWD` environment variable for the password. Pass it to the client as `MYSQL_PWD` for that one command only. If it is not set, ask the user to set it. Do not put the password on the command line or in a file.
- Client path on this machine: `/c/Program Files/MySQL/MySQL Server 8.0/bin/mysql`. Quote it, because of the spaces.

Example:

```bash
MYSQL="/c/Program Files/MySQL/MySQL Server 8.0/bin/mysql"
"$MYSQL" -uroot -t classicmodels -e "SELECT ..."
```

Use `-t` for table output and `-N` for bare values.

## Queries

Columns for one table, in order:

```sql
SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_KEY, COLUMN_DEFAULT, EXTRA
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = 'classicmodels' AND TABLE_NAME = '<table>'
ORDER BY ORDINAL_POSITION;
```

Foreign keys (in and out) and delete rules:

```sql
SELECT k.TABLE_NAME, k.COLUMN_NAME, k.REFERENCED_TABLE_NAME, k.REFERENCED_COLUMN_NAME,
       r.UPDATE_RULE, r.DELETE_RULE
FROM information_schema.KEY_COLUMN_USAGE k
JOIN information_schema.REFERENTIAL_CONSTRAINTS r
  ON r.CONSTRAINT_SCHEMA = k.CONSTRAINT_SCHEMA AND r.CONSTRAINT_NAME = k.CONSTRAINT_NAME
WHERE k.TABLE_SCHEMA = 'classicmodels' AND k.REFERENCED_TABLE_NAME IS NOT NULL;
```

Row counts: `SELECT COUNT(*) FROM <table>;`

Distinct reference values (use before validating any enum-like column):

```sql
SELECT status, COUNT(*) FROM orders GROUP BY status;
SELECT productLine FROM productlines;
```

Objects that might exist beyond tables (expected: none):

```sql
SELECT TABLE_NAME FROM information_schema.VIEWS WHERE TABLE_SCHEMA = 'classicmodels';
SELECT ROUTINE_NAME FROM information_schema.ROUTINES WHERE ROUTINE_SCHEMA = 'classicmodels';
SELECT TRIGGER_NAME FROM information_schema.TRIGGERS WHERE TRIGGER_SCHEMA = 'classicmodels';
```

## Compare with the reference

Compare the results with `.claude/skills/classicmodels-table-api/reference/tables.md`. Check:

- Table list: the eight tables.
- Column names, types, and nullability.
- Primary keys and whether any column is auto-increment. The expected `EXTRA` is empty for every column.
- Foreign keys and their `NO ACTION` delete rules.
- Row counts. The numbers may change as data changes. Report the difference but do not treat it as a schema error.
- Reference values (`orders.status`, `productlines.productLine`).

## Output

Report:

- A short table of what matches.
- Each difference, with the expected and actual values.
- Whether any difference would block generation.

Do not change `tables.md` from this skill. If the live schema has changed on purpose, tell the user and ask whether to update the reference.
