---
id: "0013"
title: Self-contained static site - npm-bundled Bulma 0.9 and a subset Font Awesome 5 SVG library, no CDN
status: accepted
date: 2026-12-13
scope: infrastructure
related_tasks: [infrastructure-h8gtr]
related_research: []
---

# ADR 0013: Self-contained static site without CDN

## Status

Accepted.

## Context

The app is a static site (`index.html`, `GitWhiteboardApp.js`, `manual.html`). It loaded Bulma
from jsDelivr, Font Awesome `all.js` from use.fontawesome.com and Google Fonts in the manual.
Training rooms without network, a `try-it-out` copy opened via `file://`, or a homepage with a
strict CSP lose styling and icons in that setup.

## Decision

1. Nothing is loaded from an external host. Bulma 0.9.4 is an npm dependency; its CSS is imported
   in `src/jsMain/kotlin/ui/Assets.kt` and inlined into the bundle by webpack (`cssSupport`).
2. Font Awesome 5 comes from `@fortawesome/fontawesome-svg-core` plus the free solid/regular
   icon packs. `Assets.kt` registers a hand-picked subset (`library.add`) and calls
   `dom.watch()`, which also replaces icons inserted at runtime (rebase plan arrows).
3. The manual is built with the Asciidoctor attribute `webfonts!` (system fonts).
4. License notices (Bulma MIT, Font Awesome Free CC BY 4.0 / MIT) are in the About tab and README.

## Rejected options

- **CDN links**: fail offline and from `file://`, and conflict with a strict CSP.
- **Font Awesome `all.js`**: bundles every icon, more than 1 MB versus a few KB for the subset.
- **Font Awesome 6**: renames icons (e.g. `fa-level-down-alt` to `fa-turn-down`), forcing HTML/Kotlin changes without benefit.
- **Bulma 1.x**: class and variable changes would alter the look of the control panel.

## Consequences

- Every new icon (`fa-<name>` in `index.html` or Kotlin) must be registered in `ui/Assets.kt`,
  otherwise it renders nothing. This is enforced by `src/jvmTest/kotlin/IconRegistrationTest.kt`
  (`sh gradlew allTests`), which scans for `fa-*` classes and checks them against `Assets.kt`.
  Style modifiers (`fa-2x`, `fa-lg`, `fa-fw`, ...) are excluded in that test.
- The bundle grows by the Bulma CSS (~200 KB unminified) and a few KB of icons.
- Upgrading to Bulma 1.x or Font Awesome 6 is a separate, deliberate migration.
