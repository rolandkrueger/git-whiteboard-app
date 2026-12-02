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
related_adrs: [0001, 0005]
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

## Acceptance criteria
- [ ] The layout rule set is written down (README / ADR): lane assignment for branches and lost commits,
      vertical ordering, and how ties are broken.
- [ ] Builder example: after `git gc` in `my-repo-clone`, every commit of the clone has the same
      `swimlane` and `linePosition` as the same commit in `my-repo` (comparable via the Save-as-link snapshot).
- [ ] Two repos with identical commits and refs produce identical snapshot positions after a canonical
      re-layout, regardless of the operation order that built them.
- [ ] Clone, fetch, pull and push trigger the re-layout in each repo whose commits changed; a refused
      operation (pending conflict, rejected push) does not.
- [ ] A control-panel button re-layouts the active repo; it is refused like other operations while the
      repo has a pending merge/rebase (or carries the pending state over - decide in refinement).
- [ ] Branch, remote-tracking, tag and HEAD labels sit next to their target commit after the re-layout -
      no overlapping labels as in the builder example.
- [ ] A canonical re-layout writes one Action log line per command, re-layout itself stays silent
      (consistent with the growth re-layout).
- [ ] The re-layout is visually stable: no commits jumping around when nothing changed. [human-eye]

## Notes
- Builder decisions (2026-12-02 capture): canonical = computed from the DAG (not copied from the remote,
  not only gap closing); triggers = gc + clone/fetch/pull/push + manual button; transition = instant redraw.
- Open for refinement:
  - The actual layout algorithm: which branch owns the first lane (`main`? the branch the root commit was
    created on?), lane order for other branches, whether a lane is per branch or per chain, where lost
    (reflog-only) commits go while still shown, whether `linePosition` is topological depth or a
    global creation slot (`globalCommitNumber` is the current vertical slot source).
  - Should every operation re-layout (always canonical), or only the listed triggers? Re-laying out on
    every commit would change how trainers build graphs step by step.
  - Interaction with snapshots/Share URLs: snapshots keep storing positions; restoring a link must not
    silently re-layout older links.
  - Interaction with the pending state (`restorePending`) and lost-commit visibility toggle.
  - Likely deserves an ADR (amends ADR-0001's layout model).
- The overlapping-labels symptom in the example may be a separate label-placement bug after gc; check it
  during refinement and split it out if it reproduces without any re-layout.
