---
id: git-canvas-nyxqb
title: A newly created branch gets the first palette colour not used by any live branch on the canvas, so branches stop sharing colours after a share-link restore
status: doing
type: bug
context: git-canvas
created: 2026-12-13
completed:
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
- [ ] A commonTest covers the pure selection: the first unused colour in palette order; a gap
      in the middle is reused; when the palette is exhausted it falls back to cycling and still
      returns a palette colour.
- [ ] Load a share link whose repo has `main` plus one more branch, then create a new branch.
      The new branch's stored `commitColor` differs from every existing branch colour on the
      canvas.
- [ ] In a fresh session without a link, the first branches get the same colours as today (the
      palette in order), so existing demos look unchanged.
- [ ] With two repos (origin and clone), a branch created in the clone does not take a colour
      used by a branch in the origin.
- [ ] Stored colours stay Standard-palette colours in high-contrast mode (ADR 0012).
- [ ] The git-canvas README describes the colour-selection rule.
- [ ] `sh gradlew allTests jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all`
      succeeds, and `try-it-out/` is refreshed via `sh gradlew updateTryItOut`.

## Notes
- Undo/redo and a share-link restore do not call `nextColor()`. They restore stored colours as
  they are, and that stays so.
- If git-canvas-tjjx3 lands first, its DWIM path no longer calls `nextColor()`. Both tasks touch
  `GitGraph.kt` and the git-canvas README, so merge them one after the other.
