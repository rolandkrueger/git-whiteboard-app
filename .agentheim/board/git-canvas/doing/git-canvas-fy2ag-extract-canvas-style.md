---
id: git-canvas-fy2ag
title: Collect the canvas's hard-coded colours, stroke widths and font sizes into one CanvasStyle object, with no visible change, as groundwork for a high-contrast mode
status: doing
type: refactor
context: git-canvas
created: 2026-12-09
completed:
depends_on: []
blocks: [git-canvas-q931w]
tags: [high-contrast, accessibility, projector, style]
related_adrs: []
related_research: []
prior_art: [git-canvas-hknw8]
---

## Why
A trainer fears that a projector washes out the canvas colours, so that, for example,
remote-tracking labels are hard to recognise. A switchable high-contrast mode
(git-canvas-q931w) needs one place that decides how the canvas is drawn. Today hex values,
stroke widths and font sizes are spread over `CommitLabel`, `CommitCircle`, `LabelConnector`,
`CommitEdge`, `CommitIdLabel`, `GitGraph` (selection and conflict rings), `App.kt` (canvas
overlay) and `BranchColors`.

## What
- Introduce a `CanvasStyle` (name may vary) that holds every visual constant the Konva canvas
  uses: label fills/borders/text colours per label kind (branch, remote-tracking, tag, HEAD),
  lost-commit look, commit circle stroke and ID text colour, the branch colour palette, edge
  and connector colours/widths, selection and conflict ring colours/widths, font sizes.
- Components read the active style when they render instead of using literals.
- The style can be switched at runtime and all repos re-render with it (the mechanism the
  high-contrast toggle will use). Only the `Standard` style exists after this task.
- Write an ADR: canvas styling is a view setting outside the graph model (not part of
  snapshots, undo/redo, the action log or share links); components get their look from the
  active `CanvasStyle`; a style switch re-renders all repos.

## Acceptance criteria
- [ ] No hex colour literal is left in `src/jsMain/kotlin/components/` or in the canvas
      drawing code of `GitGraph.kt`/`App.kt`; they come from the style object (grep-checkable).
- [ ] `BranchColors` takes its palette from the active style.
- [ ] A runtime style switch re-renders every repo (commits, edges, all label kinds, lost
      commits, selection/conflict rings) without losing positions, lost flags or labels.
- [ ] With the `Standard` style the canvas looks the same as before (smoke-test screenshots
      before/after of a scenario with branches, a remote-tracking label, a tag, detached
      HEAD, a lost commit and a pending conflict).
- [ ] ADR written as described in "What".
- [ ] Full verification build passes and the CLAUDE.md smoke test shows no new console errors.

## Notes
- Builder decisions (2026-12-09 modeling session): canvas first, control panel later
  (git-canvas-hjg4q); setting remembered in `localStorage`; a checkbox is enough (no
  keyboard shortcut); in high-contrast mode commits use a dedicated accessible palette.
- Keep the change narrow: no visual tweaks here, those belong to git-canvas-q931w.
