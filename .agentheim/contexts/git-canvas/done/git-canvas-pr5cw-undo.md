---
id: git-canvas-pr5cw
title: Add Undo and Redo for user actions - in-memory stacks of canvas snapshots restored on Undo/Redo
status: done
type: feature
context: git-canvas
created: 2026-12-02
completed: 2026-12-02
depends_on: []
blocks: []
tags: [undo, redo, snapshot]
related_adrs: ["0010", "0002", "0004", "0006"]
related_research: []
prior_art: [git-canvas-k4v7d, git-canvas-r8kx4]
---

## Why
When a trainer runs a command on the wrong repository (or makes any other mistake), they want to take
the action back instead of rebuilding the graph by hand.

## What
Add **Undo** and **Redo** for user actions, per ADR 0010:

- One history for the whole canvas (not per repo). An entry holds the full canvas state: every repo's
  `RepoSnapshot` (remote links as indices), every repo's `PendingOperation` or none, each repo's
  `wasCleared`, the exact commit ID allocator value and the active repo.
- Two bounded in-memory stacks (undo, redo; 50 entries). No share links, nothing written to the URL.
- Undoable actions: all Git commands (incl. Continue/Abort, push/fetch/pull), `git gc`, `Clear graph`,
  add repository, clone, rename repository. An entry is created only when the canvas state actually
  changed. Not undoable: pan/zoom, switching the active repo, tab switches, showing/hiding lost commits,
  `Tidy layout`.
- Undo/Redo controls: an Undo and a Redo button in the control panel, plus keyboard shortcuts
  Ctrl+Z / Cmd+Z (Undo) and Ctrl+Shift+Z / Cmd+Shift+Z / Ctrl+Y (Redo).

## Acceptance criteria
- [x] ADR 0010 is summarized in the git-canvas README (ubiquitous language entry **Undo / Redo** and the
      key commands) with a pointer to ADR 0010.
- [x] The history logic (push, undo, redo, redo cleared by a new push, capacity 50 dropping the oldest,
      clear) is a pure class independent of Konva and DOM, covered by unit tests in `src/commonTest`
      that run with `sh gradlew jvmTest`.
- [x] Builder example: on the initial canvas, add commit `m2` in `my-repo`; Undo -> the canvas shows
      only `m1` with `main` and `HEAD`; Redo -> `m2` is back with `main` and `HEAD` on it.
- [x] Commit IDs: after adding `m2`, Undo, then adding a commit again, the new commit is `m2` (exact
      allocator reset, ADR 0010 Decision 5). The share-URL restore still uses the "at least" seeding.
- [x] One timeline: with `my-repo` and a clone, a commit in the clone followed by a push to `my-repo`
      is undone in two steps: the first Undo removes the pushed commit from `my-repo` and resets the
      clone's `origin/<branch>` label, the second Undo removes the commit from the clone.
- [x] Undo/Redo make the repo active that was active in the restored entry; the control panel's
      active-repo label, branch and tag selects match it.
- [x] Repo management is undoable: Undo of add repository and of clone removes the new region; Undo of
      rename restores the old name; Undo of `Clear graph` restores the cleared commits.
- [x] Pending conflicts: Undo while a merge or rebase is pending returns to the state before the merge
      or rebase (no badge, no rings, Continue/Abort hidden); Undo of Continue or Abort brings the
      pending state back (badge, rings, Continue/Abort shown) and Continue/Abort then work as before.
- [x] A refused or no-op action (e.g. merge "already up to date", an action refused while pending,
      a rename to the same name) creates no undo entry and does not clear the redo stack.
- [x] Any new undoable action after an Undo clears the redo stack (Redo button disabled).
- [x] Pan/zoom, switching the active repo, tab switches, showing/hiding lost commits and `Tidy layout`
      create no undo entries; Undo/Redo keep the current pan/zoom and lost-commits visibility.
- [x] The Undo button is disabled when the undo stack is empty, the Redo button when the redo stack is
      empty; both are disabled on startup and after a share-URL restore (both stacks cleared).
- [x] The keyboard shortcuts work on macOS (Cmd) and other platforms (Ctrl), and do nothing while the
      focus is in a text input, select or an open dialog (native text undo stays intact).
- [x] Action log: Undo and Redo each write one line, e.g. `undo -> <restored action>` /
      `redo -> <restored action>`; the restore itself writes no further lines.
- [x] The multi-repo restore is a single synchronous "restore whole canvas" function used by both
      Undo/Redo and the share-URL restore; after an Undo there are no orphan Konva layers (the stage
      holds the connector layer plus one layer per repo).
- [x] The manual (`src/docs/asciidoc/manual.adoc`) describes Undo/Redo, its shortcuts and what is not
      undoable.
- [x] Full verification build passes and the CLAUDE.md smoke test passes, with no new console errors.

## Notes
Refined on 2026-12-02 with the builder: one canvas-wide history, repo management undoable, `Tidy layout`
and lost-commits visibility not undoable, commit IDs reused after Undo. Decisions recorded in ADR 0010.

Implementation pointers (from the pre-refinement analysis):

- Building blocks: `MultiRepoSnapshot` / `RepoSnapshot` (`scenario/GraphSnapshot.kt`),
  `GitGraph.getSnapshot()` / `restoreFromSnapshot()` / `restorePending()`, `rebuildGraph()` and
  `restoreFromHash()` in `App.kt`. The save-as-link handler shows how to build a `MultiRepoSnapshot`
  with `remoteRepoIndex`.
- `restoreFromHash()` restores inside a promise callback and reuses `initialLayer` for the first repo;
  extract the synchronous "restore whole canvas" from it, destroying all current graphs first.
- Capture points: ~34 handlers via `doWhenButtonClicked` / `doWhenGuardedButtonClicked`, the canvas
  double-click checkout inside `GitGraph` (`checkoutByClick`), the interactive-rebase dialog callback
  and the add-repo dialog. Prefer one central before/after hook (state comparison decides whether an
  entry is pushed) over per-handler code.
- `CommitIdAllocator.seed()` only raises the value; add an exact setter for Undo/Redo.
- Growth re-layout runs deferred via `window.setTimeout` (`layoutResolutionPending`); make sure the
  "after" state of an action is taken in a way that a deferred re-layout does not create a second entry.
- Known trade-off (ADR 0010 Decision 7): a `Tidy layout` done after an action is reverted together
  with that action's Undo.

## Outcome
Undo/Redo per ADR 0010. Pure `history/UndoHistory.kt` (commonMain, 7 unit tests in `src/commonTest/kotlin/history/UndoHistoryTest.kt`, run by `sh gradlew jvmTest`). In `App.kt`: `CanvasState`, `captureState`, central `tracked(label)` hook (guarded buttons, push/fetch/pull, add repo, rename, clear, Continue/Abort, interactive rebase dialog, canvas double-click via `GitGraph.undoableAction`), single `restoreCanvas` shared with the share-URL restore, `stepHistory`, keyboard shortcuts. `CommitIdAllocator.reset` (exact), `PendingOperation` became a data class (state equality), Undo/Redo buttons in `index.html`, manual section and README entry added.

Exercised in headless Chrome (dev server on port 9191, stopped afterwards), observed via the console action log, button states, `#pendingControls` and the Konva canvas count: add commit/Undo/Redo, exact ID reuse (`m2` again after Undo), keyboard Ctrl+Z / Meta+Shift+Z / Ctrl+Y / Meta+Z, shortcuts ignored in a text input, clone + commit + push undone in two steps (push first), undo/redo of clone, add repo, rename, clear graph, active repo restored with the entry, no entry for a same-name rename and for tidy layout, pending conflict (undo of the merge, redo, undo of Abort brings the pending controls back, further action refused while pending), share-URL restore (buttons disabled, history empty, no orphan layers: 1 connector + one per repo). Not visually inspected: the drawn canvas pixels (graph content was judged from the action log, not screenshots); Cmd vs Ctrl was tested via synthetic modifier flags, not on real macOS key input.
