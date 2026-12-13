---
id: git-canvas-vz9ep
title: In high-contrast mode, draw commit IDs on an opaque plate like in standard mode, so long IDs stay readable
status: done
type: feature
context: git-canvas
created: 2026-12-13
completed: 2026-12-13
depends_on: []
blocks: []
tags: [high-contrast, canvas-style, commit-id, readability]
related_adrs: ["0012"]
related_research: []
prior_art: [git-canvas-q931w, git-canvas-tfgbj]
---

## Why
In high-contrast mode the commit-ID text sits directly on the coloured commit fill, with no
plate behind it (`CanvasStyle.HighContrastStyle`: `commitIdBoxFill`/`commitIdBoxBorder` =
`"transparent"`, border width 0; ADR 0012: "the ID plate is dropped"). This works for short IDs.
Longer IDs are wider than the circle, for example rebased copies `z3*` or squash range IDs
`z3*(z3,z2)`. Their text then runs across the thick dark circle border and onto the canvas
background, and on fills like vermillion the black text is hard to read (builder screenshot,
2026-12-13). Standard mode does not have this problem because the ID sits on a white plate.

## What
- `HighContrastStyle` gets an ID plate again: opaque white fill (`#FFFFFF`, as the HC tag and
  remote-tracking labels use), an ink (`HighContrast.INK`) border of 2 px, and the existing
  corner radius.
- The plate is fully opaque in high-contrast mode. `CommitIdLabel` currently hard-codes
  `opacity = 0.8`, so make opacity a `CanvasStyle` field (`commitIdBoxOpacity`): standard mode
  keeps 0.8, high contrast uses 1.0.
- On the white plate the ID text is ink in high-contrast mode, regardless of the commit fill.
  `commitIdTextFor` for HC returns `HighContrast.INK`. Remove `HighContrast.idTextFor` and its
  test only if nothing else uses them; otherwise leave them.
- The ID text stays bold in high-contrast mode.
- Standard mode is unchanged.
- Amend ADR 0012: the high-contrast style keeps an ID plate (white, ink border, opaque, ink
  text) instead of dropping it, and give the reason (long IDs overflow the circle). Update the
  git-canvas README "Canvas style" entry ("per-fill ID text colour" no longer applies).

## Acceptance criteria
- [x] In high-contrast mode, `CanvasStyle.HighContrastStyle` has `commitIdBoxFill` = `#FFFFFF`,
      `commitIdBoxBorder` = `HighContrast.INK`, `commitIdBoxBorderWidth` = 2 and
      `commitIdBoxOpacity` = 1.0. Standard mode keeps `#FFF`, `black`, 1 and 0.8.
- [x] `CommitIdLabel` reads the plate opacity from `CanvasStyle.active` (no hard-coded 0.8).
- [x] In high-contrast mode the commit-ID text colour is `HighContrast.INK` for every commit
      fill, including the HEAD/ink-filled commits and lost commits.
- [x] A commonTest asserts that ink on the white plate has a contrast ratio of at least 7:1
      (WCAG AAA) via `Contrast`.
- [x] Standard mode renders pixel-identically to before (screenshot comparison at batch start
      vs. after, same scenario).
- [x] ADR 0012 and the git-canvas README "Canvas style" entry describe the HC ID plate.
- [x] `sh gradlew allTests jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all`
      succeeds, and `try-it-out/` is refreshed via `sh gradlew updateTryItOut`.
- [ ] In high-contrast mode, short IDs (`m1`), rebased copies (`z3*`) and squash range IDs
      (`z3*(z3,z2)`) are clearly readable on every palette colour, also where the plate extends
      past the circle. [human-eye]

## Notes
- Screenshot from the builder: HC commit with vermillion fill (`#D55E00`), label `z3*(z3,z2)`,
  where the text overlaps the black circle border.
- Prior art: git-canvas-q931w introduced the HC canvas and dropped the plate; git-canvas-tfgbj
  is the most recent HC label tweak.
- Lost commits in HC have a background-coloured fill and a dashed border; ink text on the white
  plate stays readable there too.

## Outcome
HC commit IDs now sit on an opaque white plate (2 px ink border, ink bold text) via new `CanvasStyle.commitIdBoxOpacity` (standard 0.8, HC 1.0); `CommitIdLabel` reads it. `HighContrast.idTextFor` and its per-fill test were removed; added `HighContrast.ID_PLATE` and a 7:1 contrast test. ADR 0012 amended, README updated. Full build + allTests green; `try-it-out/` refreshed.
Standard mode: baseline vs after screenshots (rebased and squash scenarios) are byte-identical (`cmp`).
Screenshots for the [human-eye] check (HC shows m1, `z4*`/`z5*`, lost z4/z5; the HC squash shot shows the squash range ID):
- /private/tmp/claude-501/s/774186810162/scratchpad/vz9ep/new-rebased-hc.png
- /private/tmp/claude-501/s/774186810162/scratchpad/vz9ep/new-squash-hc.png
- before: /private/tmp/claude-501/s/774186810162/scratchpad/vz9ep/base-rebased-hc.png, /private/tmp/claude-501/s/774186810162/scratchpad/vz9ep/base-squash-hc.png
Key files: src/jsMain/kotlin/components/CanvasStyle.kt, CommitIdLabel.kt, src/commonMain/kotlin/style/HighContrast.kt.
