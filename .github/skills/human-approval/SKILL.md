---
name: human-approval
description: Enforces explicit human approval gates before advancing stages or performing commits and repository actions.
---

# Human Approval Gate

Use this skill for every stage approval and before commit, push, branch, PR, merge, or code-changing authorization.

## Rules

- Never infer approval from silence, ambiguity, or prior unrelated consent.
- Ask one direct approval question and wait for an explicit response.
- For rejections or changes, revise the artifact and request approval again.
- Record approved, rejected, or pending status with the approver and timestamp when requested.
- Separate artifact approval from commit, push, and PR authorization.
- If approval evidence is unavailable, stop with `NEEDS_HUMAN` or `BLOCKED`.

## Handoff Approval Fields

```yaml
approval:
  status: approved | rejected | pending | unavailable
  gate: gate1 | gate2 | gate3 | stage
  approver: string | null
  approved_at: ISO-8601 timestamp | null
```

Never proceed to the next stage until the gate requirements are satisfied.
