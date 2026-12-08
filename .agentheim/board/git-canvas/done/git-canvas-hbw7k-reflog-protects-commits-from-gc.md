---
id: git-canvas-hbw7k
title: Let the reflog protect lost commits from git gc, and add an "Expire reflog" command that clears it so gc can remove them
status: done
type: feature
context: git-canvas
created: 2026-12-08
completed: 2026-12-08
depends_on: [git-canvas-b5p4g]
blocks: []
tags: [reflog, gc, lost-commits]
related_adrs: [0010, 0011]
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
- [x] After `reset --hard` drops a commit, `git gc` keeps it (still drawn as lost) because the
      reflog refers to it; the reflog entry still highlights it.
- [x] A lost commit that no reflog entry reaches (for example after Expire reflog) is removed by `git gc`.
- [x] Expire reflog leaves exactly one entry `HEAD@{0}` for the current HEAD commit, is undoable,
      logs one action-log line and is refused while a conflict is pending.
- [x] Expire reflog followed by `git gc` reproduces today's behaviour (all lost commits removed).
- [x] Canonical re-layout after gc still works (ADR 0009) and leaves no dangling label.
- [x] The user manual explains why gc keeps reflog-referenced commits and how Expire reflog changes that.
- [x] Full verification build passes and the CLAUDE.md smoke test shows no new console errors.

## Notes
- Builder chose "reflog protects commits" over "gc clears the reflog" in the modeling session on 2026-12-08.
- No time-based expiry (`gc.reflogExpire`) - the whiteboard has no clock; expiry is explicit only.
- Amend the reflog ADR written by git-canvas-b5p4g with the gc semantics.

## Outcome
`git gc` keeps lost commits reachable from any reflog entry (`Reflog.reachableFrom` in `reflog/Reflog.kt`, used by `GitGraph.runGarbageCollection`). New `Expire reflog` button on the General tab (`GitGraph.expireReflog`, `Reflog.expire`), undoable via `doWhenGuardedButtonClicked`, logged, refused while pending. ADR 0011 amended, manual and README updated.

Iteration 2 (verifier fixes):
- `Reflog.expire(entries, headCommitId)` now always leaves exactly one entry naming HEAD: keeps HEAD@{0} if it already names HEAD, otherwise writes `reflog expire: HEAD at <id>` (covers push into a checked-out branch and empty reflogs from old share links). New commonTest cases: newest entry not matching HEAD, empty reflog. ADR 0011 documents this.
- Browser smoke test found a real bug: `Commit.rerender` dropped the lost flag, so after gc's realign + canonical relayout the kept lost commits turned into normal commits (and a later Expire + gc could not remove them). Fixed in `Commit.rerender` (flag preserved).

Verified: `sh gradlew jvmTest jsBrowserProductionWebpack jvmJar asciidoctor` exit 0. Headless Chromium (playwright-core, dev server on port 9193, stopped afterwards): page title ok; add commits m2, m3, `reset --hard m1`, gc -> m2/m3 stay drawn grey (lost), hovering reflog entry HEAD@{1} rings m3; Expire reflog -> reflog shows only HEAD@{0}; gc -> m2/m3 removed, labels intact; Undo twice restores the full reflog; conflict pending (conflicting merge) -> Expire reflog refused with the "Conflict pending" dialog; no console errors in either run. NOT exercised in the browser: the push-into-checked-out-branch case and an old share link with empty reflog (covered by unit tests only); multi-repo switching.

## Verifier note (iteration 1)
REASONS:
- Criteria 3/4 not met in all cases: `Reflog.expire` is `entries.take(1)` and `GitGraph.expireReflog` keeps it, without checking that HEAD@{0} names the current HEAD commit. Not every HEAD move is logged: `RemoteOps.doPush` calls `remote.moveBranchTo(...)`, and `GitGraph.moveBranchTo` moves a checked-out branch (and thus the remote's HEAD) without a reflog entry. Example: force-push into origin while its `main` is checked out; origin's HEAD@{0} still names the old (now lost) tip, so after Expire reflog the kept entry names the lost commit and gc keeps it, breaking "Expire reflog followed by git gc reproduces today's behaviour". Same gap for a repo restored from a pre-reflog share link with an empty reflog: Expire leaves zero entries, not one.
- Criterion 1 partially evidenced: "...the reflog entry still highlights it" has no test/artifact; `runGarbageCollection` wiring and highlight after gc are untested.
- Criterion 7 (CLAUDE.md smoke test, no new console errors) has no evidence; the Outcome says no browser was used. This change alters gc behaviour and adds a button, exactly the case CLAUDE.md requires a smoke test for.
SUGGESTED_FIX: Make `expireReflog` produce exactly one entry for `head.commit.id`: keep HEAD@{0} if it already points at HEAD, else write a fresh entry for HEAD. Add commonTest cases for newest-entry-not-matching-HEAD and for an empty reflog. Then run the CLAUDE.md browser smoke test (reset --hard then gc keeps the commit and the reflog highlight works; Expire reflog then gc removes it; console clean) and record results in Outcome.
ITERATION_HINT: likely-fixable
