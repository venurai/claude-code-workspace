---
description: Run the Liquibase agent (e.g. /liquibase status, /liquibase add a users table)
argument-hint: [status | validate | update | rollback N | describe a change]
allowed-tools: Bash(liquibase:*), Read, Write, Edit
---

Use the liquibase subagent to handle this request: $ARGUMENTS

Current migration state:
!`liquibase status --verbose 2>&1 | head -30`

If no arguments were given, just report the status above and suggest next steps.