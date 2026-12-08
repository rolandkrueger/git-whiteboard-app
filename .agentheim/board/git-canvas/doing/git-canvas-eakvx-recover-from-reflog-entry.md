---
id: git-canvas-eakvx
title: Recover from a reflog entry - create a branch at it, check it out detached, or reset the current branch to it
status: doing
type: feature
context: git-canvas
created: 2026-12-08
completed:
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
- [ ] After `reset --hard` of `main` back one commit, selecting the entry of the dropped commit
      and "Create branch here" with name `rescue` makes the commit reachable (no longer drawn as
      lost) and shows the `rescue` label on it; HEAD does not move.
- [ ] Invalid branch names or duplicate names/short codes are refused with the same messages as Add branch.
- [ ] "Check out (detached)" puts a detached HEAD on the entry's commit and adds a reflog entry.
- [ ] "Reset current branch here" moves the checked-out branch (or a detached HEAD) to the
      entry's commit, adds `reset: moving to HEAD@{n}` and marks now unreachable commits lost.
- [ ] All three actions are undoable, log one action-log line, and are refused while a merge or
      rebase conflict is pending.
- [ ] The user manual describes the three recovery actions, with the "undo a botched rebase"
      example (`reset --hard` to the entry before the rebase).
- [ ] Full verification build passes and the CLAUDE.md smoke test shows no new console errors.

## Notes
- Builder chose all three recovery actions in the modeling session on 2026-12-08.
