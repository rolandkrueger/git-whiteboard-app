---
id: git-canvas-k4v7d
title: Canonical re-layout - recompute a repo's commit positions from its commit graph after gc, clone, fetch, pull and push, and on a manual button, so equal graphs look equal in every repo
status: backlog
type: feature
context: git-canvas
created: 2026-12-02
completed:
depends_on: []
blocks: []
tags: [layout, swimlane, gc, remote]
related_adrs: [0001, 0004, 0005, 0009]
related_research: []
prior_art: [git-canvas-wcbec, git-canvas-001]
---

## Why
Commit positions (`swimlane`, `linePosition`) are assigned incrementally as operations happen and are never
recomputed. After history-rewriting or history-transferring operations the picture drifts away from what the
graph actually is, and two repos holding the same commits look different. In a training session that makes
the audience compare shapes instead of history.

Builder example (2026-12-02): `my-repo` (remote) holds `m1-m2-m3-m6-m7*` on `main` plus `x4-x5` on `test`.
Its clone `my-repo-clone` additionally holds the lost commit `m7` (in the lane of m3) after an amend/push
round trip, so `m6`/`m7*` sit in a second lane. After `git gc` removes `m7`, the clone keeps the old
positions: `m6` and `m7*` stay shifted to the right with a long curved edge from `m3`, and the
`main`/`origin/main`/`HEAD` labels end up overlapping next to `m6` instead of `m7*`. The clone should
instead look exactly like the remote.

## What
- A **canonical layout** of a repo is computed purely from its graph state (commits, parents, branches,
  tags, HEAD, lost-commit flags) by a deterministic rule set - same graph state, same picture, independent
  of the order the commits were created in. Two repos with the same commits and refs therefore render
  identically (shared commit ids already mean the same commit, ADR-0004).
- **Canonical re-layout** recomputes `swimlane` / `linePosition` for every commit of a repo and rebuilds
  the repo instantly, reusing the existing snapshot + restore rebuild of the growth re-layout
  (git-canvas-wcbec) - no animation.
- Triggered:
  - automatically after `git gc` in the affected repo,
  - automatically after `clone`, `fetch`, `pull` and `push` in every repo whose commits changed
    (push changes the remote, fetch/pull the local repo),
  - manually via a control-panel button (e.g. `Tidy layout`) for the active repo.
- After the re-layout the growth re-layout (region collision resolution) runs as usual.
- The rule set is fixed in ADR 0009 (rows: unique row per commit in topological order, tie-break by id
  number; lanes: `main` first, then ref groups by fork row with `origin/` stripped, then anonymous
  reachable chains, then lost commits). Implement it as a pure function (no Konva) over the graph state
  that returns `id -> (swimlane, linePosition)`.

## Acceptance criteria
- [ ] The layout rule set of ADR 0009 is summarized in the git-canvas README (Layout decisions) with a
      pointer to ADR 0009.
- [ ] The canonical layout is computed by a pure function over graph state (commits, parents, local and
      remote-tracking branches, tags, HEAD, lost flags), separate from Konva rendering.
- [ ] Rows: every commit has its own row, 0..n-1 without gaps, every parent below its children, ties
      broken by the first integer in the id, then `*` count, then id string (ADR 0009 Decision 2).
- [ ] Lanes: `main` (else `master`) owns lane 0; other ref groups follow by fork row, `origin/<x>` counts
      as `<x>`, local before remote-tracking; then anonymous reachable chains, then lost commits; lanes
      numbered without gaps (ADR 0009 Decision 3).
- [ ] Builder example: with `my-repo` (`m1-m2-m3-m6-m7*` on `main`, `x4-x5` on `test`) and
      `my-repo-clone` (same plus lost `m7`), after `git gc` in the clone and a `Tidy layout` in
      `my-repo`, every commit of the clone has the same `swimlane` and `linePosition` as the same commit
      in `my-repo` (compared via the Save-as-link snapshot).
- [ ] Two repos with identical commits and refs produce identical snapshot positions after a canonical
      re-layout, regardless of the operation order that built them.
- [ ] `git gc` re-lays out the affected repo; successful `clone` (new repo), `push` (remote), `fetch`
      and `pull` (local repo) re-lay out each repo whose commits changed. A refused operation (pending
      conflict, rejected push) and an operation that changed no commits (up-to-date push, empty fetch)
      do not.
- [ ] Commit, branch, merge, rebase, amend and the other ordinary operations keep the incremental
      layout (no canonical re-layout).
- [ ] A `Tidy layout` button in the control panel re-lays out the active repo; while the repo has a
      pending merge/rebase it is refused with `Resolve the conflict first: Continue or Abort`.
- [ ] After a re-layout, `globalCommitNumber` = max row + 1 and `globalSwimlaneCounter` = max lane + 1:
      a commit added afterwards lands above the canonical picture, not on an occupied position.
- [ ] Branch, remote-tracking, tag and HEAD labels sit next to their target commit after the re-layout.
- [ ] Restoring a Share URL does not apply the canonical layout; positions are taken from the link.
- [ ] Action log: the triggering command writes its one line, the re-layout itself is silent;
      `Tidy layout` writes one line `[<repo>] tidy layout -> ...`.
- [ ] Running `Tidy layout` twice in a row leaves every snapshot position unchanged.
- [ ] Full verification build passes and the CLAUDE.md smoke test passes, with no new console errors.
- [ ] The re-laid-out picture reads as a clean Git graph (no long detour edges, labels readable). [human-eye]

## Notes
- Builder decisions (2026-12-02 capture): canonical = computed from the DAG (not copied from the remote,
  not only gap closing); triggers = gc + clone/fetch/pull/push + manual button; transition = instant redraw.
- Builder decisions (2026-12-02 refinement), recorded in ADR 0009: unique row per commit (topological
  order, tie-break by id number, not topological depth); lane order `main` first, then fork row;
  `origin/` stripped when assigning lanes (otherwise a clone cannot match its remote); `Tidy layout`
  refused while pending; only the listed triggers re-lay out (not every operation); snapshots keep
  positions and link restores never re-lay out; lost commits are part of the layout, the visibility
  toggle does not re-lay out.
- Reuse the snapshot + restore rebuild of the growth re-layout (git-canvas-wcbec), including
  `restorePending` (the automatic triggers never fire while pending anyway).
- Label re-attachment after gc was fixed in git-canvas-w3n8h; the re-layout rebuild must keep labels
  attached the same way.
- Clone currently copies layout 1:1 (README "Clone"); with this task the new clone gets the canonical
  layout instead. Update the README entry accordingly.
