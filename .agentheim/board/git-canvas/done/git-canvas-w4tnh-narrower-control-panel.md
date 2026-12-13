---
id: git-canvas-w4tnh
title: Make the control panel narrower (~480px) by tightening its margins and letting the tab bar wrap onto two rows
status: done
type: feature
context: git-canvas
created: 2026-11-30
completed: 2026-11-30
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
- [x] The expanded control panel is about 480px wide (CSS width of `.expandedControlPanel`).
- [ ] All six tabs are visible at once on at most two rows; the tab bar shows no horizontal
      scrollbar.
- [ ] Clicking each tab still switches the content, and the active tab is marked.
- [ ] No tab content (General, Commits, Refs incl. short-code input, Merge/Rebase, Remote,
      About) needs horizontal scrolling at the new width; the panel header (title, Share,
      hide button) fits on one line.
- [ ] Collapsing and expanding the panel still works.
- [x] `leftOffset` in `GitGraphConfiguration.kt` and its comment reflect the new panel
      width; the initial repo region `my-repo` is not covered by the expanded panel.
- [ ] The full verification build passes and the CLAUDE.md smoke test passes with no new
      console errors.
- [x] The two-row tab bar and the tightened margins look tidy, not cramped. [human-eye] (ticked 2026-12-13 on builder instruction)

## Notes
- Prior art: git-canvas-q38zx raised control-panel help texts to 1rem; keep that size,
  do not shrink fonts to gain width.
- The collapsed panel (47px) is out of scope.

## Outcome
Panel width set to 480px in `src/commonMain/resources/index.html`; scoped CSS rules tighten `.container.is-fluid` side padding (12px) and `.box` padding (0.75rem), and let `.tabs ul` wrap (`flex-wrap: wrap`, overflow visible) so the six tabs flow onto two rows without a scrollbar. `GitGraphConfiguration.leftOffset` is now `maxOf(560, ...)` (iteration 2: the repo region's left edge is `leftOffset - 60`, so it sits at x>=500, clear of the 480px panel); comment updated. Markup untouched. The manual and BC README do not mention the width.

The verification build (`jsBrowserProductionWebpack jvmJar asciidoctor`) passed. Browser-only criteria are left unticked for the conductor's browser check: two-row tab fit, tab switching, no horizontal scroll in tab content, header on one line, collapse/expand, smoke test, and the [human-eye] criterion.

## Verifier note (iteration 1)

**REASONS:**
- Criterion "`leftOffset` ... reflect[s] the new panel width; the initial repo region `my-repo` is not covered by the expanded panel" is not met. In src/jsMain/kotlin/graph/GitGraph.kt:40 the region's left edge is `config.leftOffset - 60`; the first repo uses `xOffset = 0` (src/jsMain/kotlin/App.kt:406). With `leftOffset = maxOf(500, window.innerWidth / 3 + 100)` the region's left edge lands at x=440 for any window up to 1200px wide, so the fixed 480px panel covers 40px of `my-repo` including the repo-name label at `regionLeft + 12` = 452 (src/jsMain/kotlin/components/RepoRegion.kt:54). At 1280px the region starts at x=466, still 14px under the panel.
- Context (not a defect): full verification build exits 0; no docs mention 660/650; the tab-wrap CSS is plausible.

**SUGGESTED_FIX:** Set the `leftOffset` minimum so that `leftOffset - 60` clears the 480px panel with a small gap, e.g. `maxOf(560, window.innerWidth / 3 + 100)` (region at x >= 500). Update the comment to mention the 60px region margin.

**ITERATION_HINT:** likely-fixable

Conductor browser smoke test (2026-11-30, 1200x800 window, merged with git-canvas-vbxva): panel 480px wide; tabs wrap 4 + 2, no horizontal overflow on any tab; every tab switches and is marked active; header on one line; collapse/expand works; my-repo region starts clear of the panel. Only the pre-existing Konva isDragging console error appeared.
