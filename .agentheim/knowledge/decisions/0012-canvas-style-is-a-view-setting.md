---
id: "0012"
title: Canvas styling is a view setting held in CanvasStyle
status: accepted
date: 2026-12-09
scope: git-canvas
related_tasks: [git-canvas-fy2ag, git-canvas-q931w]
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
   `BranchColors` takes its palette and HEAD colour from the active style. Stroke widths and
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
