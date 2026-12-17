---
name: dispatching-parallel-agents
description: Use when facing 2+ independent tasks that can be worked on without shared state or sequential dependencies. Analyze the work, split it into parallel units, dispatch subagents concurrently, and independently verify each result before integrating.
---

# Dispatching Parallel Agents

## The Rule

When a piece of work decomposes into independent parts, run them concurrently instead of sequentially. But `dispatch in parallel` is only safe when the parts truly do not share state and do not depend on each other. Analyze dependencies first; dispatch second.

## When to Use

- 2+ tasks with no shared mutable state and no ordering requirement.
- A plan whose tasks are mostly independent (the same precondition as subagent-driven-development).
- Independent research, independent modules, independent frontend + backend work cut so each owns its files.

Do NOT use when:
- Tasks mutate the same files or shared state → serialize them, or assign clear file ownership first.
- One task's output is another's input → run sequentially.

## Process

1. **Read the plan/tasks.** Ident the dependency graph: what blocks what, what shares what.
2. **Determine parallelism.** Tasks that share nothing are parallel candidates; tasks that touch the same files must have explicit ownership (see `../superpowers/parallel-task-scheduling` for file-ownership discipline, and the Cao-Wei `engineering/file-ownership.md`).
3. **Write a self-contained brief per subagent.** Each brief carries: the goal, the exact inputs, the exact outputs, the file scope it may touch, and the acceptance criteria. A subagent knows nothing about your session — the brief must stand alone.
4. **Dispatch concurrently.** Launch all parallel subagents in the same turn.
5. **Do not trust self-reports.** After each subagent returns, independently verify its output against the brief (build, tests, diff, file scope).
6. **Integrate.** Merge results; resolve any conflicts the independent work surfaced.
7. **Review the integration as a whole** — parallel parts that each pass still need a cross-part check.

## Brief Template

```text
Goal: <one sentence>
Read first: <files/docs the subagent must read for context>
Inputs: <exact inputs available>
Task: <what to do>
File scope: <files it MAY modify; everything else is off-limits>
Output: <exact deliverables and where to put them>
Acceptance: <how its result will be verified>
Constraints: <style, tech, do-not-touch lists>
```

## Anti-Patterns

| Mistake | Correction |
| --- | --- |
| Parallelizing tasks that share files | Assign ownership or serialize. |
| Vague briefs | A subagent cannot ask you; the brief must be self-contained. |
| Trusting the subagent's "done" | Independently verify against acceptance. |
| Skipping the integration review | Parallel parts need a cross-part check. |
| Dispatching what could be one task | Parallelism has overhead; only split real independent units. |

## Relationship to Cao-Wei Organization

This is the base skill. In the Cao-Wei team, 徐晃 (Tech Lead) owns parallel scheduling: he reads the task breakdown from 张辽, assigns file ownership, and dispatches 许褚/典韦/夏侯惇/张郃 accordingly. See `../../skills/parallel-task-scheduling` for the Cao-Wei-specific file-ownership discipline.