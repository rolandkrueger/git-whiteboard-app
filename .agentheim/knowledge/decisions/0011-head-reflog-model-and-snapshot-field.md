---
id: "0011"
title: HEAD reflog per repo, stored in the repo snapshot
status: accepted
date: 2026-12-08
scope: git-canvas
related_tasks: [git-canvas-b5p4g, git-canvas-hbw7k]
related_research: []
---

# ADR 0011: HEAD reflog per repo, stored in the repo snapshot

## Status

Accepted. Builds on ADR 0002 (share-URL snapshot) and ADR 0010 (Undo/Redo via snapshots).

## Context

Lost commits are drawn greyed out, but the app could not show how to find them again. Real Git
answers with `git reflog`. Follow-up tasks add recovery actions (git-canvas-eakvx) and make the
reflog protect commits from `git gc` (git-canvas-hbw7k).

## Decision

1. **HEAD only.** Each `GitGraph` keeps one reflog for HEAD, newest first; index n is `HEAD@{n}`.
   No per-branch reflogs.
2. **Entry = commit id + message.** `ReflogEntry(commitId, message)` in `commonMain`
   (`reflog/Reflog.kt`) with pure helpers: `record`, `line`, `commitIdOf` (resolve an entry) and
   `referencedCommitIds` (the set a later gc can treat as "reachable from the reflog").
   Git-style messages live in `ReflogMessages`.
3. **What is logged.** An entry is written by `GitGraph.logHead` at the moment a command moves HEAD:
   new commit (commit, amend, merge commit, squash, cherry-pick, revert, rebase picks), checkout
   (only if the commit or the attached branch changed), reset (only if HEAD's commit changed),
   fast-forward merge, rebase finish/abort, and the initial commit (`commit (initial)`). A clone
   starts with `clone: from <origin name>`. The command variants carry their wording as a
   prefix (`merge`/`pull`, `rebase`/`rebase -i`/`pull --rebase`); a pending conflict stores it
   in `PendingOperation.reflogPrefix` so Continue/Abort log the same wording.
4. **What is not logged.** No-op or refused commands (nothing moves HEAD), push, fetch, gc, Tidy
   layout, re-layout rebuilds and share-URL/Undo restores (they copy the list). A push into a repo
   moves its branch via `moveBranchTo`/`receiveCommits`, which never log: a bare remote has no HEAD
   reflog. Commands a trainer runs directly in the remote repo do log.
5. **Snapshot field.** `RepoSnapshot.reflog: List<ReflogEntry> = emptyList()`, serialized by
   `ScenarioSerializer` as an optional `reflog` array. The snapshot version stays 2 because old
   links simply lack the field (like `remoteBranches`). Undo/Redo, share URLs and rebuilds therefore
   carry the reflog; because Undo uses snapshot equality, no-op commands must never log, which holds
   as logging happens only where HEAD actually moves.
6. **Panel.** A `Reflog` tab lists the active repo, rebuilt by the existing 300 ms poll only when the
   active repo or its reflog changed. Hover/selection calls `GitGraph.highlightCommit`, a ring that
   is skipped for a hidden lost commit.

## Consequences

- Entries refer to commits by id; the list is not pruned by `git gc` yet (hbw7k will decide).
- Cherry-pick and revert entries carry the picked/reverted commit id, not the new commit's id.
- `Commit.isLostInReflog` keeps its misleading name ("unreachable"); renaming was left to hbw7k.

## Amendment 2026-12-08 (git-canvas-hbw7k): the reflog protects commits from gc

- `git gc` removes a commit only if it is unreachable from every ref and HEAD **and** not reachable
  (via parents and merge parents) from any reflog entry's commit. Pure helper:
  `Reflog.reachableFrom(parents, roots)`; roots are `Reflog.referencedCommitIds`. Reflog-protected
  lost commits stay on the canvas, drawn as lost. The reflog itself is never pruned by gc.
- New command `Expire reflog` (`git reflog expire --expire=now --all`, `Reflog.expire`) leaves exactly one
  entry naming the current HEAD commit: HEAD@{0} if it already does, else a fresh entry
  (`reflog expire: HEAD at <id>`; covers unlogged HEAD moves such as a push into a checked-out
  branch, and empty reflogs from old share links). It is explicit only; there is no time-based expiry because the whiteboard has no clock.
  Undoable, one action-log line, refused while a conflict is pending.
- `Commit.isLostInReflog` still means "unreachable from refs/HEAD"; it was not renamed (kept narrow).
