---
id: git-canvas-1dlhv
title: Add Undo and Redo for user actions - in-memory stacks of canvas snapshots restored on Undo/Redo
status: backlog
type: feature
context: git-canvas
created: 2026-12-02
completed:
depends_on: []
blocks: []
tags: [captured]
related_adrs: []
related_research: []
prior_art: []
---

## Why
When a trainer runs a command on the wrong repository (or makes any other mistake), they want to take
the action back instead of rebuilding the graph by hand.

## What
Add an Undo command (button + Ctrl+Z) and a Redo command (button + Ctrl+Shift+Z / Ctrl+Y). Before each
user action the full canvas state is remembered; after the action it is pushed onto an undo stack if the
state actually changed. Undo pushes the current state onto a redo stack and restores the top undo entry;
Redo does the reverse. Any new action after an Undo clears the redo stack. Both buttons are disabled when
their stack is empty.

The user's initial idea was to save the graph as a share link after every action. A pre-capture analysis
recommends an **in-memory stack of `MultiRepoSnapshot` objects** instead (bounded, e.g. 50 entries):
the link path is async (gzip + base64), the app reads the URL hash only at startup, every action would
create a browser history entry, and a pending conflict cannot be saved as a link.

## Acceptance criteria
- [ ] To be defined during refinement.

## Notes
Captured via `quick-capture` on 2026-12-02 - raw, unrefined. Needs a `modeling` refine pass before
it can be promoted.

Findings from the pre-capture analysis (to verify during refinement):

- Reusable building blocks: `MultiRepoSnapshot` / `RepoSnapshot` (`scenario/GraphSnapshot.kt`),
  `GitGraph.getSnapshot()` / `restoreFromSnapshot()`, `rebuildGraph()` and `restoreFromHash()` in `App.kt`.
- Gaps the undo entry must cover beyond the snapshot:
  1. Pending conflict: `PendingOperation` is not in the snapshot; it is id-based and `restorePending()`
     exists, so store it per repo in the undo entry (undoing out of a merge/rebase conflict is a key case).
  2. App/view state: active repo, `wasCleared`, lost-commits visibility, repo identity / remote links.
  3. Commit IDs: `CommitIdAllocator.seed()` only guarantees a minimum; undoing commit `m4` should let the
     next commit be `m4` again, so the allocator needs an exact reset.
  4. Restore path: the multi-repo restore in `restoreFromHash()` is inside a promise callback and reuses
     the initial layer; extract a synchronous "restore all" that destroys and rebuilds all graphs
     (the share-link restore can use it too).
  5. Capture points: ~34 button handlers in `App.kt`, canvas double-click checkout inside `GitGraph`,
     and the interactive-rebase dialog. Prefer one central before/after hook; refused or no-op actions
     should not create undo entries.
  6. Clear both undo and redo history after restoring from a share URL. Pan/zoom is not undoable.
- Rough effort: 150-250 lines, mostly `App.kt`, plus allocator, `index.html` and a manual paragraph.
  Medium risk because of the closure-heavy state in `App.kt`.
