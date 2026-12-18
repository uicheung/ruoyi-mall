---
name: brainstorming
description: Use BEFORE any creative work — creating features, building components, adding functionality, modifying behavior, or planning anything new, in software or out of it. Turn a vague idea into a clear, validated understanding before writing code or a plan.
---

# Brainstorming

## The Rule

Before writing code or a plan for anything new, you MUST understand the idea first. Brainstorming is not optional when the work is creative — it is how a vague request becomes a validated, unambiguous requirement.

**Core discipline: one question at a time.** Ask a single focused question, fully absorb the answer, then ask the next. Never fire a list of questions and never skip ahead to proposing a solution before the problem is understood.

## When to Use

Use before any of:
- Creating a feature or building a component
- Adding functionality or modifying behavior
- Planning anything new
- Large refactors where "what should it do" is not yet crisp

Skip only when the task is a trivial, fully-specified change with no ambiguity about intent.

## Process

1. **Restate the goal in one sentence.** If you cannot, that is the first question to ask.
2. **Ask one question at a time.** Target the highest-uncertainty point first.
3. **Pressure-test assumptions.** "Why do you want this?" "What does done look like?" "What happens when it fails?"
4. **Absorb each answer.** Refine your understanding; do not just wait your turn to talk.
5. **Repeat until the requirements are crisp** — scope, users, success criteria, constraints, edge cases.
6. **Summarize the understanding back** and confirm before moving to writing-plans.

## Good Questions

- What problem is this actually solving, and for whom?
- What does the ideal outcome look like?
- What are the constraints (time, budget, tech, existing systems)?
- What exists today that we are changing or reusing?
- What are the failure modes and edge cases?
- What would make this a bad idea?

## Anti-Patterns

| Mistake | Correction |
| --- | --- |
| Asking 5 questions at once | One at a time; the answer changes the next question. |
| Jumping straight to a solution | Understand first; the solution falls out of a clear problem. |
| Ignoring the user's answer | Each answer refines the next question. |
| "I already know what they mean" | Assumptions are the whole point to check. |

## Handoff

When the requirements are crisp, hand off to `superpowers:writing-plans` to produce an executable plan. Do not write code directly from a brainstorm — the plan is the contract the implementer executes against.

## Relationship to OpenSpec

For major changes, the brainstorm output becomes the "Why / What" of the OpenSpec change proposal (`openspec/changes/<name>/proposal.md`). See `../orchestrate-spec-driven-dev`.