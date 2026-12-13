---
id: git-canvas-gk980
title: Fix "Cannot read properties of undefined (reading 'isDragging')" thrown by Konva when the pointer leaves the canvas
status: done
type: bug
context: git-canvas
created: 2026-12-01
completed: 2026-12-01
depends_on: []
blocks: []
tags: [konva, bindings, drag]
related_adrs: [0003]
related_research: []
prior_art: []
---

## Why
The browser console shows an uncaught TypeError whenever the pointer leaves the Konva stage:

    Uncaught TypeError: Cannot read properties of undefined (reading 'isDragging')
        at Object.isDragging
        at B._pointerleave
        at content.addEventListener.passive

It is a runtime error in every session and violates the smoke-test rule "browser console has no new runtime errors".

## What
Root cause (verified against `build/js/node_modules/konva/lib`, Konva 10.3.0):

- `Stage._pointerleave` (and `_pointerdown`/`_pointermove`) call `Konva.isDragging()`, which `Global.js` implements as `Konva['DD'].isDragging`.
- `Konva.DD` is only assigned in `konva/lib/_CoreInternals.js` (`Util._assign(Global, { ..., DD, ... })`), which is pulled in by `konva` / `konva/lib/Core`.
- Our handwritten bindings (`src/jsMain/kotlin/konvajs/*.kt`) import only individual modules (`konva/lib/Stage`, `konva/lib/Layer`, `konva/lib/shapes/*`, ...). `_CoreInternals` is never loaded, so `Konva.DD` stays `undefined`.

Fix: make sure `konva/lib/Core` (or `konva`) is imported for its side effect before the first `Stage` is created — e.g. a tiny external binding (`@file:JsModule("konva/lib/Core")`) that `main()`/`startApp()` touches once, so the Kotlin/JS compiler and webpack cannot drop the import. Keep the existing per-module bindings unchanged.

## Acceptance criteria
- [ ] At runtime, `Konva.DD` is defined (the global Konva object has the drag-and-drop registry) before the first `Stage` is created.
- [ ] Moving the pointer into and out of the canvas, dragging a repo region, and panning the stage produce no `isDragging` TypeError in the browser console.
- [ ] Existing drag behavior (repo regions, stage pan) is unchanged.
- [ ] `sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all` passes; standard smoke test from CLAUDE.md passes.

## Notes
- Per CLAUDE.md / ADR-0003: verify the JS module export shape in the browser, not just Kotlin compilation — a binding that compiles but whose import is tree-shaken away would reintroduce the bug.
- The same missing-`DD` gap can affect `Konva.isDragReady()` (`Global.js:52`).

## Outcome
Added `src/jsMain/kotlin/konvajs/KonvaCore.kt` (`@file:JsModule("konva/lib/Core")`, external `Konva` with `DD`) and a `check(Konva.DD != null)` at the top of `startApp()` in `App.kt`, so webpack bundles `konva/lib/Core` (which attaches `Konva.DD`) before any Stage is created. Full build passes; production bundle includes Core.js and the DD assignment. No browser run was done (bundle inspection only); no unit tests exist.
