# git-canvas

## Purpose
Manages Git graph state and visual rendering on a Konva.js canvas. Every Git operation the trainer can perform — from adding a commit to rebasing a branch to pushing between repos — lives here. This is the core of the app.

## Classification
core — this is the unique value the tool provides; everything else is support infrastructure.

## Actors
- **Git Trainer** — operates the control panel to build and manipulate graphs live during a session

## Ubiquitous language
- **Commit** — a node in the graph with a simplified ID (e.g. m1, f2) and a color tied to its originating branch
- **Swimlane** — the horizontal axis position; separates parallel branch histories visually
- **Line position** — the vertical axis position; represents commit order in time
- **HEAD** — the pointer showing the current checkout state; can be attached to a branch (normal) or floating on a commit (detached)
- **Branch label** — a named, movable pointer attached to a commit node
- **Tag label** — an immutable named pointer attached to a commit node
- **Branch short code** — 1-2 lowercase chars (`[a-z0-9]`, unique per repo, `Branch.shortCode`) prefixing the IDs of new commits on that branch (`fl123`); optional input in Add branch, otherwise derived from the name; stored in `BranchSnapshot.shortCode` (older snapshots get a derived one). Detached-HEAD commits use the uppercase `H` (ADR 0007)
- **Detached HEAD** — state where HEAD points directly at a commit, not a branch
- **Lost commit** — a commit no longer reachable from any branch or tag (visible in reflog, removable by GC)
- **Merge commit** — a commit with two parent lines (commit edges are GitKraken-style: straight in a lane, one short Bezier bend where they change lanes; path logic in `components/CommitEdgePath.kt`)
- **Remote-tracking branch** — a label representing the last known state of a branch on a remote repo (e.g. origin/main). Rendered as an unfilled pill with a dashed border and text `origin/<name>`, both in dark red `#B71C1C`; held in its own list, not draggable, ignored by branch-name uniqueness and the delete/merge/rebase pickers; checking it out gives a detached HEAD (ADR 0005, amended 2026-11-25)
- **Push** — transfers the commits the remote lacks (same IDs, receiver-chosen layout via `GitGraph.receiveCommits`) and moves the remote branch to the local tip; in the default push mode `normal` allowed only as fast-forward, otherwise rejected with `rejected: non-fast-forward - fetch first` and a brief red flash of the remote region. A branch without upstream gets `origin/<same name>` as upstream on first push. **Push mode** (UI select `pushModeSelect`, `RemoteOps.PushMode`): `--force` (force push) skips the fast-forward check, moves the remote branch to the local tip, makes overwritten remote commits lost on the remote and reports `Force-pushed <branch> -> origin/<name> (forced update)`; `--force-with-lease` does the same only if the remote tip equals the local `origin/<name>` label (the lease), else `rejected: stale info - origin/<name> moved since your last fetch` with red flash. Fast-forward, new branch and up-to-date pushes are unchanged in all modes. No `--force-if-includes`. Orchestrated by `RemoteOps.push` (ADR 0005)
- **Fetch** — copies the commits missing locally from all branches of the remote (same `receiveCommits` primitive, placed on the lane of the tracking ref) and creates, moves or removes the `origin/<name>` labels to match; local branches and HEAD never move. Reports `forced update origin/<name>` when a label moves to a commit not containing its old commit, `Already up to date` when nothing changed. Orchestrated by `RemoteOps.fetch`
- **Pull** — `fetch`, then either merges the upstream tracking ref (`origin/<name>`) into the current branch via `GitGraph.merge` (messages `Fast-forward`, `Merge made`, `Already up to date`) or, with the rebase checkbox set, rebases the current branch onto `origin/<name>` via `GitGraph.rebase` (messages `Rebased`, `Fast-forward`, `Already up to date`). Both `merge` and `rebase` accept tracking refs as source/onto, though these are never listed in dropdowns. Messages are prefixed by the fetch summary if the fetch changed something; refused on detached HEAD, without upstream, or with an unavailable remote. Orchestrated by `RemoteOps.pull`
- **Checkout DWIM** — `GitGraph.checkout(<name>)` with no local branch `<name>` but a tracking ref `origin/<name>` creates local branch `<name>` at that commit, sets its upstream to `origin/<name>` and attaches HEAD (like `git checkout <name>`). A local branch of that name always wins. Refused with a message dialog if `isBranchNameValid` fails. `checkout(origin/<name>)` (also via double-click on the label) gives a detached HEAD without creating a branch. The Check out branch dropdown lists local branches, remote-only names (DWIM), then `origin/<name>` refs
- **Upstream** — the remote-tracking branch a local branch is linked to (snapshot `BranchSnapshot.upstream`); set by clone or by the first push of a branch. Push, pull and the Remote tab status use it
- **Ahead/behind** — number of commits the local branch has that its upstream lacks / vice versa; shown on the Remote tab
- **Local repo** — one complete graph representing a developer's local clone
- **Remote repo** — one complete graph representing the upstream repository. Derived, not stored: a repo is a remote repo exactly when another repo's `remoteRepoId` points at it. Its region gets a dashed border, a light tinted fill and a `REMOTE` pill in the header; each clone's header shows `origin -> <remote name>` and a line labelled `origin` connects the clone region to its origin region (drawn on a non-listening connector layer below the repo layers, redrawn on region growth, clone, rename and restore; `GitGraph.setRemoteLinks`, `RepoRegion.setRemoteLinks`, `refreshRemoteLinks` in App.kt). Its HEAD label is greyed out and semi-transparent because a remote is conceptually bare (visual only; all operations stay available; applied via `GitGraph.setRemoteLinks` and re-applied whenever the `Head` is re-created)
- **Clone** — creates a new repo region (max 3 total) copying all non-lost commits 1:1 (ID, colour, links; positions come from the canonical layout, ADR 0009) and tags, an `origin/<name>` label per source branch and one checked-out local branch tracking its `origin/<name>`. The remote link is the source's stable repo id (`remoteRepoId`; snapshot `remoteRepoIndex`), name always "origin" (ADR 0005)
- **Conflicting change / conflict marker** — boolean `Commit.conflicting` meaning the commit touches the one shared imaginary spot (no files, no diffs; ADR 0006). Set via the `Conflicting change` checkbox on `Add commit` / `Amend commit`, or toggled on any commit of the active repo by id (`GitGraph.toggleConflictMarker`). Rendered as an orange `!` badge on the upper right of the commit circle (`CommitCircle`, recreated with the circle so it survives shift and re-layout). Persisted as `CommitSnapshot.conflicting` (default false) and carried by clone, push, fetch (`CommitDescription.conflicting`), cherry-pick and rebase copies. The rebase pause built on it is the pending rebasing state below
- **Pending operation / merging state** — `GitGraph.pending: PendingOperation?` (kind `MERGE | REBASE`, badge text, status message, highlighted commit ids, merge source commit id), one slot per repo, reused by the step-wise rebase. A non-fast-forward `merge` (also via `RemoteOps.pull` without rebase) conflicts when, since the merge base (computed with `ancestorIds` difference of both tips), both sides contain a marked commit; it then creates no merge commit but enters the pending state: red `MERGING - CONFLICT` badge in the region header (`RepoRegion.setPendingBadge`), red rings around the marked commits, and `Continue` / `Abort` plus the status message on the Merge/Rebase tab (shown only while the active repo is pending). A squash merge (`merge --squash`, git-canvas-m7z8d) uses the same conflict rule and pending state; its `PendingOperation` carries `squashSuffix` (the `(f1..f3)` range id suffix). `continuePending` creates the unmarked single-parent squash commit with that range id when `squashSuffix` is set, and the normal unmarked merge commit otherwise; `abortPending` leaves the graph unchanged. **Rebasing state** (git-canvas-nymhr): when the upstream side has a marked commit since the merge base and the branch has a marked commit to replay, `rebase` (also via `pull --rebase`) replays step-wise on a detached HEAD (`replayRebase`); the branch label stays on the original tip, copies `<id>*` are reachable via HEAD (`calculateLostCommits` roots at `head.commit`), and a marked commit stops it (`REBASING n/m - CONFLICT`, n = 1-based index of the stopped commit; rings on the stopped commit and the marked upstream commits). `Continue` replays the stopped commit and runs to the next stop or `finishRebase` (branch moves to the new tip, HEAD re-attaches); A rebase started from a detached HEAD stops the same way (`PendingOperation.rebaseBranchId` null, `rebaseOriginalHeadId` = the commit HEAD started on): `finishRebase` leaves HEAD detached on the new tip and `Abort` puts the detached HEAD back on the original commit. `Abort` re-attaches HEAD to the unmoved branch (refs only; replayed copies become lost, layout not rolled back). Rebases without a stop keep the original one-shot replay. While pending, all other graph operations on that repo, push/fetch/pull (also a push into it) and `Save as link` are refused with `Resolve the conflict first: Continue or Abort` (App.kt `doWhenGuardedButtonClicked`, `RemoteOps`, commit double-click). The state is not in the snapshot; a growth re-layout rebuild carries it over via `restorePending` (ids, so it survives the new Commit objects). ADR 0006
- **Undo / Redo** — one canvas-wide history of whole-canvas states, kept in memory (two stacks, 50 entries each, `history/UndoHistory.kt`, pure and generic); nothing is serialized or written to the URL (ADR 0010). An entry holds every repo's `RepoSnapshot` (remote links as indices), `PendingOperation` or none, `wasCleared`, the exact `CommitIdAllocator` value and the active repo (`CanvasState` in `App.kt`). Undoable: all Git commands incl. Continue/Abort and push/fetch/pull, `git gc`, `Clear graph`, add repository, clone, rename. Recorded centrally by `tracked(label) { ... }` (button handlers via `doWhenGuardedButtonClicked`, the canvas double-click via `GitGraph.undoableAction`, the add-repo dialog, interactive-rebase dialog), and only if the canvas state actually changed; refused/no-op actions create no entry. Not undoable: pan/zoom, switching the active repo, tab switches, show/hide lost commits, `Tidy layout` (so a Tidy layout done after an action is reverted with that action's Undo). Undo/Redo call the single synchronous `restoreCanvas` (also used by the share-URL restore), reset the commit ID allocator exactly (`CommitIdAllocator.reset`; the share-URL restore still only seeds) and activate the repo stored in the entry. Pending conflicts are undoable. A new undoable action clears Redo; a share-URL restore clears both stacks. Buttons `Undo`/`Redo` on the General tab; Ctrl/Cmd+Z, Ctrl/Cmd+Shift+Z, Ctrl+Y, ignored in text inputs, selects and open dialogs. Console action log writes `undo -> <action>` / `redo -> <action>`.
- **Interactive rebase / rebase plan** — `rebase -i HEAD~n` in place (`GitGraph.interactiveRebase`), driven by a plan dialog (`ui/RebasePlanDialog`) listing HEAD~n..HEAD oldest first with an action (`pick | squash | fixup | drop`, `RebaseAction`) and a reorder per row. Leading unchanged picks are kept; everything after is replayed as copies `<id>*` in a new lane; `squash`/`fixup` (identical, no messages) fold into the previous result, id `<first>*(f1..f3)` for consecutive original commits or `<first>*(f1,f3)` otherwise; drops vanish; the branch moves to the new tip (detached HEAD stays detached). Conflict (ADR 0008, amending the base rule of ADR 0006): reordering two marked commits stops at the later one in plan order via the REBASE pending state (`PendingOperation.rebaseGroups`/`rebaseOrder`). Pure plan logic lives in `graph/RebasePlan.kt`.
- **Multi-repo canvas** — a canvas view showing two or more repos simultaneously
- **Action log** — the browser-console record of what was done to the graphs: every graph or repo action writes exactly one **Action log line** `[<repo>] <command> -> <result>` (Git command spelling, repo name prefix, result = what changed). Successes use `console.log`, refusals (pending-conflict guard, rejected push, invalid name, unknown commit, nothing to merge) `console.warn`. Formatted in one place, `graph/ActionLog.kt` (`ok`/`refused`, plus `record`/`recordOrRefuse`, which diff `GitGraph.logState()` before and after the action). Logged only at the command layer (App.kt handlers, canvas double-click checkout in `GitGraph.checkoutLogged`, `RemoteOps.push/fetch/pull`), never in graph primitives, so pull logs once, and re-layout rebuilds and share-URL restores (one summary line) stay silent

## Aggregates
- **GitGraph** — owns one repo's full commit history, branch/tag set, HEAD state, and swimlane layout; enforces Git ref-name rules for branch names (whitespace typed into a new branch or tag name is first normalized to `_`, ADR 0007 amendment) and unique branch short codes (ADR 0007)

## Key events
- CommitAdded
- BranchSquashMerged (one single-parent commit with id `m4(f1..f3)`; source branch not marked merged)
- BranchCreated / BranchDeleted / BranchReset
- TagCreated / TagDeleted
- CheckedOut
- Merged
- Rebased
- InteractivelyRebased (plan applied: copies, squashed commits, dropped/lost originals)
- CommitAmended
- CommitReverted
- LostCommitsToggled
- GarbageCollected
- Cloned
- PushedToRemote
- PushRejected
- ForcePushed
- ForcePushRejected
- Fetched
- PulledFromRemote

## Key commands
- AddCommit, AmendCommit, CherryPick, Revert, SquashMerge (merge checkbox `--squash`)
- AddBranch, DeleteBranch, ResetBranch, CheckoutBranch
- AddTag, DeleteTag, CheckoutTag
- CheckoutCommit
- Merge, Rebase, InteractiveRebase (`rebase -i HEAD~n` with a plan)
- Push (with push mode normal / --force / --force-with-lease), Fetch, Pull (optionally with rebase), Clone
- RunGarbageCollection, ToggleLostCommits
- (view only) highlight the commit of a reflog entry

## Relationships with other contexts
- **Upstream of:** scenario — supplies the graph state shape that scenario serializes
- **Served by:** infrastructure — build and hosting pipeline

## Layout decisions

- **Multi-repo canvas layout:** Single shared infinite canvas (ADR 0001). All repos are free-floating regions on one Konva.js stage; the trainer positions them by dragging. The active repo is indicated by a highlighted region border. Pan/zoom is global. Up to 3 repos (one initial, two more via "Add repository").
- **Clone placement:** Clones are auto-placed below their origin (ADR 0001 amendment); two clones of one origin form a triangle (first clone shifts left, second sits right); a clone of a clone goes below its own origin. "Add repository" still places to the right. Both x and y offsets are persisted in snapshots.
- **Growth re-layout:** After any operation that grows a region, regions are automatically pushed apart (ADR 0001 amendment, git-canvas-wcbec): of a colliding pair only the lower / right region moves (down to `cloneVerticalGap` below the upper one, or right to `regionHorizontalClearance` beside the left one), never up or left, cascading until nothing conflicts. The moved graph is rebuilt instantly at the new offsets (snapshot + restore); the resolution also runs once after a Share-URL restore.
- **Canonical layout (ADR 0009, git-canvas-k4v7d):** `graph/CanonicalLayout.kt` is a pure function over a `RepoSnapshot` returning the same snapshot with recomputed positions. Rows: one unique row per commit in topological order (parents below children), ties by the first integer in the id, then `*` count, then id string. Lanes: `main` (else `master`) first; other ref groups (local + remote-tracking, `origin/` stripped) by fork row then name; then anonymous reachable chains; then lost commits; lanes gap-free. After it, `globalCommitNumber` = max row + 1, `globalSwimlaneCounter` = max lane + 1. Runs only after `git gc`, clone, and push/fetch/pull in the repo whose commits changed (the remote after push, the local repo after fetch/pull), and on the `Tidy layout` button (refused while pending); rebuild is instant via `rebuildGraph(canonical = true)`, followed by the growth re-layout. Share-URL restores keep saved positions; ordinary operations keep the incremental layout.
- **Active repo selection:** Click anywhere in a repo region to make it active; all control-panel commands are routed to the active repo only.
- **Commit IDs:** One app-wide `CommitIdAllocator` (ADR 0004) numbers all new commits as `<branch short code><n>` (detached HEAD: `H<n>`, ADR 0007); the same ID in two repos means the same commit. Rebased copies keep `<id>*`. `globalCommitNumber` is only the per-graph vertical layout slot, not an ID source.

- **HEAD reflog (ADR 0011, git-canvas-b5p4g):** each `GitGraph` keeps a HEAD reflog, a newest-first list of `ReflogEntry(commitId, message)` (pure model and Git-style messages in `commonMain` `reflog/Reflog.kt`, unit-tested). `logHead(message)` runs wherever a command moves HEAD; push/fetch into a repo, gc, tidy and rebuilds never log. It is a new optional `RepoSnapshot.reflog` field (empty for old links), so Undo/Redo, share URLs and re-layout rebuilds carry it. The `Reflog` tab lists the active repo as `HEAD@{n}  <id>  <message>`; hover/click rings the commit (`GitGraph.highlightCommit`). Note: `Commit.isLostInReflog` still means "unreachable from any ref or HEAD" (not yet renamed).

## Open questions

None.
