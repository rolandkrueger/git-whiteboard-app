---
id: git-canvas-kyz2y
title: Fix the reflog highlight - selecting the entry of a lost commit (e.g. HEAD@{5} m6 after an amend) draws no ring around that commit
status: done
type: bug
context: git-canvas
created: 2026-12-09
completed: 2026-12-09
depends_on: []
blocks: []
tags: [reflog, lost-commits, highlight]
related_adrs: [0011]
related_research: []
prior_art: [git-canvas-b5p4g, git-canvas-hbw7k, git-canvas-eakvx]
---

## Why
The Reflog tab exists so a trainer can point at the commit behind a reflog entry, and that matters
most for lost commits ("this commit looks gone, but the reflog still knows it"). The builder reports
that selecting such an entry does not highlight the lost commit. The core teaching moment of the reflog
feature therefore does not work.

## What
In the graph below, selecting the Reflog entry `HEAD@{5}  m6  commit: m6` does not draw the blue
highlight ring around the lost commit `m6`. Reproduce it, find the cause, and fix it so that hovering
or selecting any reflog entry rings its commit, including a lost commit, whenever that commit is
visible on the canvas.

Reproduction (share URL, single repo `my-repo`; open it in the dev server, then open the Reflog tab):

```
http://localhost:9090/#state=H4sIAAAAAAAAE72VTY_aMBCG_0o0vbSVK5Ev2M2pbErVlartqj2uOBgyCVZjG8VmP0D575UddkliYCva5RbbM-88807ibOAeK8WkgCQgIPBRp5Jzpq8zSC4IVLiUCpK7jX26oRwhAf70yayAwOOPPFeoIRkQeGo9F6Wc0bJRulnxGVZWrdn-9cB4SQWmciW0OYkIzG1oU4llpoYPBEom8FYqpi3fgIDaptrFklYoLKhYlSUBjlWB2W1vt1FOZSkrSODdeHDhT74CAaa-S6WvxU_MS1lAktNSoQkXecnmmonnvZo8IwUOkn8QqWngzZFCByk4ghScAylykMI2UtBFCs-C9NFhio7YdBam2EGKjyDZDt6caegwDY8wxf-MpKvVcaL1yCEatYnCLtHwb4km4eXwMj6FiA_dd6ljkv-_TTo8tymBWUXFfIHti5MyAb2paVoV2LrYt10cIlALWelUZvauh5fWNV9C70t2hSNXN_XHk1Ha09U73fUDsuIk5ZcxtpXXYIzRtDCmTAkskGaQbLaKV9aw65ZTGWo6X2C2q2XmU5t_H5car3YOT81eM5S7zZalZSdHpWhhEJoj7z3lKLIPiWfOTbudlG7GAue_5UonHpf3TBReXknuWWc8LT2L2leIOgoVKtyla-l9m4y_fN7EdT_PflN91sRbj05CNGSmWjPEVxS2pfjQCYz3B8Zu0684HblOR_u1Iycw3B8YOoHB_sDACfT3wjLBNKOlwfWhntbT-g94lc9nhgkAAA
```

Decoded state (for orientation): commits `m1..m5`, `m4` (amended to `m4*`), `m6` on lane 0 and its amended copy `m6*` on lane 1 with the **same line position 6**, `z7` on top of `m6`. `m6` and `z7` are lost (`isLostInReflog: true`). Branch `main` is at `m6*` (HEAD attached); `tmp` and `zweig` are at `m4`. The reflog has 12 entries. `HEAD@{1}`, `HEAD@{4}` and `HEAD@{5}` all name `m6`; `HEAD@{0}` is `commit (amend): m6*`.

## Acceptance criteria
- [x] Root cause identified and stated in `## Outcome` (for example: the highlight check, a stale or missing "show lost commits" state in the graph after a share-URL restore, ring placement or z-order, or the amend placing `m6*` on the same row).
- [x] With the reproduction URL loaded and "Show lost commits" on, hovering and selecting `HEAD@{5}` (and `HEAD@{1}`, `HEAD@{4}`) draws the ring around `m6`. Selecting `HEAD@{3}` rings `z7`. Hovering `HEAD@{0}` still rings `m6*`.
- [x] The same holds when the lost commit was created in the running session (commit, amend, then select the reflog entry of the pre-amend commit), not only after a share-URL restore.
- [x] With "Show lost commits" off, a lost commit is not drawn and no ring appears for it (a ring around nothing would be confusing). If this behaviour turns out to be what the builder hit, the fix is to make it obvious instead: for example, the entry row hints that the commit is hidden. Record the choice in `## Outcome`.
- [x] Toggling "Show lost commits" while an entry is selected updates the ring accordingly, so there is no stale ring and no missing ring.
- [x] Full verification build passes (`sh gradlew jvmTest jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all`), and the reproduction plus the CLAUDE.md smoke test are run in a real browser (playwright with headless Chromium worked in earlier tasks), with no new console errors.

## Notes
- Reported by the builder on 2026-12-09 with the URL above ("lost commit m6 is not ringed when I mark HEAD@{5} m6 commit: m6 in the reflog").
- Relevant code: `GitGraph.highlightCommit` (skips lost commits when `showLostCommits` is false), `Commit.isLostInReflog` vs `CommitCircle.isLostInReflog`, the reflog row handlers in `App.kt` (`renderReflog`, mouseenter/mouseleave/click), and how `showLostCommits` is restored per graph after `restoreCanvas` / a share-URL restore (`lostShown[g.repoId]`).
- The "Show lost commits" checkbox state is not part of the share URL, so the builder may have had it either on or off. Test both.

## Outcome
Root cause: `restoreCanvas` (Undo/Redo and the share-URL restore) re-applied the per-repo "show lost commits" state by `repoId`. After a share-URL restore the repos have new ids, so the lookup missed and defaulted to `false`: lost commits were hidden (and, by design, not ringed) while the checkbox still showed "on". Fix: the fallback is now the checkbox state (`App.kt` `restoreCanvas`). Also `GitGraph` now remembers the highlighted commit id and re-applies the ring in `showLostCommits`, so toggling the checkbox with an entry selected adds or removes the ring (no stale/missing ring).

Choice for "Show lost commits" off: unchanged - a lost commit is not drawn and no ring appears (verified in headless Chromium with the repro URL: ring on m6 for HEAD@{5} with checkbox on; ring vanishes together with m6 when toggled off). No row hint added. Full build (jvmTest, webpack, jvmJar, asciidoctor) passes; no console errors.
