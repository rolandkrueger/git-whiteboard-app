---
id: git-canvas-r8kx4
title: Complete the console action log - every graph and repo action writes one Git-command-style line, so the browser console shows the full history of what happened
status: done
type: feature
context: git-canvas
created: 2026-12-01
completed: 2026-12-01
depends_on: []
blocks: []
tags: [logging, console]
related_adrs: [0005, 0006]
related_research: []
prior_art: []
---

## Why
A few actions already write to the browser console (branch creation, checkout, rebase, `HEAD moved to`, `Remove lost commit`), but most do not (commit, merge, reset, tags, cherry-pick, revert, push/fetch/pull, conflict Continue/Abort, clone, ...), and no line says which repo it belongs to. The builder wants the console log to be a complete, readable record of what was done to the Git graphs: useful for retracing a training session or demo and for reproducing bugs.

## What
Introduce a single **action log** (ubiquitous language: *Action log*, *Action log line*). Every user action that changes a graph or the set of repos writes **exactly one** line to the browser console, in the style of the matching Git command, prefixed with the repo name and followed by the result:

    [my-repo] git commit -> m2 on main
    [my-repo] git checkout -b feature -> feature at m2 (short code f)
    [my-repo] git merge --no-ff feature -> merge commit m4 (parents m3, f2)
    [my-repo] git reset --hard m1 -> main at m1 (lost: m2, m3)
    [my-repo-clone] git push -> rejected (non-fast-forward)
    [my-repo] git merge feature -> CONFLICT, merge pending (Continue / Abort)

Builder decisions (2026-12-01):

- **Format:** Git command + result, repo name in square brackets as prefix. Successful actions via `console.log`; **refused actions** (pending-conflict guard `Resolve the conflict first...`, push rejected, invalid branch/tag name, unknown commit id, revert of a merge commit, nothing to merge, unavailable remote, ...) via `console.warn` with the refusal reason as result.
- **Scope - logged:** every Git operation on the control panel or the canvas:
  - Commits tab: add commit, amend, toggle conflict marker, cherry-pick, revert, checkout commit, GC, clear graph.
  - Refs tab: add/checkout/delete/reset branch, add/checkout/delete tag.
  - Merge/Rebase tab: merge (incl. `--no-ff`), rebase, Continue, Abort.
  - Remote tab: push in all push modes (normal, `--force`, `--force-with-lease`), fetch, pull, pull `--rebase`.
  - Canvas: checkout by double-clicking a commit or branch/tag label.
  - Repo-level actions, which have no Git equivalent and use a descriptive command word in the same shape (e.g. `[my-repo] add repo`, `[my-repo-clone] git clone my-repo -> origin -> my-repo`, `[old] rename repo -> new`, `restore from share URL -> 2 repos`).
  - The result says what changed in the graph: new commit ids, where branches/HEAD now point, commits that became lost or were removed by GC, a merge/rebase entering or leaving the pending conflict state, tracking refs updated by fetch.
- **Scope - not logged:** pure UI actions (pan, wheel zoom, dragging repo regions, switching tabs, collapsing the panel, activating a repo by clicking its region, the `Share` button beyond its existing message).
- **One line per user action:** composite operations log once at the command level. For example, `pull` writes one line covering fetch + merge/rebase, and the internal `merge`/`rebase` calls do not log again. Re-layout rebuilds and snapshot restores replay internal operations and must not produce log lines (the restore writes its single `restore from share URL` line).
- **Unify the existing lines:** the ad-hoc `console.log` calls in `GitGraph.kt` (`Initialize a new Git graph...`, `Adding branch...`, `Checking out...`, `Rebase ... onto ...`, `Remove lost commit...`) and `Branches.kt` (`HEAD removed from`, `HEAD moved to`) are removed or replaced by the action log. The existing `console.warn` calls for URL decoding / clipboard / serializer failures stay as they are (technical errors, not graph actions).
- **Structure:** one small logging helper (e.g. `graph/ActionLog.kt` with `ok(repo, command, result)` / `refused(repo, command, reason)`) that formats the line, so the format lives in one place. Call sites: the command layer (`App.kt` handlers, the double-click checkout handlers in `GitGraph`, `RemoteOps`), not deep inside the graph primitives.

## Acceptance criteria
- [ ] An action log helper formats every line as `[<repo>] <command> -> <result>`; success lines use `console.log`, refusals use `console.warn`.
- [ ] Each action listed under "Scope - logged" writes exactly one line with the repo prefix (checked by running each action once in the browser and reading the console).
- [ ] Commit-creating actions (commit, amend, cherry-pick, revert, merge commit, rebase replay, pull) name the new commit id(s) and the branch/HEAD they landed on.
- [ ] Ref-moving actions (checkout, reset, fast-forward merge, push, fetch, delete branch/tag, GC) name the new position of the moved ref(s) and any commits that became lost or were removed.
- [ ] A merge/rebase/pull that stops on a conflict logs the pending state; Continue and Abort each log their outcome.
- [ ] Refused actions (at least: pending-conflict guard, push rejected, invalid branch name, unknown commit id, unavailable remote) write one `console.warn` line with the refusal reason, and the graph stays unchanged.
- [ ] `pull` writes a single line (no extra lines from its internal fetch/merge/rebase); a growth re-layout rebuild and a share-URL restore produce no per-operation lines (the restore logs one summary line).
- [ ] Pan, zoom, region drag, tab switch and panel collapse produce no action log lines.
- [ ] The old ad-hoc lines (`HEAD moved to`, `HEAD removed from`, `Checking out`, `Adding branch`, `Remove lost commit`, `Initialize a new Git graph`, `Rebase ... onto ...`) no longer appear; `grep -rn "console.log" src/jsMain/kotlin` shows only the action log helper and the existing Share clipboard message.
- [ ] User manual (`manual.adoc`) gets a short section explaining the console action log (how to open the browser console, line format, that refusals are warnings).
- [ ] git-canvas README: *Action log* added to the ubiquitous language.
- [ ] Full verification build passes (`sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all`) and the CLAUDE.md smoke test shows no new console errors.

## Notes
Builder request (translated from German): "Some actions in the Git graph are already logged to the console. These logs should be completed, so that the console log fully shows what happened in the Git graph."

Existing call sites to replace: `GitGraph.kt` lines ~155, 507, 570, 826, 830, 954; `Branches.kt` lines ~25, 31. Push/fetch/pull results already exist as `RemoteOps.Result(kind, message)` and can feed the log line directly. Double-click checkout goes through `GitGraph.checkoutHandler` / `labelCheckoutHandler`.

The exact Git command spelling per action is left to the worker as long as it reads like the real Git command (e.g. `git branch -d`, `git tag`, `git cherry-pick`, `git revert`, `git gc`, `git rebase --continue`, `git merge --abort`). When git-canvas-m7z8d (squash merge) lands later, it logs `git merge --squash` the same way.

## Outcome
Added `graph/ActionLog.kt` (`ok`/`refused`/`record`/`recordOrRefuse`/`diff`): one line `[<repo>] <command> -> <result>` per action, the result derived by diffing `GitGraph.logState()` before and after. Call sites are the App.kt handlers (guarded buttons now take a command name for the pending-guard refusal), `GitGraph.checkoutLogged` (buttons and canvas double-click; `checkout` now returns a refusal reason or null), and `RemoteOps.push/fetch/pull` (pull logs once via private `doFetch`/`doPull`). Old ad-hoc console.log calls removed; `console.log` now only in ActionLog and the Share message. Manual section "The Console Action Log" and README term added.

Runtime check (headless Chrome, port 9411): commit, amend, branch, invalid branch, tag, checkout, merge conflict + Abort + Continue, up-to-date merge, cherry-pick, revert, toggle marker, rebase, reset, GC, deletes, rename/add/clone repo, push (normal/force/lease incl. rejected), fetch, pull and pull --rebase with conflicts, pending-guard refusals, canvas double-click, share restore: all one line each, no exceptions; region activation and pull internals produce no extra lines. Konva "destroyed shape" warnings appear in the console during graph operations (not from this change).

- [x] [human-eye] Skim the console output of a short session and confirm the lines read well. (ticked 2026-12-13 on builder instruction)
