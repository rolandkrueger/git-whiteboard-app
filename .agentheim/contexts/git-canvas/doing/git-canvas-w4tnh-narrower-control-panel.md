---
id: git-canvas-w4tnh
title: Make the control panel narrower (~480px) by tightening its margins and letting the tab bar wrap onto two rows
status: doing
type: feature
context: git-canvas
created: 2026-11-30
completed:
depends_on: []
blocks: []
tags: [control-panel, ui, layout]
related_adrs: []
related_research: []
prior_art: [git-canvas-q38zx, git-canvas-r6szj]
---

## Why
The expanded control panel is 660px wide and covers a large part of the canvas, which is
where the actual training content (the commit graphs) lives. Most of that width is padding:
the panel content sits in Bulma's `container is-fluid` (generous side padding) and a `box`
(another layer of padding). The only element that genuinely needs the full width today is
the tab bar with its six tabs (General, Commits, Refs, Merge/Rebase, Remote, About).

## What
- Reduce the expanded control panel width from 660px to about **480px**
  (`.expandedControlPanel` in `src/commonMain/resources/index.html`).
- Shrink the horizontal margins/paddings inside the panel (`container is-fluid`, `box`,
  and similar wrappers) so the content uses the narrower width efficiently.
- Let the tab bar wrap onto **two rows** (e.g. 3 + 3 tabs) instead of needing a single wide
  row. Bulma's `.tabs` is `nowrap` with horizontal scrolling by default; override that for
  this tab bar (e.g. `flex-wrap: wrap` on its `ul`). The active-tab styling set by
  `UiControl.kt` (`is-active` on the `li`) must keep working and remain clearly visible.
- `GitGraphConfiguration.leftOffset` (`maxOf(650, ...)`, commented as keeping the first
  repo region clear of the 660px panel) must be adjusted to the new panel width so the
  first repo region still starts clear of the panel, without leaving a needlessly large gap.

## Acceptance criteria
- [ ] The expanded control panel is about 480px wide (CSS width of `.expandedControlPanel`).
- [ ] All six tabs are visible at once on at most two rows; the tab bar shows no horizontal
      scrollbar.
- [ ] Clicking each tab still switches the content, and the active tab is marked.
- [ ] No tab content (General, Commits, Refs incl. short-code input, Merge/Rebase, Remote,
      About) needs horizontal scrolling at the new width; the panel header (title, Share,
      hide button) fits on one line.
- [ ] Collapsing and expanding the panel still works.
- [ ] `leftOffset` in `GitGraphConfiguration.kt` and its comment reflect the new panel
      width; the initial repo region `my-repo` is not covered by the expanded panel.
- [ ] The full verification build passes and the CLAUDE.md smoke test passes with no new
      console errors.
- [ ] The two-row tab bar and the tightened margins look tidy, not cramped. [human-eye]

## Notes
- Prior art: git-canvas-q38zx raised control-panel help texts to 1rem; keep that size,
  do not shrink fonts to gain width.
- The collapsed panel (47px) is out of scope.
