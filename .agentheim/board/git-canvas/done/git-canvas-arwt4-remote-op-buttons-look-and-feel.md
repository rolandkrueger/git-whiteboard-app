---
id: git-canvas-arwt4
title: Give the Push, Fetch and Pull buttons in the Remote tab icons and let them share the full panel width, matching the other control panel buttons
status: done
type: feature
context: git-canvas
created: 2026-12-01
completed: 2026-12-01
depends_on: []
blocks: []
tags: [control-panel, remote, ui, icons]
related_adrs: []
related_research: []
prior_art: [git-canvas-r6szj, git-canvas-w4tnh]
---

## Why
In the Remote tab, the Push, Fetch and Pull buttons are the only buttons without an icon and
they sit as three small buttons at the left edge, leaving the rest of the row empty. Every
other action button in the control panel (e.g. "Clone repository" right above them) has a
Font Awesome icon and spans the full panel width. The three buttons look out of place.

## What
Restyle the button row in `src/commonMain/resources/index.html` (`#remoteTab`):

- Each button gets a Font Awesome 5 (free, solid; the page loads FA 5.12.0) icon in the same
  markup as the other buttons: `<span class="icon"><i class="fas ..."></i></span><span>Label</span>`.
  Suggested icons (the worker may pick a closer fit available in FA 5.12 free):
  - Push: `fa-cloud-upload-alt`
  - Fetch: `fa-sync-alt`
  - Pull: `fa-cloud-download-alt`
- The three buttons together fill the whole horizontal width of the tab, with equal widths and
  a small gap between them (e.g. Bulma `field is-grouped` with `control is-expanded` wrappers and
  `is-fullwidth` buttons, or an equivalent Bulma layout).
- Keep `button is-outlined`, the element ids and the `disabled` handling in `App.kt` unchanged.

## Acceptance criteria
- [ ] `#pushButton`, `#fetchButton` and `#pullButton` each contain a `<span class="icon">` with a Font Awesome `<i class="fas ...">` icon followed by the label text.
- [ ] The three buttons are laid out in one row, each with equal width, together spanning the full width of the Remote tab (same total width as the "Clone repository" button) at the 480px panel width.
- [ ] Button ids are unchanged; enabling/disabling and click handling still work (Push, Fetch, Pull execute after cloning; disabled without a remote).
- [x] The row looks consistent with the other control panel buttons (outline style, icon/label alignment). [human-eye] (ticked 2026-12-13 on builder instruction)
- [ ] `sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all` succeeds; smoke test per CLAUDE.md shows no new console errors.

## Notes
- Captured from a screenshot of the Remote tab showing the three icon-less buttons below the
  full-width "Clone repository" button.
- Purely static HTML/CSS change; no Kotlin changes expected.
- Check the manual (`src/docs/asciidoc/manual.adoc`) for screenshots/descriptions of these
  buttons; update only if they reference the old look.

## Outcome
Push, Fetch and Pull in `#remoteTab` now use Font Awesome icons (cloud-upload-alt, sync-alt, cloud-download-alt) and sit in `field is-grouped` with `control is-expanded` wrappers and `is-fullwidth` buttons (equal widths, full row). Ids and disabled handling unchanged. Only `src/commonMain/resources/index.html` changed; full build succeeds; manual needs no change. Visual check left to human-eye.

Iteration 2: added `style="flex: 1 1 0;"` to the three `control is-expanded` wrappers so widths are equal. Measured in headless Chrome at the 480px panel (Remote tab visible): Push 135.66px, Fetch 135.67px, Pull 135.67px, row x 24 -> 455 (431px, same as #cloneRepoButton); no console errors.

## Verifier note (iteration 1)
**REASONS:**
- Criterion 2 ("each with equal width, together spanning the full width of the Remote tab ... at the 480px panel width") is not met. Headless Chrome with the 480px panel (Bulma 0.9.0, FA 5.12.0): the row spans the full width (x 24->455, 431px, same as #cloneRepoButton), but the buttons are NOT equal width: #pushButton 137.3px, #fetchButton 142.1px, #pullButton 127.6px.
- Root cause: Bulma's `.field.is-grouped>.control.is-expanded` only sets flex-grow:1; flex-shrink:1 with flex-basis auto, so each button is its content width plus an equal share of leftover space.
- Criteria 1, 3, 5 met; criterion 4 [human-eye] builder eye-check pending.

**SUGGESTED_FIX:** Make the three controls equal width, e.g. give the `control is-expanded` wrappers a zero flex-basis (`flex: 1 1 0`) via a scoped rule or inline style in index.html, or use an equal-width Bulma layout (e.g. `columns is-mobile is-variable is-1` with three `column` cells). Then measure all three buttons at the 480px panel width and confirm they are equal and still span the same width as "Clone repository".

**ITERATION_HINT:** likely-fixable
