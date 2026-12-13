---
id: git-canvas-nyxqb
title: A newly created branch gets the first palette colour not used by any live branch on the canvas, so branches stop sharing colours after a share-link restore
status: done
type: bug
context: git-canvas
created: 2026-12-13
completed: 2026-12-13
depends_on: []
blocks: []
tags: [branch-colors, share-link, restore]
related_adrs: ["0012"]
related_research: []
prior_art: [git-canvas-tjjx3]
---

## Why
`BranchColors.nextColor()` is an app-wide counter that is not restored with a share link (or by
undo/redo). After a link is loaded it starts again at palette slot 0, so the next branch the
builder creates gets the colour of `main` or another existing branch. Two branches then look
alike on the canvas, which defeats the purpose of branch colours in a training demo. Found while
capturing git-canvas-tjjx3 (DWIM tracking branch inherits the `origin/<name>` colour).

## What
- New branches pick their colour from the Standard palette as **the first colour in palette
  order that no live branch uses anywhere on the canvas**. "Live branch" means a local branch or
  remote-tracking branch (`origin/<name>`) in any repo. Checking all repos keeps a branch's
  colour unique when it is later pushed to, or fetched from, another repo.
- If every palette colour is already in use, fall back to cycling, as today.
- This applies to every `nextColor()` caller: "create branch" (`GitGraph.kt:602`,
  `GitGraph.kt:1361`) and a new repo's initial `main` (`GitGraph.kt:253`). The DWIM
  tracking-branch path inherits `origin/<name>`'s colour after git-canvas-tjjx3 and does not use
  this rule.
- The HEAD colour is not a palette colour and is unaffected.
- Keep the selection logic pure and unit-testable (for example in `commonMain`: given the palette
  and the set of used colours, return the colour), with the `jsMain` side only collecting the
  used colours from all `GitGraph`s.

## Acceptance criteria
- [x] A commonTest covers the pure selection: the first unused colour in palette order; a gap
      in the middle is reused; when the palette is exhausted it falls back to cycling and still
      returns a palette colour.
- [x] Load a share link whose repo has `main` plus one more branch, then create a new branch.
      The new branch's stored `commitColor` differs from every existing branch colour on the
      canvas.
- [x] In a fresh session without a link, the first branches get the same colours as today (the
      palette in order), so existing demos look unchanged.
- [x] With two repos (origin and clone), a branch created in the clone does not take a colour
      used by a branch in the origin.
- [x] Stored colours stay Standard-palette colours in high-contrast mode (ADR 0012).
- [x] The git-canvas README describes the colour-selection rule.
- [x] `sh gradlew allTests jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all`
      succeeds, and `try-it-out/` is refreshed via `sh gradlew updateTryItOut`.

## Notes
- Undo/redo and a share-link restore do not call `nextColor()`. They restore stored colours as
  they are, and that stays so.
- If git-canvas-tjjx3 lands first, its DWIM path no longer calls `nextColor()`. Both tasks touch
  `GitGraph.kt` and the git-canvas README, so merge them one after the other.

## Outcome
`BranchColors.nextColor()` now delegates to the pure `style/BranchColorSelection.pick` (first unused Standard-palette colour, cycling by the old counter when exhausted). `App.kt` sets `BranchColors.usedColorsProvider` to the union of `GitGraph.branchColors()` (local + remote-tracking, no HEAD) over all graphs. Tests: `src/commonTest/kotlin/style/BranchColorSelectionTest.kt` (4). Stored colours remain Standard palette (selection reads `CanvasStyle.Standard`).

Runtime evidence (headless Chrome, built try-it-out, `saveAsLinkButton` hash decoded):
- Fresh session, branches f1,f2,f3: main #A081EF, f1 #E39695, f2 #C1AE7C, f3 #067BC2 (palette order, as before).
- Branch f1, save link, reload (counter reset), create g: g #C1AE7C, distinct from main #A081EF and f1 #E39695.
- Origin has main #A081EF + feature #E39695; clone, then branch `other` in clone: #C1AE7C (not an origin colour).
- A second new repo's initial main takes the next unused colour, same as the old counter in the common case (not separately exercised in the browser).
Full build `allTests jsBrowserProductionWebpack jvmJar asciidoctor` exit 0; `assembleSite updateTryItOut` exit 0.
