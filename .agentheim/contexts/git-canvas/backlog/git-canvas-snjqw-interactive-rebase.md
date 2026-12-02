---
id: git-canvas-snjqw
title: Add interactive rebase in place (rebase -i HEAD~n) - a plan dialog with pick/squash/fixup/drop and reordering, replayed onto the base commit
status: backlog
type: feature
context: git-canvas
created: 2026-11-25
completed:
depends_on: []
blocks: []
tags: [rebase, interactive-rebase, squash, merge-rebase-tab]
related_adrs: [0006, 0007]
related_research: []
prior_art: [git-canvas-nymhr, git-canvas-m7z8d, git-canvas-maf17]
---

## Why
Cleaning up history with `rebase -i` is a staple of Git training. On the graph, the trainer can
show how commits are combined, removed or reordered, and that the rewritten commits are new
copies while the originals become unreachable.

## What
Add an **in-place interactive rebase** `rebase -i HEAD~n` for the current branch (or detached
HEAD) of the active repo. Rebasing interactively *onto another branch* is out of scope.

**Starting it (Merge/Rebase tab):** a new section "Interactive rebase" with a number input `n`
(commits back from HEAD, min 1) and a button that opens the **plan dialog**. Refused with a
message (dialog does not open) when:
- `n` exceeds the number of commits on the first-parent chain below HEAD (the base `HEAD~n` must exist),
- the range `HEAD~n..HEAD` contains a merge commit (`Commit.mergedCommit != null`),
- the repo has a pending operation (existing guard, `doWhenGuardedButtonClicked`).

**Plan dialog:** a modal (Bulma, built with `textContent`/`classList` like `ConfirmationDialog`)
that lists the `n` commits **oldest first** (Git's todo order). Each row shows the commit id, an
action select `pick | squash | fixup | drop` (default `pick`) and up/down buttons to reorder.
Buttons `Start rebase` / `Cancel`. Validation before start: the first non-dropped row must not be
`squash`/`fixup` (Git's "cannot squash without a previous commit"), shown as an inline error.

**Replay semantics (onto the base `HEAD~n`):**
- Rows are applied in plan order. Leading rows that are `pick` and still in their original order
  are **kept as-is** (no copy, like Git's fast-forward over unchanged picks); from the first
  change on, every remaining picked commit is replayed as a copy `<id>*` (copy of a copy:
  `<id>**`, existing convention).
- `drop`: the commit is not replayed.
- `squash` / `fixup` (identical in the graph, since commits have no messages): the commit is
  folded into the previous resulting commit. The folded group becomes **one** commit with id
  `<first id>*(<range>)`. The range uses the squash-merge style: `(f1..f3)` when the folded
  commits are consecutive in the original history and in order, otherwise a comma list in plan
  order `(f1,f3)`. Example: pick f1, squash f2, fixup f3 → `f1*(f1..f3)`. The result is marked
  `conflicting` if any of its parts is.
- The branch label (or the detached HEAD) moves to the new tip; HEAD stays attached/detached as
  before. The original commits that are no longer reachable become lost commits (existing
  `calculateLostCommits` rendering). All dropped → branch moves to the base commit.
- An unchanged plan (all `pick`, original order) changes nothing and logs `Already up to date`
  style result (no copies).
- Layout: copies are drawn so the originals stay visible next to them, reusing the existing
  rebase layout helpers (new lane via `shiftCommitsToTheRight` or equivalent).

**Conflicts (ADR 0006):** the existing "marked commit on the upstream side" rule cannot fire in
place (no upstream commits). New rule for reordering: when two **marked** commits end up in a
different relative order than in the original history, the replay stops at the later one of the
two in plan order, using the existing step-wise rebasing state (`PendingKind.REBASE`,
`replayRebase`): badge `REBASING n/m - CONFLICT`, red rings on the stopped commit and the other
marked commit, Continue replays the stopped commit and runs to the next stop or the end, Abort
restores branch/HEAD to the original tip (replayed copies become lost). `PendingOperation` must
carry whatever the remaining plan needs (actions + order) so Continue and a growth re-layout
(`restorePending`) keep working.

**Action log:** one line, e.g. `[my-repo] rebase -i HEAD~3 (pick f1, squash f2, drop f3) -> main at f1*(f1..f2)`.

**Docs:** user manual section for interactive rebase; git-canvas README ubiquitous language
(new term "Interactive rebase / rebase plan", squash-in-rebase id format) and the command list.

## Acceptance criteria
- [ ] The Merge/Rebase tab has an "Interactive rebase" section with an `n` input and a button; clicking it opens a plan dialog listing `HEAD~n..HEAD` oldest first, each row with id, action select (pick/squash/fixup/drop) and up/down reorder buttons.
- [ ] Starting is refused with a message when `HEAD~n` does not exist, when the range contains a merge commit, or while a conflict is pending.
- [ ] The dialog rejects a plan whose first non-dropped row is squash/fixup; Cancel leaves the graph unchanged.
- [ ] Given main m1-m2-m3-m4 and plan `pick m2, squash m3, pick m4` (HEAD~3): main ends at `m4*` whose parent is `m2*(m2..m3)` whose parent is `m1`; m2, m3, m4 are shown as lost commits.
- [ ] Given the same history and plan `pick m2, drop m3, pick m4`: main ends at `m4*` with parent `m2` (unchanged leading pick is kept, not copied); m3, m4 are lost.
- [ ] Reordering `pick m4, pick m2, pick m3` produces copies `m4*`, `m2*`, `m3*` in that order on top of m1; a non-contiguous squash (`pick m2, pick m4, fixup m3`) yields id `m4*(m4,m3)`.
- [ ] An all-pick, unchanged plan creates no new commits; an all-drop plan moves the branch to `HEAD~n`.
- [ ] On a detached HEAD the rebase works the same and HEAD stays detached on the new tip.
- [ ] Reordering two marked commits stops with `REBASING n/m - CONFLICT` at the later one; Continue finishes the plan; Abort returns branch and HEAD to the original tip. A squash result containing a marked commit is marked.
- [ ] Each interactive rebase writes exactly one Action log line in the format above.
- [ ] Manual and git-canvas README describe interactive rebase, the plan actions and the squash id format.
- [ ] The plan dialog fits the control panel look and feel. [human-eye]
- [ ] `sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all` succeeds; smoke test per CLAUDE.md shows no new console errors.

## Notes
- Builder decisions (refine 2026-12-02): in-place `HEAD~n` only; actions pick/squash/fixup/drop
  (fixup kept for Git parity although identical to squash here; no `edit`/`reword`); squash id
  `<first>*(<range>)`; conflict = existing rule + reordering of two marked commits.
- Out of scope: `rebase -i <branch>`, `edit`, `reword`, `exec`, `--autosquash`, rebasing merge commits.
- Prior art: step-wise rebasing state and Continue/Abort (git-canvas-nymhr), squash range suffix
  `squashRangeSuffix` (git-canvas-m7z8d), revert (git-canvas-maf17) for a recent command +
  Action-log pattern.
- Snapshot format is unaffected (results are ordinary commits; pending state is not persisted).
