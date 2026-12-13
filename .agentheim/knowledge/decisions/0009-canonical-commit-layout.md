---
id: "0009"
title: Canonical commit layout computed from the commit graph
status: accepted
date: 2026-12-02
scope: git-canvas
amends: ["0001"]
related_tasks: [git-canvas-k4v7d]
related_research: []
---

# ADR 0009: Canonical commit layout computed from the commit graph

## Status

Accepted. Amends ADR 0001 (layout model inside a repo region). The region-level growth re-layout of
ADR 0001 / git-canvas-wcbec is unchanged and still runs after a canonical re-layout.

## Context

Commit positions (`swimlane` = lane, `linePosition` = row) are assigned incrementally as operations
happen (`globalCommitNumber++`, `globalSwimlaneCounter`, `shiftCommitsToTheRight`) and never
recomputed. After history-rewriting or history-transferring operations (gc, clone, fetch, pull,
push) the picture drifts: gaps stay where removed commits were, chains stay shifted right, and two
repos holding the same commits (same ids mean the same commit, ADR 0004) look different. In a
training session the audience then compares shapes instead of history.

## Decision

1. **Canonical layout.** A repo's canonical layout is a pure function of its graph state: commits,
   parents, local branches, remote-tracking branches, tags, HEAD and lost-commit flags. It does not
   depend on creation order, on previous positions or on the lost-commit visibility toggle.

2. **Rows (`linePosition`).** Every commit gets its own row, numbered from 0 with no gaps, in a
   topological order (every parent below all its children) built by repeatedly taking, among the
   commits whose parents are all placed, the one with the smallest sort key:
   - the first integer in the commit id (the app-wide allocator number, ADR 0004/0007; for
     `H<n>`, `<code><n>`, squash ids and copies alike),
   - then the number of `*` suffixes (a rebased copy sorts right after its original),
   - then the full id string.
   Because ids come from one app-wide allocator, this order is identical in every repo and stays
   close to creation order.

3. **Lanes (`swimlane`).** Lane owners are processed in a fixed order; each owner walks the
   first-parent chain from its tip and claims every not-yet-claimed commit until it meets a claimed
   one. Only owners that claim at least one commit get a lane; lanes are numbered from 0 with no gaps.
   Owner order:
   1. **Named refs.** Local branches and remote-tracking branches, grouped by name with `origin/`
      stripped (so `origin/test` in a clone counts like `test` in its remote). The group `main`
      (else `master`) comes first. The other groups follow in order of their *fork row* (the lowest
      row among the commits the group's refs would claim, computed in this same pass), ties broken
      by name. Within a group the local branch comes before the remote-tracking branch.
   2. **Anonymous reachable chains.** Commits reachable from tags, a detached HEAD or only through
      a merge's second parent. Repeatedly take the unclaimed reachable commit with the highest row and
      claim its first-parent chain; chains are then ordered by fork row.
   3. **Lost commits.** The same chain rule as 2 over the commits flagged lost in the reflog, after
      all reachable lanes.

4. **Triggers.** A canonical re-layout runs only:
   - after `git gc` in the affected repo,
   - after a successful `clone`, `fetch`, `pull` or `push` in every repo whose commits changed
     (the new clone; the remote after push; the local repo after fetch/pull),
   - on the control-panel button `Tidy layout` for the active repo.
   Ordinary operations (commit, branch, merge, rebase, amend, ...) keep the incremental layout, so
   trainers building a graph step by step see commits appear where they expect. A refused operation
   (pending conflict, rejected push, nothing fetched) does not re-layout.

5. **Mechanics.** The re-layout writes the computed positions into the repo's snapshot and rebuilds
   it with the existing snapshot + restore path of the growth re-layout (instant, no animation),
   then sets `globalCommitNumber` to max row + 1 and `globalSwimlaneCounter` to max lane + 1 so
   later incremental commits continue above and right of the canonical picture. Branch and HEAD
   lanes (`Branch.swimlane`, `head.swimlane`) follow their tip commit's lane. The growth re-layout
   then resolves region collisions as usual.

6. **Pending state.** `Tidy layout` is refused while the repo has a pending merge or rebase, with
   the usual `Resolve the conflict first: Continue or Abort`. The automatic triggers cannot fire
   while pending (those operations are refused already).

7. **Snapshots and Share URLs.** Snapshots keep storing positions. Restoring a link never applies
   the canonical layout, so older links render as they were saved.

8. **Action log.** The triggering command writes its one Action log line; the re-layout itself is
   silent. `Tidy layout` is a command and logs one line (`[<repo>] tidy layout -> ...`).

## Consequences

- Equal graph state renders identically in every repo; the builder's amend/push/gc example converges
  once both repos have been re-laid out.
- A repo whose graph did not change gets exactly the same positions again, so repeated triggers do
  not move commits.
- The canonical picture can differ from the incremental picture of the same graph; the switch is
  visible only at the listed triggers.
- The layout function is pure and independent of Konva, so it can live in its own file and be
  tested without rendering.
