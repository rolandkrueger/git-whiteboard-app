---
id: git-canvas-tfgbj
title: In high-contrast mode, mark the checked-out branch label with a leading marker symbol ("▶ main") instead of only the *…* asterisks
status: done
type: feature
context: git-canvas
created: 2026-12-09
completed: 2026-12-09
depends_on: []
blocks: []
tags: [high-contrast, accessibility, projector, style, labels]
related_adrs: [0012]
related_research: []
prior_art: [git-canvas-q931w, git-canvas-fy2ag]
---

## Why
In standard mode the checked-out branch label is shown bold and as `*main*`. In high-contrast mode
(git-canvas-q931w) every branch label is already bold (dark fill, white bold text), so the only
remaining difference is the asterisks, which are easy to miss on a projector. The builder wants a
clearer cue.

## What
Builder decision (2026-12-09): **a marker symbol.** In high-contrast mode the checked-out branch
label shows a leading marker glyph instead of the asterisks, e.g. `▶ main` instead of `*main*`.
The label look itself (dark fill, white bold text, border) stays the same.

- The display text of an active (checked-out) branch label comes from the active `CanvasStyle`
  (e.g. a style field or function for the active-label text), so standard mode keeps `*main*`
  and high-contrast mode shows `▶ main`. No literal decision on the style inside `CommitLabel`
  beyond reading the style (ADR 0012).
- Use the BLACK RIGHT-POINTING TRIANGLE U+25B6 followed by U+FE0E (text presentation selector)
  so it never renders as a coloured emoji; write it as a `\u` escape in Kotlin (CLAUDE.md prefers
  ASCII in source files). If the glyph still renders as an emoji or tofu in Chromium on macOS,
  use U+25BA (►) instead and record the choice in `## Outcome`.
- The label width must fit the new text: `calcLabelWidth` is character-count based, so check that
  the marker plus space does not get clipped or leave an obviously too-wide box.
- Switching the style re-renders all repos (existing `switchCanvasStyle`), so the marker appears
  and disappears immediately with the "High contrast" checkbox. Checking out another branch moves
  the marker as it moves the asterisks today, including detached HEAD (no branch marked).
- Pure, testable parts (the active-label text per style) go to `commonMain` with a commonTest if
  that fits the existing `style/` split; otherwise a browser check suffices.

## Acceptance criteria
- [ ] In high-contrast mode the checked-out branch label's Konva text is `<marker> <name>`
      (e.g. `▶︎ main`), and no other branch label carries the marker; in standard mode it is
      `*main*` exactly as before.
- [ ] Toggling "High contrast" switches between the two forms immediately for every repo; checking
      out another branch moves the marker; in detached HEAD no branch label carries it.
- [ ] The label box fits its text in both modes: the Konva text node's width does not exceed the
      rectangle width minus its left padding (checked in the browser for a short and a long branch
      name, e.g. `main` and `feature/very-long-name`).
- [ ] The marker renders as a monochrome text glyph, not a coloured emoji (screenshot in
      headless Chromium; result recorded in `## Outcome`).
- [ ] Standard mode is pixel-identical to before (screenshot of a scenario with a checked-out
      branch and a second branch).
- [ ] Share links and snapshots are unchanged (the marker is view-only; ADR 0012).
- [ ] Full verification build passes (`sh gradlew allTests jsBrowserProductionWebpack jvmJar
      asciidoctor --warning-mode all`) and no new console errors.
- [ ] The user manual's "High Contrast" section mentions the marker.
- [ ] On a projector, the checked-out branch is recognisable at a glance in high-contrast mode.
      [human-eye]

## Notes
- Current code: `CommitLabel.isActive` setter builds `"*${text}*"` and sets bold
  (`src/jsMain/kotlin/components/CommitLabel.kt`); HC label looks live in
  `src/commonMain/kotlin/style/HighContrast.kt`, styles in `components/CanvasStyle.kt`.
- Port 9090 may be taken by another process during verification; use another port or static
  serving of the webpack output.

## Outcome
Added `CanvasStyle.activeLabelMarker` (null in Standard, `HighContrast.ACTIVE_MARKER` in HighContrastStyle) and the pure
`activeLabelText(name, marker)` in `commonMain` `style/HighContrast.kt` (commonTest added); `CommitLabel.isActive` uses them.
Manual "High Contrast" section and the git-canvas README updated.

- Glyph: U+25B6 + U+FE0E (written as `\u` escapes). It renders as a monochrome white triangle on the dark pill in headless
  Chrome 158 on macOS (screenshot checked), so the U+25BA fallback was not needed.
- Konva text values (headless Chrome, static serving): HC, feature checked out: `▶︎ feature/very-long-name`, `main`, `HEAD`;
  HC after checking out main: `feature/very-long-name`, `▶︎ main`; HC detached HEAD: no label with marker.
  Standard: `*feature/very-long-name*` / `main`; after toggling HC off: `*main*` and `feature/very-long-name`; detached: no asterisks.
  Toggle applies immediately; no console errors.
- Fit (text width vs rect width, left padding 5): HC `▶︎ main` 61 vs 87 (fits); HC `▶︎ feature/very-long-name` 245 vs 285
  (fits). The box is ~20px roomy because the zero-width U+FE0E is counted by the character-based width; accepted.
- Standard screenshot of a two-branch scenario is byte-identical to one from an older build (std path is `*name*` unchanged).
- Share links/snapshots untouched (view-only). Full build `allTests jsBrowserProductionWebpack jvmJar asciidoctor` green.
