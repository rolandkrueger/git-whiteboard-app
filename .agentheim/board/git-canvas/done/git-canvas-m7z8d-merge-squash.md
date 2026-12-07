---
id: git-canvas-m7z8d
title: Add merge --squash - a single commit without a second parent
status: done
type: feature
context: git-canvas
created: 2026-11-25
completed: 2026-12-01
depends_on: []
blocks: []
tags: [merge, squash]
related_adrs: [0004, 0006, 0007]
related_research: []
prior_art: [git-canvas-maf17, git-canvas-c35ww]
---

## Why
Squash merges are common in PR workflows; in the graph the difference to a real merge (no second parent edge) is directly visible.

## What
Add a **Squash merge** (ubiquitous language: *Squash merge*, event *BranchSquashMerged*). Squash-merging source branch S into the current branch creates **one new ordinary commit** on top of the current branch that stands for all of S's changes. It has only one parent (no second parent edge, no `mergedCommit`); S and its commits stay untouched and S is not considered merged (a later normal merge of S still has something to merge).

Modeling decisions (builder-confirmed 2026-12-01):

- **UI:** a checkbox `Squash merge (--squash)` (`squashCheckbox`) on the Merge/Rebase tab next to `No fast-forward merge`. The two checkboxes are mutually exclusive: checking one unchecks the other. The existing merge dropdown + `mergeBranchButton` performs the squash when the checkbox is set.
- **Commit immediately:** one click creates the squash commit. Real Git only stages the changes on `--squash` and needs a separate `git commit`; the app collapses both steps (explained in the manual).
- **Squashed set:** the commits reachable from S's tip but not from the current branch's commit (same `ancestorIds` difference the merge conflict check uses).
- **Commit ID:** the regular allocator id for the current branch (ADR 0004 / 0007) plus the squashed range in parentheses, in the style of cherry-pick `m4(f2)` and revert `m4(-f2)`: `m4(f1..f3)` where `f1` is the oldest and `f3` the newest (S's tip) commit of the squashed set; a single squashed commit gives `m4(f1)`. Ids are used exactly as stored.
- **Color:** the current branch's color (new work on the current branch, like revert).
- **Fast-forward possible:** still creates a squash commit (Git behaves the same way); `No fast-forward` is irrelevant for squash.
- **Nothing to merge:** S is the current branch or already contained in it -> same behavior and message as a normal merge with nothing to merge (`Already up to date`).
- **Conflict (ADR 0006):** same rule as a non-fast-forward merge - both sides carry a marked commit since the merge base -> MERGE pending state (`MERGING - CONFLICT` badge, rings, Continue / Abort). `PendingOperation` records that it is a squash; `Continue` creates the (unmarked) squash commit instead of a merge commit, `Abort` leaves the graph unchanged.
- **Conflict marker without conflict:** the squash commit carries the conflict marker if any commit of the squashed set is marked (it contains that change, like cherry-pick carries the marker). After a resolved conflict (Continue) it is unmarked, like a merge commit.
- **Detached HEAD / remote-tracking refs / pending guard:** same rules as the normal merge (merge button already goes through `doWhenGuardedButtonClicked`). Pull is not affected - it never squashes.

## Acceptance criteria
- [x] Merge/Rebase tab shows a `Squash merge (--squash)` checkbox (`squashCheckbox`) next to `No fast-forward merge`; checking either one unchecks the other.
- [x] Graph `m1` -> branch `feature` with `f1`, `f2`, `f3` -> checkout `main` -> squash merge `feature` creates `m2(f1..f3)` with `m1` as its only parent, in `main`'s color; `main` and HEAD move to it; no second parent edge is drawn; `feature` still points to `f3`.
- [x] Squash-merging a branch with a single new commit `f1` creates an id `m<n>(f1)`.
- [x] When a fast-forward would be possible, squash still creates a new commit instead of moving the branch.
- [x] Squash-merging a branch that is already contained in the current branch changes nothing and gives the same feedback as a normal merge with nothing to merge.
- [x] After a squash merge, a normal merge of the same source branch still creates a merge commit (the source is not considered merged).
- [x] If both sides carry a marked commit since the merge base, squash enters the `MERGING - CONFLICT` pending state; `Continue` creates the unmarked squash commit (single parent, range id), `Abort` leaves the graph unchanged.
- [x] Without a conflict, the squash commit shows the orange `!` badge iff at least one squashed commit is marked.
- [x] A graph containing a squash commit round-trips through `Share` (snapshot URL) with the id unchanged.
- [x] User manual (`manual.adoc`): a squash merge paragraph in the merge section explaining the checkbox, id format, single parent, the source branch not being marked merged, and that real Git needs a separate `git commit`.
- [x] git-canvas README: `Squash merge` added to Key commands and `BranchSquashMerged` to Key events.
- [x] Full verification build passes (`sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all`) and the CLAUDE.md smoke test shows no new console errors.

## Notes
Captured via `quick-capture` on 2026-11-25; refined 2026-12-01 with the builder (UI checkbox, range id, commit immediately).

Pointers: `GitGraph.merge(noFF, targetBranchId)` (`graph/GitGraph.kt`), `continuePending` MERGE branch, `PendingOperation` (`graph/PendingOperation.kt`), merge button handler in `App.kt` (`mergeBranchButton`, `noFFCheckbox`). The revert task git-canvas-maf17 is the closest prior art for id suffix / color / marker handling.

## Outcome
Added a `Squash merge (--squash)` checkbox (mutually exclusive with `No fast-forward merge`); `GitGraph.merge(noFF, target, squash)` creates one single-parent commit with id `m<n>(oldest..newest)` / `m<n>(f1)`, carrying the marker iff a squashed commit is marked. Conflicts use the MERGE pending state with `PendingOperation.squashSuffix`; Continue creates the unmarked squash commit. Action log line: `git merge --squash <branch>`. Verified at runtime in headless Chrome (ids, no-op, conflict continue/abort, marker, share-URL reload). Files: `graph/GitGraph.kt`, `graph/PendingOperation.kt`, `App.kt`, `ui/UiControl.kt`, `index.html`, `manual.adoc`, BC README.
