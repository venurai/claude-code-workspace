---
description: Run the architecture agent to turn docs/spec.md changes into a reviewed plan, implementation and pull request
argument-hint: [optional note about the spec change]
---
Use the Agent tool with subagent_type "architecture". Give it this task:

Process the changes in docs/spec.md against the main branch, following your STEP 1 to FINAL REPORT instructions. Do not skip the plan approval step.

$ARGUMENTS

When it returns, show its summary to the user unchanged, including the plan, any open questions, and the PR link if one was raised.
