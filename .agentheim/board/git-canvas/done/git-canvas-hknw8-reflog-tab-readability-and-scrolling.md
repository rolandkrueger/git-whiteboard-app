---
id: git-canvas-hknw8
title: Make the Reflog tab readable on a projector (entries 1rem bold) and fix the reflog list so older entries can be reached by scrolling
status: done
type: bug
context: git-canvas
created: 2026-12-09
completed: 2026-12-09
depends_on: []
blocks: []
tags: [control-panel, readability, ui, reflog]
related_adrs: [0011]
related_research: []
prior_art: [git-canvas-b5p4g, git-canvas-q38zx, git-canvas-w4tnh]
---

## Why
In trainings the control panel is shown on a projector. The reflog entries on the Reflog tab
are hard to read there: `.reflogList` uses 0.8rem in normal weight. Also, once the reflog
grows, the older entries cannot be reached: the list does not scroll, even though the reflog
model keeps every entry (no cap in `src/commonMain/kotlin/reflog/Reflog.kt`).

## What
- **Readability:** reflog entries (`.reflogEntry` in `#reflogList`) are rendered at the
  standard panel body size **1rem** and **bold**. The monospace font family may stay.
  Long entries keep wrapping inside the 480px panel; no horizontal scrolling.
- **Scrolling bug:** with a long reflog, every entry down to the oldest can be reached by
  scrolling the list with mouse wheel and touchpad. The list is currently styled
  `max-height: 60vh; overflow-y: auto` inside the `overflow: auto` expanded control panel,
  yet scrolling does not work in practice. Find the actual cause in the browser before
  fixing (candidates: nested scroll containers, the panel's height/overflow, event handling
  on the canvas or panel) rather than guessing.
- The rest of the tab (help text, branch/checkout/reset controls below the list) stays
  reachable and usable.

## Acceptance criteria
- [x] Computed style of a `.reflogEntry` has `font-size` equal to 16px (1rem) and
      `font-weight` of 700 (bold).
- [x] With 40 or more reflog entries in the active repo, scrolling inside `#reflogList`
      (wheel events in a headless browser, e.g. Playwright `mouse.wheel`) makes the oldest
      entry (`HEAD@{n}` with the highest n) visible; it can then be clicked and becomes
      selected (`is-selected`).
- [x] After scrolling to the oldest entry, the recovery controls below the list (branch
      name input, Create branch here, Check out, Reset) are still reachable in the panel.
- [x] Hover/click highlighting of entries still works after the change.
- [x] Full verification build passes:
      `sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all`;
      no new browser console errors.
- ~~Reflog entries are comfortably readable on a projector.~~ [human-eye, dropped 2026-12-13: projector check no longer required, high-contrast mode covers projector readability]

## Notes
- Builder decisions (2026-12-09): 1rem bold; the problem is that older entries cannot be
  reached (scrolling broken), not that the list box is too short.
- Same readability direction as git-canvas-q38zx (small panel texts raised to 1rem).
- Playwright/headless Chromium works in this project (see protocol 2026-12-08).

## Outcome
`.reflogList` is now 1rem bold (computed 16px / 700). Investigated in headless Chromium with 46 entries: wheel scrolling of the list itself worked, but with `max-height: 60vh` the list's bottom edge and scrollbar sat below the viewport (list bottom 805px in an 800px window), so the outer panel scrolled/chained and the end of the list was hard to reach. Fix: `max-height: 40vh` so list plus recovery controls fit the viewport, and `overscroll-behavior: contain` so the list scrolls to its end before the panel moves. Verified: oldest entry (HEAD@{45}) reachable by wheel, clickable and `is-selected`, recovery controls visible, no console errors. Change is in `src/commonMain/resources/index.html`. Note: the dev server serves JVM-processed resources, so run `jvmProcessResources` before `run` to see HTML changes. `[human-eye]` projector check left for the user.
