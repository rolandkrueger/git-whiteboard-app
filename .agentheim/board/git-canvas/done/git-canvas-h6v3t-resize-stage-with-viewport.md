---
id: git-canvas-h6v3t
title: Resize the Konva stage with the browser viewport, so the canvas fills the window after browser zoom or window resize
status: done
type: bug
context: git-canvas
created: 2026-12-01
completed: 2026-12-01
depends_on: []
blocks: []
tags: [konva, stage, resize, zoom]
related_adrs: [0003]
related_research: []
prior_art: []
---

## Why
When the user zooms the browser out (Cmd/Ctrl -), the canvas does not grow with the window.
The graphs are cut off at the right and bottom edge of the original canvas size, and the
rest of the window stays blank, even though there is plenty of free space. The same happens
when the browser window is enlarged after the page has loaded. For training and demos on a
projector, zooming out is a common way to fit more of the graph on screen.

## What
Root cause: `startApp()` (`src/jsMain/kotlin/App.kt`) creates the Konva `Stage` once with
`width = window.innerWidth` and `height = window.innerHeight`, and nothing updates the stage
size afterwards. The container div (`.fullscreenCanvas`) already grows to 100% of the viewport
via CSS, but the Konva canvas inside it keeps its initial pixel size. Browser zoom changes the
CSS viewport size and fires a `resize` event on `window`.

Fix: register a `window` `resize` listener that sets the stage's `width`/`height` to the new
`window.innerWidth`/`window.innerHeight` and redraws (`batchDraw`). The existing `Node.width(v)` /
`height(v)` bindings (`konvajs/KonvaBindings.kt`) cover this; add bindings only if the `Stage`
type doesn't expose them.

Out of scope: re-positioning repos or re-computing layout offsets (`GitGraphConfiguration.leftOffset` /
`bottomOffset` are derived from the startup viewport) -- the graphs keep their positions; only
the drawable area changes. Stage pan/zoom (scale, position) must be left untouched.

## Acceptance criteria
- [x] `App.kt` registers a `window` `resize` listener that updates the Konva stage width/height to the current `window.innerWidth`/`window.innerHeight` and redraws the stage.
- [x] After zooming the browser out, `stage.width()`/`stage.height()` equal `window.innerWidth`/`window.innerHeight` and the canvas element fills the whole window (verifiable via browser JS console / DOM inspection).
- [x] Resizing does not change the stage's current scale or position (pan/zoom state is preserved) and does not move repo regions.
- [x] Panning, wheel zoom and clicking a repo region to activate it still work after a resize.
- [x] No new runtime errors in the browser console when resizing or zooming.
- [x] Full verification build passes (`sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all`).
- [x] After browser zoom-out, the graphs are no longer cut off and the canvas visibly uses all available space. [human-eye] (ticked 2026-12-13 on builder instruction)

## Notes
Reported by the builder with a screenshot: zoomed-out window, `my-repo-clone` region cut off at
the bottom edge of the initial canvas size.

## Outcome
Added a `window` `resize` listener in `src/jsMain/kotlin/App.kt` that sets stage width/height to `innerWidth`/`innerHeight` and calls `batchDraw()`; scale and position are not touched. Verified in headless Chrome against the production bundle: viewport 1000x700 -> 1600x1100 grew the canvas element to 1600x1100, no runtime exceptions. Full verification build passed.
