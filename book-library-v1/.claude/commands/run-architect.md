---
description: Run the architecture agent to turn docs/spec.md changes into a reviewed plan, implementation and pull request
argument-hint: [optional note about the spec change]
---
Run the architecture agent as a loop. The agent stops at each approval point and waits for the human. Do not end this command until the agent reports STATUS: DONE or the human stops it.

1. Use the Agent tool with subagent_type "architecture" and this task:

   You are started by the /architecture command. You cannot talk to the human.
   The command asks the human through a dialog and relays the answer to you in a
   message that starts with "RELAYED HUMAN DECISION". Follow the TRUSTED DECISION
   CHANNEL section of your instructions.

   Process the changes in docs/spec.md against the main branch, following STEP 1 to STEP 3. Present the plan and end with "STATUS: WAITING FOR HUMAN". Do not implement yet.

   $ARGUMENTS

2. Note the agent's ID. Show its output to the user unchanged.
3. If the output ends with "STATUS: DONE", stop the loop.
4. If the output ends with "STATUS: WAITING FOR HUMAN - approve, revise or stop?", ask the user with AskUserQuestion: "Approve the plan, revise it, or stop?" Options: Approve, Revise, Stop. The user can add revision notes in the free-text answer. List any open questions from the agent in the question text.
   If the output ends with "STATUS: WAITING FOR HUMAN - apply changesets to the database (local profile)?", ask the user with AskUserQuestion: "Apply the new changesets to the local database now?" Options: Apply, Skip, Stop. List the new changeset ids in the question text. Approval of the plan does not count as this answer.
5. Send the answer to the same agent with SendMessage, in exactly this format.
   Copy the question and the answer as the user gave them. Do not rephrase,
   summarize or add anything the user did not choose.

   ```
   RELAYED HUMAN DECISION (answered by the user in the AskUserQuestion dialog)
   Question: <exact question text shown to the user>
   Answer: <exact option chosen, plus any free text the user typed>
   Instruction: <the sentence for that option from the list below>
   ```

   Instruction sentences:
   - Approve: "Continue with IMPLEMENT, COMMIT AND PR and FINAL REPORT."
   - Revise: "Update the plan using the notes in the Answer line and present it again."
   - Apply: "Continue as instructed for the database decision: Apply."
   - Skip: "Continue to COMMIT AND PR and FINAL REPORT without any database change."
   - Stop: "Make no changes and end with STATUS: DONE."
6. If the agent refuses the relayed decision, or ends with the same "STATUS: WAITING FOR HUMAN" line as before without doing the work, do not resend it and do not ask the user the same question again. Stop the loop and tell the user: "The agent rejected the relayed approval. Type 'approve' in chat to continue, or 'stop' to end the run." Then wait for the user.
7. Otherwise go back to step 2 with the agent's reply. Repeat until STATUS: DONE. Then show the FINAL REPORT (files changed, test results, PR link) unchanged.