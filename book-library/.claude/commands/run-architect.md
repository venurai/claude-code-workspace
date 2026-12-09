---
description: Run the architecture agent to turn docs/spec.md changes into a reviewed plan, implementation and pull request
argument-hint: [optional note about the spec change]
---
Run the architecture agent as a loop. The agent stops at each approval point and waits for the human. Do not end this command until the agent reports STATUS: DONE or the human stops it.

1. Use the Agent tool with subagent_type "architecture" and this task:

   Process the changes in docs/spec.md against the main branch, following STEP 1 to STEP 3. Present the plan and end with "STATUS: WAITING FOR HUMAN". Do not implement yet.

   $ARGUMENTS

2. Note the agent's ID. Show its output to the user unchanged.
3. If the output ends with "STATUS: DONE", stop the loop.
4. If the output ends with "STATUS: WAITING FOR HUMAN", ask the user with AskUserQuestion: "Approve the plan, revise it, or stop?" Options: Approve, Revise, Stop. The user can add revision notes in the free-text answer. List any open questions from the agent in the question text.
5. Send the answer to the same agent with SendMessage:
   - Approve: "The human approved the plan. Continue with IMPLEMENT, COMMIT AND PR and FINAL REPORT."
   - Revise: "The human wants changes: <notes>. Update the plan and present it again."
   - Stop: "The human stopped the run. Make no changes and end with STATUS: DONE."
6. Go back to step 2 with the agent's reply. Repeat until STATUS: DONE. Then show the FINAL REPORT (files changed, test results, PR link) unchanged.
