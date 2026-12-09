---
id: git-canvas-hknw8
title: Make the Reflog tab readable on a projector (entries 1rem bold) and fix the reflog list so older entries can be reached by scrolling
status: doing
type: bug
context: git-canvas
created: 2026-12-09
completed:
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
- [ ] Computed style of a `.reflogEntry` has `font-size` equal to 16px (1rem) and
      `font-weight` of 700 (bold).
- [ ] With 40 or more reflog entries in the active repo, scrolling inside `#reflogList`
      (wheel events in a headless browser, e.g. Playwright `mouse.wheel`) makes the oldest
      entry (`HEAD@{n}` with the highest n) visible; it can then be clicked and becomes
      selected (`is-selected`).
- [ ] After scrolling to the oldest entry, the recovery controls below the list (branch
      name input, Create branch here, Check out, Reset) are still reachable in the panel.
- [ ] Hover/click highlighting of entries still works after the change.
- [ ] Full verification build passes:
      `sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all`;
      no new browser console errors.
- [ ] Reflog entries are comfortably readable on a projector. [human-eye]

## Notes
- Builder decisions (2026-12-09): 1rem bold; the problem is that older entries cannot be
  reached (scrolling broken), not that the list box is too short.
- Same readability direction as git-canvas-q38zx (small panel texts raised to 1rem).
- Playwright/headless Chromium works in this project (see protocol 2026-12-08).
