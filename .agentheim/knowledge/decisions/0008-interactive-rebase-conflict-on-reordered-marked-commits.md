---
id: "0008"
title: Interactive rebase conflicts when marked commits are reordered
status: accepted
date: 2026-12-02
scope: git-canvas
amends: ["0006"]
related_tasks: [git-canvas-snjqw]
related_research: []
---

# ADR 0008: Interactive rebase conflicts when marked commits are reordered

## Status

Accepted. Amends ADR 0006 (conflict rule) for the in-place interactive rebase.

## Context

ADR 0006 Decision 2 states that two lines of history conflict "exactly when", counted from their
merge base, each side contains a marked commit. An in-place `rebase -i HEAD~n` has no second line of
history: there are no upstream commits, only one line whose commits are rewritten. Applied literally,
the rule can never fire, so the trainer could not demonstrate the most common way a `rebase -i`
goes wrong in practice: reordering dependent changes. The trainer still wants to show the rebase
stopping in the middle, without file contents (ADR 0006).

## Decision

1. **Reorder rule.** During an interactive rebase, reordering two marked commits so that their
   relative order differs from the original history conflicts. The replay stops at the one that comes
   later in plan order, i.e. at a marked commit that is replayed after a marked commit that was
   originally later in history (`RebasePlan.conflictAt` compares against everything replayed before
   it). The check covers every commit inside a squash/fixup group, so a stop can happen inside a group, and also
   before anything has been replayed (e.g. `pick m3, squash m2`, both marked, stops at
   `REBASING 1/2` with HEAD still on the base commit).
2. **Existing pending state.** The stop reuses the REBASE pending state from ADR 0006: badge
   `REBASING n/m - CONFLICT` (n = 1-based group index), red rings on the stopped commit and the other
   marked commit, `Continue` / `Abort` on the Merge/Rebase tab. `Continue` replays the stopped group
   and runs to the next stop or finishes; `Abort` returns branch and HEAD to the original tip.
3. **State carried.** `PendingOperation` carries `rebaseGroups` (the plan's replay groups) and
   `rebaseOrder` (the original order) so that Continue and a growth re-layout can resume the plan.
4. **Squash result.** A squash/fixup result that contains a marked commit is itself marked.
5. The rule for merges, pulls and rebases onto another branch (ADR 0006) is unchanged.

## Alternatives considered

- **No conflict in place at all.** Simplest, but the trainer could never show an interactive rebase
  stopping with part of the commits replayed. Rejected.
- **Conflict on any squash/fixup of marked commits.** Squashing adjacent changes does not conflict in
  Git; it would teach the wrong thing and would fire on ordinary cleanups. Rejected.
- **Conflict whenever the plan contains two marked commits.** Too coarse; an unchanged order should
  replay cleanly. Rejected.

## Consequences

- ADR 0006's "exactly when" wording holds for combining two lines of history only; interactive
  rebase has its own trigger.
- Reordering marked commits is the single way to provoke a stop in place; plans without such a
  reorder replay in one shot.
- The pending rebase state now carries plan data (groups, order) besides the ids it already had.
