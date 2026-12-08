---
id: git-canvas-b5p4g
title: Record a HEAD reflog per repo and show it as a list in the control panel, so trainers can show where HEAD pointed over time
status: doing
type: feature
context: git-canvas
created: 2026-12-08
completed:
depends_on: []
blocks: [git-canvas-eakvx, git-canvas-hbw7k]
tags: [reflog, head, lost-commits, undo, snapshot]
related_adrs: [0002, 0010]
related_research: []
prior_art: [git-canvas-pr5cw]
---

## Why
"Lost" commits (after `reset --hard`, a rebase, an amend or commits on a detached HEAD) are
already drawn greyed out, but the app cannot show *how* to find them again. In real Git the
answer is `git reflog`. Showing the HEAD reflog next to the graph shows that a commit is only
truly gone once nothing, not even the reflog, refers to it.

## What
Each `GitGraph` keeps a **HEAD reflog**: an ordered list of entries, newest first, each holding
the commit id HEAD pointed at after the move and a short Git-style message. Only HEAD is logged,
not per-branch reflogs.

An entry is written whenever HEAD's commit changes (or HEAD moves to a different branch at the same commit)
because of a Git command on that repo. Messages follow Git's wording where reasonable:

- `commit: <id>`, `commit (amend): <id>`, `commit (merge): <id>`
- `checkout: moving from <from> to <to>` (branch, tag, commit, remote-tracking ref, DWIM)
- `reset: moving to <id>` (Reset branch when it moves the checked-out branch)
- `merge <branch>: Fast-forward` / `merge <branch>: Merge made`, squash merge and Continue of a
  pending merge included
- `rebase (finish): returning to refs/heads/<branch>` plus the intermediate `rebase (pick)` steps
  for the replayed copies; `rebase (abort)` on Abort; interactive rebase logged as `rebase -i (...)`
- `cherry-pick: <id>`, `revert: <id>`
- `pull: Fast-forward` / `pull: Merge made` / `pull --rebase (finish)`
- a cloned repo starts with one entry `clone: from <origin repo name>`
- the initial `m1` commit of a new repo is the first entry (`commit (initial): m1`)

Not logged: push/fetch (they never move the local HEAD), operations on a remote repo's HEAD
caused by a push into it (a bare remote has no HEAD reflog), refused/no-op commands, re-layout
rebuilds, share-URL restores.

The control panel gets a **Reflog** section (new tab or a section on an existing tab; the
worker chooses the one that fits the existing tab layout) listing the active repo's entries as
`HEAD@{n}  <commit id>  <message>`, newest at the top (`HEAD@{0}`), scrollable. It refreshes
whenever the active repo changes or a command changes its reflog. Hovering or selecting an
entry highlights its commit in the graph (also when the commit is lost and lost commits are shown).

The reflog is part of `RepoSnapshot` (new optional field, empty for older snapshots, so the
snapshot version stays compatible like `remoteBranches` did). This makes Undo/Redo (ADR 0010)
and the share URL (ADR 0002) carry it, and growth/canonical re-layout rebuilds keep it.

## Acceptance criteria
- [ ] A new repo shows exactly one reflog entry `HEAD@{0}  m1  commit (initial): m1`.
- [ ] Add commit, amend, checkout (branch/tag/commit/remote-tracking ref), reset of the
      checked-out branch, merge (fast-forward, merge commit, squash, conflict Continue),
      rebase, interactive rebase, cherry-pick, revert and pull each add the entries listed above;
      the list order is newest first with consecutive `HEAD@{n}` numbers.
- [ ] Refused or no-op commands, push, fetch, `git gc`, Tidy layout and re-layout rebuilds add no entry.
- [ ] A push into a remote repo adds no entry to the remote's reflog.
- [ ] A clone starts with exactly one entry `clone: from <origin name>`.
- [ ] Switching the active repo shows that repo's reflog.
- [ ] Hovering or selecting an entry highlights the referenced commit in the graph, including a
      lost commit while "Show lost commits" is on.
- [ ] Undo/Redo restore the reflog together with the graph; a "Save as link" URL restores it;
      a share URL created before this change still loads (empty reflog).
- [ ] The user manual (`src/docs/asciidoc/manual.adoc`) describes the reflog list.
- [ ] Full verification build passes (`sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all`)
      and the CLAUDE.md smoke test shows no new console errors.

## Notes
- Captured from a German-language modeling session; design choices confirmed by the builder:
  control-panel list (no canvas markers), HEAD reflog only, recovery actions and gc behaviour in
  the follow-up tasks git-canvas-eakvx and git-canvas-hbw7k.
- `HEAD@{n}` references typed into existing commit-id inputs (checkout commit, cherry-pick, ...)
  are out of scope here; a possible later task.
- `Commit.isLostInReflog` / `CommitCircle.isLostInReflog` is a misnomer: it means "unreachable
  from any ref or HEAD". Renaming it (e.g. `isUnreachable`) is welcome if it stays narrow, since
  git-canvas-hbw7k needs the distinction between "unreachable" and "only in the reflog".
- Write an ADR for the reflog model (what is logged, snapshot field, not logged on remotes).
- The scenario snapshot shape is owned by the scenario BC (it serializes git-canvas state);
  the new field must be added to `ScenarioSerializer` in both directions.
