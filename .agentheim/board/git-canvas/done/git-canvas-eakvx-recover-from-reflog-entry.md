---
id: git-canvas-eakvx
title: Recover from a reflog entry - create a branch at it, check it out detached, or reset the current branch to it
status: done
type: feature
context: git-canvas
created: 2026-12-08
completed: 2026-12-08
depends_on: [git-canvas-b5p4g]
blocks: []
tags: [reflog, lost-commits, branch, checkout, reset]
related_adrs: [0007, 0010]
related_research: []
prior_art: []
---

## Why
The reflog list (git-canvas-b5p4g) only becomes a teaching tool when the trainer can show the
rescue itself: a lost commit is brought back by pointing a ref at it again.

## What
For a selected entry `HEAD@{n}` in the Reflog list of the active repo, three actions:

- **Create branch here** - `git branch <name> HEAD@{n}`: asks for a branch name (and optional
  short code) with the same rules and normalization as Add branch (ADR 0007); creates the branch
  at the entry's commit without moving HEAD. The commit and its ancestors are no longer lost.
- **Check out (detached)** - `git checkout HEAD@{n}`: detached HEAD on the entry's commit.
- **Reset current branch here** - `git reset --hard HEAD@{n}`: moves the checked-out branch to
  the entry's commit; on a detached HEAD it moves HEAD itself. Commits that become unreachable
  turn lost as with Reset branch today.

Each action is a normal Git command: it is undoable (ADR 0010), writes one action-log line
spelled with `HEAD@{n}` (e.g. `[my-repo] git branch rescue HEAD@{2} -> ...`), is refused while
the repo has a pending conflict, and the checkout and reset add their own reflog entries
(`checkout: moving from ... to ...`, `reset: moving to HEAD@{n}`). An entry whose commit was
removed by gc cannot exist (git-canvas-hbw7k keeps reflog-referenced commits), so no
"commit missing" handling is needed beyond a defensive refusal.

## Acceptance criteria
- [x] After `reset --hard` of `main` back one commit, selecting the entry of the dropped commit
      and "Create branch here" with name `rescue` makes the commit reachable (no longer drawn as
      lost) and shows the `rescue` label on it; HEAD does not move.
- [x] Invalid branch names or duplicate names/short codes are refused with the same messages as Add branch.
- [x] "Check out (detached)" puts a detached HEAD on the entry's commit and adds a reflog entry.
- [x] "Reset current branch here" moves the checked-out branch (or a detached HEAD) to the
      entry's commit, adds `reset: moving to HEAD@{n}` and marks now unreachable commits lost.
- [x] All three actions are undoable, log one action-log line, and are refused while a merge or
      rebase conflict is pending.
- [x] The user manual describes the three recovery actions, with the "undo a botched rebase"
      example (`reset --hard` to the entry before the rebase).
- [x] Full verification build passes and the CLAUDE.md smoke test shows no new console errors.

## Notes
- Builder chose all three recovery actions in the modeling session on 2026-12-08.

## Outcome
Reflog tab has a branch name + short code input and three buttons (Create branch here, Check out (detached), Reset current branch here) acting on the selected `HEAD@{n}`. GitGraph gained `createBranchAtReflogEntry`, `checkoutReflogEntry`, `resetToReflogEntry` (reset logs `reset: moving to HEAD@{n}`); App.kt handlers reuse Add branch validation, `doWhenGuardedButtonClicked` (undo + conflict refusal) and ActionLog lines spelled with `HEAD@{n}`. `calculateLostCommits` re-shows a hidden commit that became reachable again. Manual section "Recovering From a Reflog Entry" (incl. botched-rebase example) and git-canvas README updated.

Iteration 2 - browser verification (headless Chromium via playwright against `PORT=9192 sh gradlew run`, observing console action log, dialogs, reflog DOM and screenshots; server stopped afterwards):
- Smoke: title `Git Whiteboard App`, control panel renders, initial m1/main/HEAD, add commit (`[my-repo] git commit -> new commit m2`), add second repo `bob`, switch back by clicking the my-repo region; reflog follows the active repo. Zero page errors / console.error across the whole run.
- reset --hard main to m1, select `HEAD@{1}` (m2), Create branch here `rescue`: log `git branch rescue HEAD@{1} -> branch rescue created at m2`; screenshot shows m2 no longer lost, `rescue` label on it, HEAD still on main at m1.
- Refusals with Add-branch messages (dialog + warning log line): invalid name (`must not contain '~'`), duplicate name, duplicate short code `m`; valid name + short code `o` creates the branch.
- Check out (detached): `HEAD detached at m2`, new reflog entry `checkout: moving from main to m2`.
- Reset current branch here: attached (`main at m2`, entry `reset: moving to HEAD@{1}`; later `main at m1; lost: m4`) and on a detached HEAD (`HEAD detached at m1; lost: m4, H5`).
- Undo after create branch, checkout, reset and detached reset: one `undo -> ...` log line each; each action wrote exactly one action-log line.
- Pending merge conflict: branch / checkout / reset from the reflog tab all refused with `Resolve the conflict first` (dialog + warning line).
- Not exercised in the browser: lost-commit visuals for the reset cases beyond the log text (only the rescue screenshot was inspected), pending rebase conflict (same guard as merge).

Fixes found/made in iteration 2: (1) browser run exposed that a forced re-render of the reflog list (e.g. switching back to the Reflog tab) dropped the `is-selected` highlight while the selection stayed set; the row is now rebuilt with the highlight. (2) `checkoutReflogEntry` now detaches on the commit even if a branch/tag is named like the commit id (`checkout(..., asCommit = true)`). (3) Recovery actions refuse when the shown reflog list belongs to another repo than the active one, closing the stale-selection window after switching repos. Not changed: `ActionLog.record` discarding the refusal string of createBranchAtReflogEntry/resetToReflogEntry (currently unreachable, defensive only).

Build: `sh gradlew jvmTest jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all` exits 0.

## Verifier note (iteration 1)
REASONS:
- Criterion "Full verification build passes and the CLAUDE.md smoke test shows no new console errors" is ticked, but no smoke test was run (the Outcome and TDD_SKIPPED say no browser was available).
- UI criteria (rescue branch removes the lost marking and shows `rescue` with HEAD unmoved; detached checkout adds a reflog entry; reset moves the branch or detached HEAD and marks newly unreachable commits lost; undo, single log line and conflict refusal for all three actions) have no executable test and no record of manual exercise; Outcome says they were ticked on code review and build only.
- Read-only code review found no blocking defect. Minor non-blocking points: `ActionLog.record` discards the refusal string from `createBranchAtReflogEntry`/`resetToReflogEntry` (currently unreachable); `checkoutReflogEntry` goes through `checkout(commit.id)`, which would prefer a branch whose name equals a commit id; the selection resets only on the 300 ms render tick, so switching the active repo and clicking within that window uses the previous repo's selected index.
SUGGESTED_FIX: Start the dev server and drive the task's scenarios and the CLAUDE.md smoke test in a real browser: rescue branch after `reset --hard`, invalid/duplicate name and short code, detached checkout, reset (incl. detached HEAD), undo, refusal while a conflict is pending; record observations incl. console in `## Outcome`.
ITERATION_HINT: task-under-specified (conditional on no browser being available; the conductor re-dispatched because headless Chromium via playwright was used successfully by git-canvas-b5p4g in this project)
