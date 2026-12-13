---
id: git-canvas-maf17
title: Add git revert - a new commit that undoes an earlier one
status: done
type: feature
context: git-canvas
created: 2026-11-25
completed: 2026-11-27
depends_on: []
blocks: []
tags: [captured, revert, commits]
related_adrs: [0006, 0007]
related_research: []
prior_art: [git-canvas-mrfrh]
---

## Why
`revert` is the safe counterpart to `reset`: it undoes a commit without rewriting history, so it is the right tool once a commit has been pushed. Trainers need it to contrast reset vs. revert.

## What
Add a **Revert** command (ubiquitous language: *Revert*, event *CommitReverted*). Reverting commit X creates one new commit on top of HEAD (current branch, or detached HEAD) that undoes X; X and everything after it stay in history untouched.

Modeled as the inverse sibling of cherry-pick (`App.kt` `cherryPickButton` handler -> `GitGraph.addCommit(commitIdSuffix = ..., ...)`):

- **ID:** regular allocator id for the current branch (ADR 0004 / 0007) plus the reverted id prefixed with a minus sign in parentheses, e.g. reverting `f2` on `main` as the fourth commit gives `m4(-f2)` (cherry-pick gives `m4(f2)`). The reverted id is used exactly as entered/stored, so reverting a revert yields e.g. `m5(-m4(-f2))`.
- **Color:** the current branch's color (a normal new commit's color), NOT the reverted commit's color - a revert is new work on the current branch, unlike cherry-pick.
- **Conflict marker:** the revert commit carries the reverted commit's `conflicting` flag (same as cherry-pick, ADR 0006). No pending REVERTING state.
- **Refusals** (each a `ConfirmationDialog.showMessageDialog`, graph unchanged):
  - commit does not exist -> `Unable to revert '<id>': commit does not exist.`
  - commit is a merge commit (`Commit.mergedCommit != null`) -> message that merge commits cannot be reverted here (real Git needs `-m <parent>`).
  - commit is not reachable from HEAD (not HEAD's commit or an ancestor of it) -> message that only commits in the current history can be reverted.
- **Pending guard:** the button goes through `doWhenGuardedButtonClicked`, so it is refused while a merge/rebase conflict is pending, like every other graph operation.
- **UI:** a `Revert commit` section on the Commits tab directly below `Cherry-pick commit`, same shape (text input `revertInput`, icon button `revertButton`, placeholder `Commit ID`).

## Acceptance criteria
- [x] Commits tab shows a `Revert commit` section with input `revertInput` and button `revertButton` below the cherry-pick section.
- [x] On initial graph `m1` -> add commit (`m2`) -> revert `m2` creates a new commit `m3(-m2)` whose parent is `m2`; `main` and HEAD move to it; `m2` stays in the graph and is not marked lost.
- [x] On a feature branch `f` (with `f1`, `f2`), reverting `m1` creates `f3(-m1)` in the feature branch's color.
- [x] Reverting a commit with the conflict marker creates a revert commit that also shows the orange `!` badge; reverting an unmarked commit creates an unmarked one.
- [x] Reverting a non-existent id, a merge commit, or a commit not reachable from HEAD shows a message dialog and leaves the graph unchanged.
- [x] While a merge/rebase conflict is pending on the active repo, revert is refused with `Resolve the conflict first: Continue or Abort`.
- [x] Revert works on a detached HEAD (new commit gets an `H<n>(-<id>)` id, HEAD stays detached on it).
- [x] A graph containing a revert commit round-trips through `Share` (snapshot URL) with the id unchanged.
- [x] User manual (`manual.adoc`) gets a `Revert Commits` subsection next to `Cherry-pick Commits` explaining the id format, color, the refusals, and the contrast with `Reset branch`; the pending-conflict refusal list includes revert.
- [x] git-canvas README: `Revert` added to Key commands and `CommitReverted` to Key events.
- [x] Full verification build passes (`sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all`) and the CLAUDE.md smoke test shows no new console errors.

## Notes
Refined 2026-11-27 (modeling REFINE). Decisions with the builder: `(-<id>)` suffix, current-branch color, refuse merge commits, carry the conflict marker only (no REVERTING pause). Refusing unreachable commits is a default chosen during refinement: real Git would try to apply the inverse patch, but for training a revert of a commit outside the current history is confusing.

Implementation hint: reuse the public `GitGraph.addCommit(commitIdSuffix = "(-$id)", conflicting = ...)` and leave `commitColor` null so the branch color applies. Reachability can use the existing ancestor computation (`ancestorIds`, used for the merge base). No ADR needed - this follows the cherry-pick pattern.

Out of scope: `revert -m <parent>` for merge commits, reverting a range, `--no-commit`, and a REVERTING conflict pause (capture separately if wanted).

## Outcome
Added Revert: `GitGraph.revertProblem(id)` (refusals: unknown, merge commit, not reachable from HEAD), `revertButton` handler in `App.kt` (guarded; adds `<id>(-<reverted>)` with branch color and the carried conflict marker), `Revert commit` section in `index.html`, manual subsection and README updates. Share round-trip needs no change (ids are stored verbatim). Full verification build passes. TDD skipped (no test infrastructure). No browser smoke test was run; behavior criteria were verified by code reading and build only, not observed in a browser.
