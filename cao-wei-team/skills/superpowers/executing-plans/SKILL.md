---
name: executing-plans
description: Use when executing an implementation plan in the current session as the implementer yourself — your human partner chose inline execution, or no subagent tool is available
---

# Executing Plans

Execute the plan yourself, task by task, in this session: no implementer subagent per task, no reviewer per task. One fresh-context review of the whole branch at the end.

**Why inline:** Subagent-driven development pays for a fresh implementer and a fresh reviewer on every task, each re-reading the codebase from zero. Inline execution pays for one context (yours) plus one reviewer at the end. What it gives up is a fresh context per task and a second pair of eyes per task. This skill keeps what those two things bought, by other means: the brief is the spec, the ledger is your memory, TDD is the per-task gate, and the final reviewer is the second pair of eyes.

**Core principle:** The plan already did the thinking. Execute it exactly, prove each step with a test you watched fail and then pass, and leave a record that survives your own forgetting.

**Narration:** between tool calls, narrate at most one short line — the ledger and the tool results carry the record.

**Continuous execution:** Do not pause to check in with your human partner between tasks. They chose inline execution to spend less, not to answer "should I continue?" after every task. Execute all tasks from the plan without stopping.

**Rulings, not stalls.** Conflicts, ambiguities, plan defects — decide them. The spec is the binding authority, the plan is its argument, and your judgment settles what neither answers. Record every decision in the ledger as `Ruling: — — `, and keep going. Deviating from the plan without a ledgered ruling is a decision made in secret.

Four things stop you, and only these: an irreversible or destructive operation; a security-sensitive action; a side effect outside this worktree that norms say you ask about first (a merge, a push to a shared branch, a publish); and a plan so broken that every path forward is a guess. For those, stop and ask.

## When to Use

- You have a plan from superpowers:writing-plans and your human partner chose inline execution at the handoff.
- Your harness has no subagent tool. Never fabricate a dispatch; run the plan here.
- Tasks are mostly independent. A fully specified plan makes inline execution transcription plus testing.

Prefer superpowers:subagent-driven-development when your human partner wants a review gate on every task, or when the plan is long enough that its later tasks would run on a compacted context.

## The Process

```
Setup: worktree, workspace + ledger, read plan + spec, pre-flight scan
   ↓
Per Task (repeat):
   1. Take the task — read the brief (exact values, not your memory)
   2. Work the steps in order (TDD: watch the test fail, then pass)
   3. Completion contract — every test named in the brief ran; final run passed
   4. Complete the task — task-done runs tests, appends ledger line, mark todo done
   ↓
Final whole-branch review (fresh reviewer on most capable model)
   ↓
Re-grade findings by effect; Critical/Important → ONE fix pass (RED→GREEN each); Minor → ledger
   ↓
Delete plan's workspace → superpowers:finishing-a-development-branch
```

## Setup

- Use superpowers:using-git-worktrees to work in an isolated workspace. Never implement on main/master without explicit consent.
- Track progress in a ledger file (`/.superpowers/sdd/<plan>/progress.md`), not only in todos. The ledger survives context compaction.
- If the ledger's first line names your plan, tasks marked `complete` are DONE — resume at the first task without one.
- Read the plan once, note Global Constraints, create a todo per task. Read the Spec too — the spec is the authority the plan argues from.
- **REQUIRED SUB-SKILL:** load superpowers:test-driven-development before Task 1.
- Pre-flight: scan the plan for conflicts between tasks (interfaces one task produces vs another consumes). Rule on each conflict, ledger it, then start.

## The Task Loop

### 1. Take the task
- Read the brief for every task (exact values, signatures, test cases), even ones you remember.
- Mark the task's todo in_progress.

### 2. Work the steps
- The plan's steps are already in RED-GREEN order; follow them under test-driven-development.
- Watch a test fail before making it pass — a test that passes before implementation exists is a finding about the test.
- Every command has an `Expected:` line. Run it, read output, compare. Three outcomes:
  - **Matches** → next step.
  - **Code wrong** → systematic-debugging. Find the cause; never patch the symptom.
  - **Plan wrong** → rule the smallest change that satisfies the spec, ledger it as `Ruling:`, continue.
- Commit as the plan's commit steps say.

### 3. The completion contract
Before a task's ledger line, all true with evidence in-session:
- Every test the brief names existed and ran, and you read the output.
- The final test run passed.
- Every `Expected:` line compared against real output.
- Every deviation has a `Ruling:` line.

**REQUIRED SUB-SKILL:** verification-before-completion governs the claim.

### 4. Complete the task
- Run `scripts/task-done PLAN_FILE N BASE -- <test command>`. It runs tests, keeps output, and only if passing appends `Task N: complete` to the ledger.
- Mark the todo complete, take the next task.

## Final Review

- Generate the review package and dispatch a reviewer on the most capable available model (using requesting-code-review's code-reviewer.md), with the plan/spec paths, the plan's Review Focus section verbatim, and a pointer to the ledger's `Ruling:` lines.
- Without a subagent tool: self-review against the package as a separate pass, and note `Final review: self-review (no subagent tool)`.
- Sort findings before acting. Re-grade by effect (what a reasonable person gets if it ships), not by whether the spec named the input.
- **Critical/Important** → ONE fix pass, each fix TDD-verified (write test that reproduces it, watch fail, make pass, run suite).
- **Minor** → ledger as `deferred`, list in final message. Minors never become rulings.
- Do not dispatch a re-review of fixes.

## Finish

- Collect every `Ruling:` line into your final message under "Rulings I made", each with its cost if wrong.
- Collect every deferred minor under "Deferred minors".
- When the final review is clean and fixes committed, delete this plan's workspace directory.
- Use superpowers:finishing-a-development-branch.

## Common Rationalizations

| Excuse | Reality |
|--------|---------|
| "I remember what Task N says" | You remember a summary. Read the brief. |
| "Skip watching the test fail" | A test you never saw fail proves nothing. |
| "Run the full suite at the end instead" | Per-step runs show which step broke it. |
| "The plan is wrong, I'll just do the right thing" | Do the right thing and ledger the ruling. |
| "I'll write ledger lines later" | Compaction does not wait. One line per task. |
| "The change was trivial, tests should pass" | "Should" is not evidence. The command and output are. |
| "Skip the final review to save time" | One review is the floor, not the ceiling. |
| "The fix is obvious, no failing test needed" | The failing test proves the finding was real and is gone. |