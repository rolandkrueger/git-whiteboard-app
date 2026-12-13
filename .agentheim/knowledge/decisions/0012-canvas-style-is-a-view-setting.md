---
id: "0012"
title: Canvas styling is a view setting held in CanvasStyle
status: accepted
date: 2026-12-09
scope: git-canvas
related_tasks: [git-canvas-fy2ag, git-canvas-q931w, git-canvas-hjg4q, git-canvas-vz9ep]
related_research: []
---

# ADR 0012: Canvas styling is a view setting held in CanvasStyle

## Status

Accepted. Prepares the high-contrast mode (git-canvas-q931w).

## Context

Colours, stroke widths and font sizes of the canvas were literals spread over the components,
`GitGraph`, `App.kt` and `BranchColors`. A projector can wash out colours, so a switchable
high-contrast look needs one place that decides how the canvas is drawn.

## Decision

1. `components/CanvasStyle.kt` holds every visual constant of the Konva canvas. Only the
   `Standard` style exists so far; `CanvasStyle.active` is the style in force.
2. Components read `CanvasStyle.active` when they build their shapes. No hex or rgba literal
   remains in `components/` or in the canvas drawing code of `GitGraph.kt` / `App.kt`;
   `BranchColors` always hands out the Standard palette and HEAD colour: colours stored in the model never depend on the active style. Stroke widths and
   font sizes are style fields too (commit circle, badges, ID box, labels, region border and
   header texts, origin connector). Not in the style by design: `"transparent"` (the region's
   no-fill value) and the fixed geometry (radii, offsets, `CommitIdLabel` font fitting), which
   are structure, not look.
   This rule is **prose-only, unenforced** (builder decision 2026-12-09, ADR-0059): no lint or
   build check guards it; reviewers and verifiers check it by grep.
3. The style is a view setting outside the graph model: it is not part of snapshots, undo/redo
   history, the action log or share links.
4. A style switch is the top-level function `switchCanvasStyle(style)` in `App.kt` (it calls
   `CanvasStyle.switchTo`, then `applyCanvasStyle`). It re-renders all repos by running the
   existing whole-canvas restore (`restoreCanvas`) on the current state, without creating an
   undo entry. Positions, lost flags, labels and pending conflicts are preserved. The reflog
   selection is view state too: `applyCanvasStyle` keeps it, rebinds the reflog list to the
   rebuilt graph and redraws the selection ring in the new style (Undo/Redo still reset it).

## Consequences

- Colours already stored per branch in a snapshot are not recomputed by a switch; a style that
  needs another commit palette must map them at render time (decided in git-canvas-q931w).
- The persisted setting (`localStorage`) and the checkbox belong to git-canvas-q931w.

## Amendment (git-canvas-q931w): high-contrast style

- `CanvasStyle.HighContrastStyle` is the second style. Pure colour data (WCAG `Contrast`, the
  Okabe-Ito based `HighContrast.commitPalette`, the four `LabelLook`s) lives in `commonMain`
  (`style/`) so commonTests can check contrast ratios and that label kinds differ in a non-hue
  property; `CanvasStyle` (jsMain) reads from it.
- Colours stored per branch in snapshots stay untouched; the style maps them at render time via
  `commitFillFor` (standard HEAD colour -> ink; position in the standard palette -> same position in the high-contrast one).
  The commit-ID text colour is derived per fill (`commitIdTextFor`), and the ID plate is dropped.
- Label kinds are `LabelLook`s (fill, text, border, dash, corner radius) instead of single colours.
- The choice is remembered in `localStorage` (`ui/ViewSettingStore`, the only storage access;
  failures read as standard mode) and applied before the first repo is drawn. The General-tab
  checkbox calls `switchCanvasStyle`. It stays out of snapshots, undo, the action log and links.

## Amendment (git-canvas-hjg4q): the control panel follows the same setting

- The one `High contrast` checkbox also styles the Bulma control panel and dialogs. `switchCanvasStyle`
  and the startup restore call `applyPanelContrast`, which toggles the class `high-contrast` on `<body>`;
  the CSS lives in the `<style>` block of `index.html`, scoped under that class. There is no second
  setting and no extra storage.
- The panel CSS is outside the "no visual literals outside CanvasStyle" rule, which concerns the Konva canvas.
- Standard mode is untouched: without the class no new rule applies.

## Amendment (git-canvas-vz9ep): the high-contrast style keeps an ID plate

- Supersedes "the ID plate is dropped" and the per-fill ID text colour of the q931w amendment. Reason: long IDs
  (rebased copies `z3*`, squash range IDs `z3*(z3,z2)`) are wider than the circle, so text drawn straight on the fill
  ran over the thick border onto the canvas background and was hard to read on fills such as vermillion.
- `HighContrastStyle` draws the ID on an opaque white plate (`HighContrast.ID_PLATE`) with a 2 px ink border and ink
  bold text, whatever the circle fill. The plate opacity is the style field `commitIdBoxOpacity` (standard 0.8,
  high contrast 1.0); `CommitIdLabel` reads it instead of a hard-coded value. `HighContrast.idTextFor` is removed.
- Standard mode is unchanged. Still a draw-time mapping only: nothing leaks into snapshots or share links.
