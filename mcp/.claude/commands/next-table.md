---
description: Build the REST API for the next unbuilt table (or the one named)
argument-hint: [tableName]
---
Use the `classicmodels-table-api` skill.
Target table: $ARGUMENTS (if empty, take the first unchecked table in the
"Progress" list in CLAUDE.md).
Follow the workflow in CLAUDE.md exactly: compare the live schema with
tables.md, write the contract yaml, STOP and wait for my approval, then
generate code, run ./mvnw verify, and tick the box in Progress.
Build only this table.