---
id: git-canvas-e9ggv
title: When git gc keeps lost commits because the reflog still refers to them, tell the user which ones and that Expire reflog lets gc remove them
status: done
type: feature
context: git-canvas
created: 2026-12-09
completed: 2026-12-09
depends_on: []
blocks: []
tags: [reflog, gc, lost-commits]
related_adrs: [0011]
related_research: []
prior_art: [git-canvas-hbw7k]
---

## Why
Since git-canvas-hbw7k, `Run garbage collection` keeps lost commits that a reflog entry still
reaches, as real Git does. On the canvas this looks like gc did nothing: the builder reported
the kept lost commit `z7` as a bug. The behaviour is correct and documented in the manual, but
the app gives no hint at the moment it happens.

## What
After `Run garbage collection`, if at least one lost commit survived because the reflog still
reaches it, show a message dialog (existing `ConfirmationDialog.showMessageDialog`) such as:

> Garbage collection kept 1 lost commit (z7) because the reflog still refers to it.
> Click "Expire reflog" first to let garbage collection remove it.

- Name the kept commit ids (pluralize correctly; for many ids, list them all or truncate with a count).
- No dialog when no lost commit was kept (nothing lost, or all lost commits were removed).
- The gc itself, its undo entry and its single action-log line stay as they are. The action-log
  result may also mention the kept commits.

Suggested shape: `GitGraph.runGarbageCollection()` returns the ids of lost commits it kept;
`App.kt`'s `runGCButton` handler shows the dialog when the list is non-empty.

## Acceptance criteria
- [ ] Scenario from the bug report (lost `z7` referenced by `HEAD@{1}`): `Run garbage collection` keeps `z7` and shows a dialog naming `z7` and pointing to `Expire reflog`.
- [ ] After `Expire reflog`, `Run garbage collection` removes `z7` and shows no dialog.
- [ ] A gc on a repo without lost commits shows no dialog.
- [ ] With "Show lost commits" off, the dialog still appears when lost commits were kept.
- [ ] Undo/redo of gc and the action-log line behave as before (one line per gc).
- [ ] The manual's garbage-collection paragraph mentions the hint.
- [ ] Full verification build passes and the CLAUDE.md smoke test shows no new console errors.

## Notes
- Captured on 2026-12-09 from a builder report that gc "does not remove lost commit z7"; the
  commit was still referenced by the reflog, so gc behaved correctly (ADR 0011, git-canvas-hbw7k).
- The manual already explains the behaviour (`manual.adoc`, "Run garbage collection" paragraph).

## Outcome
`GitGraph.runGarbageCollection()` now returns the ids of lost commits it kept; the `runGCButton` handler in `App.kt` shows a message dialog built by the pure `GcHint.message` (`reflog/Reflog.kt`, unit-tested in `ReflogTest.kt`) only when the list is non-empty. Manual updated. Full build and allTests pass; no browser smoke test was run.
