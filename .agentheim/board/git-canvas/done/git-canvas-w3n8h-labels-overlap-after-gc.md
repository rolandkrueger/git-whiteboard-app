---
id: git-canvas-w3n8h
title: Fix overlapping branch, remote-tracking and HEAD labels after git gc - the labels of the HEAD commit end up stacked on top of each other next to the wrong commit
status: done
type: bug
context: git-canvas
created: 2026-12-02
completed: 2026-12-02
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
- [x] In the builder repro, after `git gc` every label (`main`, `origin/main`, `HEAD`) is attached to `m7*`
      with the same relative placement as before the gc (labels stacked without overlap, `origin/main`
      below `main`, `HEAD` pointing to `main`).
- [x] Labels of other commits (`test`, `origin/test` on `x5`) and any tags stay attached to their commits
      after `git gc`.
- [x] A detached HEAD on a commit that `realignCommits` moves stays attached to that commit after `git gc`.
- [x] `git gc` with no lost commits changes nothing visible.
- [x] Graph semantics are unchanged: same commits remain, `git gc` Action log line unchanged.
- [x] Full verification build passes; smoke test per CLAUDE.md shows no new console errors.

## Notes
- Builder repro URL (state before the gc; open it, make `my-repo-clone` active, run `git gc`):
  http://localhost:9090/#state=H4sIAAAAAAAAE-2XTY_aMBCG_8v0VhkVEgiQWxdtJaRqu9oeKw4mmQRLjo1sp80K8d8rO6EbCInYD3aRyi1xnJlnJqP3jTfwG5VmUkDoERBYmJnMMmbmMYQTAgrXUkP4a-Ou7miGEEL22LN3QKD4kSQaDYR9Ao-165TLJeVlpLs8W6KCcLxb_vmHZZwKnMlcGPvEIxC5rWUmFtscAyDAmcB7qZlxfH0CunrV3aypQuFARc45gQxVivH9wWoZeSa5VBDCp6_9yeD2GxBg-rvUZi4eMOEyhTChXKPdLhLOIsPEbm1LdkheA2nQilQWcHYkv4HkdSB574BUDBtIfh1psI_kn4p060-D6ehlSKMG0rAdyRVwbqQsaCCNOj7cyV16zSyNPzeYgg6m4IxMCwJLRUW0wrokUCbgAMhQlWJNsqoq2gj0Siozk7FTMfhXukFt4GAiGpHdFLVNQD2wActvaGrZFwRWSGMIN1XEG1fXvFZQjIZGK4yfctk2bq34ZtLgzVMjFpa4KcS9iEuBdTnuDft1RZ4Go-OaPGnV5OFVk_8fTfYvT5P9D9Dk8TtrslH5s11iT5G9y3CJcYe_f7xLHNPybpfI19oopBmEIBVLmfiyC3qiffjPtY9mxl3MWsbibX3lAddyLmIs3GQ3vGYDojKZMtrRHtoWVNsq4GN1bzt9q-fVnWvfuCZei3EF18PE1biuh4mLO0y84sc9eANFvih9DE6Xx8X2L8vH0J6IEQAA
- The canonical re-layout (git-canvas-k4v7d) will later replace the gc realignment; keep this fix narrow.

## Outcome
Root cause: `realignCommits` re-rendered commits (new circles) but re-attached only the current branch, so the
other ref labels (`origin/main`, tags, other branches, detached HEAD) stayed at the old circle positions and the
current branch label was attached a second time, corrupting the stacking offset. Fix: `realignCommits` now calls
`repositionBranches` on every remaining commit, which re-attaches all refs in their original order (the extra
current-branch re-attach was removed). Change in `src/jsMain/kotlin/graph/GitGraph.kt`.

Verified at runtime in headless Chrome on the built bundle with the builder repro: after gc `*main*`, `origin/main`
and `HEAD` sit at exactly the pre-gc positions next to `m7*` (main above origin/main), `test`/`origin/test` on `x5`
unchanged, no destroyed-shape warnings, no console errors; a second gc with nothing lost changes nothing. A detached
HEAD/tag scenario also stays attached after gc.
