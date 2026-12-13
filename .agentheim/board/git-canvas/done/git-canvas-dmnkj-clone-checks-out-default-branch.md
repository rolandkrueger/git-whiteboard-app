---
id: git-canvas-dmnkj
title: Give every repo an explicit default branch and let a clone check out the origin's default branch instead of whatever is currently checked out in the origin
status: done
type: feature
context: git-canvas
created: 2026-12-09
completed: 2026-12-09
depends_on: []
blocks: []
tags: [clone, remote, default-branch, refs]
related_adrs: [0005]
related_research: []
prior_art: [git-canvas-wv6va, git-canvas-nywqs, git-canvas-b5f0r, git-canvas-pjz9w]
---

## Why
Real Git checks out the branch the remote's HEAD points to when cloning. For the hosted, bare
repositories trainees know from GitHub/GitLab that is the repository's **default branch**, a repo
setting that does not change when someone works on another branch. In the app a remote is treated
as conceptually bare (its HEAD label is greyed out, git-canvas-nywqs), yet its HEAD can still be
moved by checkout, and a clone takes over exactly that checked-out branch. So after
`git checkout feature` in the origin, a new clone has `feature` checked out instead of `main`,
which contradicts what trainees see in real life.

## What
Builder decisions (2026-12-09):

- **Explicit default branch per repo.** Every repo has a default branch. A new repo's default
  branch is its initial branch (`main`). The default branch is independent of HEAD: checking out
  another branch, detaching HEAD or committing never changes it.
- **Clone checks out the origin's default branch.** The clone gets the same commits, tags and
  `origin/<name>` labels as today, but its one checked-out local branch is the origin's default
  branch, tracking `origin/<default>`, with HEAD on it. What the origin has checked out (even a
  detached HEAD) no longer matters. The clone's own default branch is that same branch.
- **Changeable in the Refs tab:** a "Set as default branch" action for the selected/entered branch
  of the active repo, plus a visible indication of the current default branch (e.g. "Default
  branch: main"). It is undoable like other commands and writes one action-log line (there is no
  Git command for it; a line like `set default branch -> main` is fine). No reflog entry (HEAD
  does not move).
- **Rename follows, delete is refused.** Renaming the default branch keeps it the default under
  its new name. Deleting the default branch is refused with a clear message pointing to "Set as
  default branch" (as GitHub refuses deleting the default branch). Every repo therefore always
  has an existing default branch.
- **Persisted** as a new optional field of the repo snapshot, so share links and Undo/Redo carry
  it. Old share links without the field fall back to `main` if that branch exists, otherwise the
  checked-out branch, otherwise the first branch.
- **Not in scope:** an `origin/HEAD` label in the clone (builder: maybe a later task); changing
  push/fetch/pull behaviour.

## Acceptance criteria
- [ ] Scenario: in `my-repo` create branch `feature`, check it out, commit; clone `my-repo`. The
      clone has `main` checked out (HEAD on `main`, `main` tracks `origin/main`), and an
      `origin/feature` label exists, but no local `feature` branch.
- [ ] Same with the origin in detached HEAD: the clone still checks out the origin's default
      branch.
- [ ] After "Set as default branch" on `feature` in the origin, a new clone checks out `feature`
      (tracking `origin/feature`). The Refs tab shows the active repo's current default branch.
- [ ] Renaming the default branch keeps it as default (a later clone checks out the renamed
      branch); deleting the default branch is refused with a message, the graph is unchanged and
      no undo entry is created.
- [ ] Setting the default branch is undoable/redoable, writes one action-log line and no reflog
      entry; switching HEAD, committing or resetting never changes the default branch.
- [ ] The default branch survives a share link round trip and Undo/Redo; an old share link
      without the field restores with the documented fallback (`main`, else checked-out, else
      first branch).
- [ ] Pure logic (default-branch resolution/fallback and the delete guard, where it can live in
      `commonMain`) is covered by commonTests.
- [ ] ADR 0005 (remote operations model) is amended (or a new ADR written) to record the
      default-branch concept, its snapshot field and the clone rule; the BC README's "Clone"
      entry and ubiquitous language ("Default branch") and the user manual's clone and Refs
      sections are updated.
- [ ] Full verification build passes (`sh gradlew allTests jsBrowserProductionWebpack jvmJar
      asciidoctor --warning-mode all`), and the scenarios above plus the CLAUDE.md smoke test run
      in a real browser (headless Chromium/Playwright) with no new console errors.

## Notes
- Relevant code: clone in `graph/RemoteOps.kt` / `GitGraph.kt` (checked-out branch of the clone),
  `GitGraph.deleteBranch` / `deleteRef`, branch rename, `scenario/GraphSnapshot.kt`
  (`RepoSnapshot`), Refs tab markup in `src/commonMain/resources/index.html` and its handlers in
  `App.kt`, reflog message `Reflog.clone`.
- Snapshot change: keep it backward compatible (optional field with fallback) like
  `RepoSnapshot.reflog` (ADR 0011).
- Port 9090 may be taken by another process during verification; use another port or static
  serving of the webpack output.

## Outcome
Repos have an explicit default branch (`GitGraph.defaultBranch`, initially `main`, snapshot field `RepoSnapshot.defaultBranch`, optional, serialized in `ScenarioSerializer`). Clone (`buildCloneSnapshot`) checks out the origin's default branch. Refs tab: "Set as default branch" select/button (undoable via `doWhenGuardedButtonClicked`, one action-log line, no reflog) and a `Default branch: <name>` label refreshed by `updateBranchSelects`. Delete of the default branch is refused (`deleteBranchProblem`, dialog, no undo entry). Pure logic in `src/commonMain/kotlin/refs/DefaultBranch.kt` with 5 commonTests. ADR 0005 amended, BC README and manual updated.
Verification: `sh gradlew allTests jsBrowserProductionWebpack jvmJar asciidoctor` green. Headless Chromium smoke: with `feature` checked out in the origin, the clone is on `main` (log `on main at m1`); set default -> label updates; delete default refused with message; no console errors.
Note: the app has no branch rename, so "rename follows" has no code path yet (recorded in ADR/README). Detached-origin and a clone after set-default were covered by logic (clone picks `defaultBranch`), not separately browser-tested.
