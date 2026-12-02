---
id: "0010"
title: Undo and Redo via an in-memory history of whole-canvas snapshots
status: accepted
date: 2026-12-02
scope: git-canvas
amends: ["0004"]
related_tasks: [git-canvas-1dlhv]
related_research: []
---

# ADR 0010: Undo and Redo via an in-memory history of whole-canvas snapshots

## Status

Accepted. Amends ADR 0004 (the shared commit ID allocator gets an exact reset for Undo/Redo; the
share-URL restore keeps its "at least" seeding).

## Context

Trainers sometimes run a command on the wrong repo or make another mistake, and then have to rebuild
the graph by hand. The app already has a complete, id-based picture of the canvas
(`MultiRepoSnapshot`, ADR 0002) and rebuilds graphs from snapshots routinely (growth re-layout,
canonical re-layout, share-URL restore).

The first idea was to save a share link after every action and restore it on Undo. That path is
async (gzip + base64 via `CompressionStream`), the app reads the URL hash only at startup, every
action would add a browser history entry, and a pending conflict cannot be saved as a link.

## Decision

1. **In-memory history, not links.** Undo/Redo keep two bounded stacks (undo, redo; 50 entries) of
   history entries in memory. Nothing is serialized, compressed or written to the URL.
2. **One timeline for the whole canvas.** There is a single history across all repos. An entry holds
   the full canvas state: every repo's `RepoSnapshot` (with remote links as indices), every repo's
   `PendingOperation` (or none), each repo's `wasCleared`, the exact commit ID allocator value and
   the active repo. Push, fetch, pull and clone change two repos at once; a whole-canvas entry keeps
   both consistent, so the same commit ID still means the same commit in every repo (ADR 0004).
3. **What is an undoable action.** Every user action that changes graph or repo state: all Git
   commands (including Continue/Abort of a pending merge/rebase and push/fetch/pull), `git gc`,
   `Clear graph`, add repository, clone, rename repository. An action creates an entry only if the
   canvas state actually changed; refused and no-op actions do not. Not undoable and not recorded:
   pan/zoom, switching the active repo, tab switches, showing/hiding lost commits, `Tidy layout`.
   Automatic re-layouts (growth, canonical after gc/clone/push/fetch/pull) belong to the action that
   triggered them.
4. **Undo/Redo semantics.** Undo pushes the current state onto the redo stack and restores the top
   undo entry; Redo is the mirror image. Any new undoable action clears the redo stack. Undo/Redo
   activate the repo that was active in the restored entry. Restoring from a share URL clears both
   stacks. View state that is not undoable (pan/zoom, lost-commits visibility) is kept as it is.
5. **Exact commit ID reset.** Undo/Redo set the allocator to exactly the stored value, so undoing
   commit `m4` lets the next commit be `m4` again. The share-URL restore keeps `seed` (at least).
6. **Pending conflicts are undoable.** Undo is allowed while a repo is pending; undoing the merge or
   rebase that stopped on a conflict returns to the state before it, and undoing Continue/Abort
   brings the pending state back (restored via `restorePending`).
7. **Positions are part of the state.** Undo restores saved positions as they were. A `Tidy layout`
   done after an action is therefore reverted together with that action's Undo; this is accepted.

## Consequences

- One synchronous "restore whole canvas" path replaces the inline multi-repo restore inside the
  share-URL promise callback; both use it.
- Capturing must be centralized (a before/after hook around actions) instead of sprinkled across
  ~34 button handlers, the canvas double-click checkout and the interactive-rebase dialog.
- Memory use is small (at most 3 repos, 50 entries of plain data objects).
