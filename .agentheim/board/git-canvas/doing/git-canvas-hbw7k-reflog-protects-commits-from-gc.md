---
id: git-canvas-hbw7k
title: Let the reflog protect lost commits from git gc, and add an "Expire reflog" command that clears it so gc can remove them
status: doing
type: feature
context: git-canvas
created: 2026-12-08
completed:
depends_on: [git-canvas-b5p4g]
blocks: []
tags: [reflog, gc, lost-commits]
related_adrs: [0010]
related_research: []
prior_art: []
---

## Why
In real Git, `git gc` does not delete a commit that is still referenced by a reflog entry; it
only disappears once the reflog entry expires. Today the app's gc removes every lost commit at
once, which teaches the wrong model and would make the reflog recovery (git-canvas-eakvx)
impossible after a gc.

## What
- **git gc** removes only commits that are unreachable from every ref and HEAD **and** not
  reachable from any reflog entry's commit (following parents and merge parents). Commits that
  are lost but still reflog-reachable stay on the canvas, still drawn as lost.
- New command **Expire reflog** (`git reflog expire --expire=now --all`) on the General tab next
  to `git gc`: clears the active repo's reflog except the current `HEAD@{0}` entry (HEAD's
  commit is reachable anyway). Undoable, one action-log line, refused while a conflict is pending.
- After Expire reflog, `git gc` removes all lost commits as before.
- Distinguishing "lost but in the reflog" from "lost and not in the reflog" visually is optional;
  if done, it must stay subtle and work with "Show lost commits".

## Acceptance criteria
- [ ] After `reset --hard` drops a commit, `git gc` keeps it (still drawn as lost) because the
      reflog refers to it; the reflog entry still highlights it.
- [ ] A lost commit that no reflog entry reaches (for example after Expire reflog) is removed by `git gc`.
- [ ] Expire reflog leaves exactly one entry `HEAD@{0}` for the current HEAD commit, is undoable,
      logs one action-log line and is refused while a conflict is pending.
- [ ] Expire reflog followed by `git gc` reproduces today's behaviour (all lost commits removed).
- [ ] Canonical re-layout after gc still works (ADR 0009) and leaves no dangling label.
- [ ] The user manual explains why gc keeps reflog-referenced commits and how Expire reflog changes that.
- [ ] Full verification build passes and the CLAUDE.md smoke test shows no new console errors.

## Notes
- Builder chose "reflog protects commits" over "gc clears the reflog" in the modeling session on 2026-12-08.
- No time-based expiry (`gc.reflogExpire`) - the whiteboard has no clock; expiry is explicit only.
- Amend the reflog ADR written by git-canvas-b5p4g with the gc semantics.
