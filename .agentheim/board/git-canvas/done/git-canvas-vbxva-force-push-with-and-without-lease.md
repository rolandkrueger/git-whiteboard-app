---
id: git-canvas-vbxva
title: Add force push, both plain --force and --force-with-lease
status: done
type: feature
context: git-canvas
created: 2026-11-25
completed: 2026-11-30
depends_on: []
blocks: []
tags: [captured, remote, push, force-push]
related_adrs: [0005]
related_research: []
prior_art: [git-canvas-w3ndg, git-canvas-rx1y3]
---

## Why
Force push is the classic way to lose a colleague's commits. Showing it next to `--force-with-lease` makes the case for the lease variant visible.

## What
Add a **push mode** to `Push` (ubiquitous language: *Force push*, *Force push with lease*; events *ForcePushed*, *ForcePushRejected*). Builds on `RemoteOps.push` (ADR 0005 decision 6, amended 2026-11-29).

- **UI:** a small select `pushModeSelect` on the Remote tab, next to/below the Push/Fetch/Pull buttons, with options `normal` (default), `--force`, `--force-with-lease`. `Push` uses the selected mode, the same way the `rebase` checkbox controls `Pull`. The select is enabled exactly when `Push` is enabled. The mode is UI state only (not in the snapshot, not reset after a push).
- **normal:** unchanged (fast-forward only, `rejected: non-fast-forward - fetch first` + red flash).
- **--force:** skips the fast-forward check. When the push is not a fast-forward, the commits the remote lacks are transferred as usual (`describeMissingCommits` / `receiveCommits`), then the remote branch is moved to the local tip with `moveBranchTo` (remote HEAD follows if that branch is checked out there, as today). The remote's commits that are no longer reachable become lost commits on the remote (existing `calculateLostCommits`; visible/hidden per the remote's lost-commit toggle). Local `origin/<name>` moves to the local tip. Message: `Force-pushed <branch> -> origin/<target> (forced update)`.
- **--force-with-lease:** like `--force`, but first compares the remote branch tip with the local tracking label `origin/<target>` (the "lease"). If they differ - including when the remote branch exists but there is no local tracking label - the push is rejected with `rejected: stale info - origin/<target> moved since your last fetch`, the remote region flashes red, and nothing changes. If they match, it behaves like `--force`.
- **Same as normal push in all modes:** a fast-forward reports the normal `Pushed ...` message (no "forced update"); remote branch absent -> created, push -u upstream behaviour; `Everything up-to-date`; detached HEAD, no branch, `remote not available` and the pending-conflict guard (`Resolve the conflict first: Continue or Abort`, also for a pending remote) are refused exactly as now.
- **Faithful lease, no `--force-if-includes`:** the lease is checked only against `origin/<target>`, like Git. A plain `Fetch` before a `--force-with-lease` therefore makes the lease pass and still loses the colleague's commits - this is the known pitfall and is explained in the manual, not prevented.
- **Fetch reports forced updates:** when `RemoteOps.fetch` moves an existing `origin/<name>` label to a commit that does not contain the label's old commit (old id not in `ancestorIds(newTip)`), the change text is `forced update origin/<name>` instead of `updated origin/<name>`. The colleague's local branch and HEAD stay untouched, so their commits survive locally.

Demo scenario this must support: repo `my-repo`, clones A and B. B pushes `m2`. A (without fetching) amends/resets and pushes `m3` with `--force-with-lease` -> rejected (stale info). With `--force` -> accepted; `m2` becomes lost on the remote. B fetches -> `Fetched: forced update origin/main`; B's `main` still has `m2`.

## Acceptance criteria
- [ ] The Remote tab has a `pushModeSelect` with options `normal`, `--force`, `--force-with-lease`; `normal` is selected initially; it is disabled whenever `pushButton` is disabled.
- [ ] Mode `normal` behaves exactly as before (non-fast-forward rejected with `rejected: non-fast-forward - fetch first` and a red flash).
- [ ] Mode `--force` on a non-fast-forward push moves the remote branch to the local tip, transfers the missing commits, makes the remote's overwritten commits lost on the remote, moves local `origin/<target>`, and shows `Force-pushed <branch> -> origin/<target> (forced update)`.
- [ ] Mode `--force-with-lease` is rejected with `rejected: stale info - origin/<target> moved since your last fetch` and a red flash of the remote region, with no change in either repo, when the remote tip differs from local `origin/<target>` (or the remote branch exists and there is no local tracking label).
- [x] Mode `--force-with-lease` with a matching lease behaves like `--force`.
- [ ] In both force modes, a fast-forward push, a push creating a new remote branch, and an up-to-date push give the same result and message as mode `normal`.
- [ ] In both force modes, detached HEAD, no remote / remote not available, and a pending conflict on the local or remote repo are refused with the existing messages.
- [ ] `Fetch` reports `forced update origin/<name>` when a tracking label moves to a commit that does not contain its old commit; normal moves still say `updated origin/<name>`. Local branches and HEAD are not moved by fetch.
- [ ] The demo scenario in "What" (lease rejected, force accepted, `m2` lost on the remote, B's fetch says forced update, B's `main` keeps `m2`) works end to end.
- [ ] A graph after a force push round-trips through `Share` (lost commits on the remote stay lost, labels unchanged).
- [x] User manual (`manual.adoc`) `Push` section documents the push modes, both messages, the lost-commit effect on the remote, the fetch-first lease pitfall (and that `--force-if-includes` is not modelled), and the fetch `forced update` message.
- [x] git-canvas README: `Push` entry and `Fetch` entry updated; `ForcePushed` / `ForcePushRejected` added to Key events; `Push` in Key commands notes the push mode.
- [x] `RemoteOps.push` KDoc no longer says "no force push".
- [x] Full verification build passes (`sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all`) and the CLAUDE.md smoke test shows no new console errors.

## Notes
Refined 2026-11-29 (modeling REFINE). Builder decisions: mode select (not extra buttons or checkboxes), faithful Git lease without `--force-if-includes`, fetch reports `forced update`. ADR 0005 amended 2026-11-29 (decision 6 now allows force push; the original "no force push" stays as history).

Implementation hints: extend `RemoteOps.push(local, remote, mode: PushMode = PushMode.NORMAL)` with an enum `PushMode { NORMAL, FORCE, FORCE_WITH_LEASE }`; the lease value is `local.getRemoteBranches().find { it.name == targetName }?.commit?.id` compared with `remoteTip?.id`. `moveBranchTo` is already a plain ref move that recalculates lost commits. For a forced, non-fast-forward transfer `receiveCommits(missing, remoteTip?.swimlane)` may need the local tip's lane (or a new lane) instead, because the remote lane is occupied by the commits being overwritten; the existing occupied-lane shift should handle it, but check the layout visually. Remote-side lost commits are a normal per-repo lost state, so `Share` should need no snapshot change.

Out of scope: `--force-if-includes`, explicit lease values (`--force-with-lease=<ref>:<expect>`), deleting remote branches (`push --delete` / `:branch`), and pushing multiple branches at once.

## Outcome
Added `RemoteOps.PushMode` (NORMAL, FORCE, FORCE_WITH_LEASE) and `push(..., mode)`; fetch reports `forced update origin/<name>`; `pushModeSelect` on the Remote tab (enabled with Push) wired in App.kt; manual and BC README updated. Verification build passes (exit 0). A lease is only checked on non-fast-forward pushes, so fast-forward/new-branch/up-to-date pushes are identical in all modes.

Not verified without a browser (left unticked, conductor to smoke-test): select UI/initial value/disabled state, force/lease behaviours and messages on the canvas, remote lost-commit visuals and layout of force-transferred commits, demo scenario end to end, Share round trip, console errors.

Conductor browser smoke test (2026-11-30): clone of my-repo, divergent commits m2 (clone) and m3 (origin); push normal rejected non-fast-forward; --force-with-lease rejected "stale info - origin/main moved since your last fetch"; --force reported "Force-pushed main -> origin/main (forced update)", remote main moved to m2 and m3 became lost (grey); follow-up normal push "Everything up-to-date". Only the pre-existing Konva isDragging console error appeared. Fetch forced-update message and Share round-trip not exercised in the browser.
