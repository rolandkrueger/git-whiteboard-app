---
id: git-canvas-w3n8h
title: Fix overlapping branch, remote-tracking and HEAD labels after git gc - the labels of the HEAD commit end up stacked on top of each other next to the wrong commit
status: todo
type: bug
context: git-canvas
created: 2026-12-02
completed:
depends_on: []
blocks: []
tags: [gc, label, layout, remote]
related_adrs: [0005]
related_research: []
prior_art: []
---

## Why
After `git gc` the ref labels of the checked-out commit are drawn on top of each other and away from their
commit, so the audience can no longer read which refs point where. Spun off from git-canvas-k4v7d
(canonical re-layout): this is a rendering bug of the existing gc path and must be fixed independently of
any re-layout.

## What
Builder repro (2026-12-02), repo `my-repo-clone` (clone of `my-repo`):
- History `m1-m2-m3`, then `m6-m7*` on `main` (in a second lane), lost commit `m7` (child of `m3`, in the
  lane of `m3`, shown grey), branch `test` with `x4-x5`.
- `m7*` carries `*main*` + `HEAD` and the remote-tracking label `origin/main`.
- Run `git gc`: `m7` is removed. Afterwards `*main*`, `origin/main` and `HEAD` are drawn stacked and
  overlapping between `m7*` and `m6` (roughly at `m6`'s height); `origin/main` is hidden under `*main*`.
  Expected: the labels sit next to `m7*` exactly as before the gc, `origin/main` below `main`.

Starting point: `GitGraph.runGarbageCollection()` / `realignCommits()` (`src/jsMain/kotlin/graph/GitGraph.kt`).
`realignCommits` re-renders commits whose lane changes but re-attaches only `currentBranch()`; other
branches, remote-tracking branches (`RemoteBranch`), tags and HEAD are not re-attached, and the stacking
offset of several labels on one commit is not recomputed.

## Acceptance criteria
- [ ] In the builder repro, after `git gc` every label (`main`, `origin/main`, `HEAD`) is attached to `m7*`
      with the same relative placement as before the gc (labels stacked without overlap, `origin/main`
      below `main`, `HEAD` pointing to `main`).
- [ ] Labels of other commits (`test`, `origin/test` on `x5`) and any tags stay attached to their commits
      after `git gc`.
- [ ] A detached HEAD on a commit that `realignCommits` moves stays attached to that commit after `git gc`.
- [ ] `git gc` with no lost commits changes nothing visible.
- [ ] Graph semantics are unchanged: same commits remain, `git gc` Action log line unchanged.
- [ ] Full verification build passes; smoke test per CLAUDE.md shows no new console errors.

## Notes
- If reproducing by hand: clone `my-repo`, commit `m7` on `main` in the remote... the quickest route is
  any state where the HEAD commit carries a local branch plus its `origin/` label and a lost commit exists
  whose removal makes `realignCommits` touch the HEAD chain; build it, then save it as link for the
  verifier.
- The canonical re-layout (git-canvas-k4v7d) will later replace the gc realignment; keep this fix narrow.
