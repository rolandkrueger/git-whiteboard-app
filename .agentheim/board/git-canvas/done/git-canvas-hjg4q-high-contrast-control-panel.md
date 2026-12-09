---
id: git-canvas-hjg4q
title: Extend the high-contrast mode to the control panel (tabs, buttons, inputs, reflog list, dialogs)
status: done
type: feature
context: git-canvas
created: 2026-12-09
completed: 2026-12-09
depends_on: [git-canvas-q931w]
blocks: []
tags: [high-contrast, accessibility, projector, style]
related_adrs: [0012]
related_research: []
prior_art: [git-canvas-hknw8, git-canvas-q931w, git-canvas-q38zx]
---

## Why
After the canvas (git-canvas-q931w), the control panel should also stay readable on a weak
projector and be accessible. The builder chose to do the canvas first and the panel second.

## What
When "High contrast" (the existing General-tab checkbox from git-canvas-q931w) is on, the Bulma
control panel switches to a light high-contrast look as well. It is applied via one CSS class on
a root element (e.g. `high-contrast` on `<body>`), set and cleared together with the canvas style
by the existing checkbox handler / `ViewSettingStore` restore. No second setting.

Builder decisions (2026-12-09):
- **Light look:** white background, black text, thick dark borders (matches the white
  high-contrast canvas).
- **Fully opaque panel** in high-contrast mode (the standard panel is 90% opaque, so graph
  lines shine through).
- **Bold, same size:** keep the 1rem body size and the 480px panel width; labels, tab names,
  button texts and reflog entries are bold.
- **Contrast check with axe-core** in a headless browser (tooling outside the repo).

Scope: the expanded and the collapsed control panel, all tabs (General, Commits, Refs,
Merge/Rebase, Remote, Reflog, About), buttons (including Bulma colour variants such as
`is-success`, `is-danger`, `is-link`, `is-outlined`), text inputs and checkboxes, help and
error texts, the reflog list (hover and selected entry), and the modal dialogs
(`#confirmationDialog`, `#addRepoDialog`).

States that must not rely on colour alone in high-contrast mode:
- **Active tab:** for example a thick underline or border plus the bold text.
- **Focused control:** a thick, clearly visible focus outline (`:focus-visible`).
- **Disabled buttons:** for example a dashed border or strike-through/pattern, not only a
  paler colour.
- **Selected reflog entry:** for example a thick border or inverted row, not only the light
  blue background.

Standard mode must look exactly as before.

## Acceptance criteria
- [x] Toggling the one "High contrast" checkbox switches canvas and control panel together,
      immediately and back; after a reload (and when opening a share link) both are restored
      from the stored setting. A share link does not contain the setting.
- [x] In high-contrast mode, axe-core's `color-contrast` rule, run with Playwright/headless
      Chromium on every tab of the expanded panel, the collapsed panel and both dialogs (open),
      reports 0 violations. Run with `HighContrast` on; the result (rule, pages/states checked,
      violation count) is recorded in `## Outcome`. axe-core is used from a scratch location,
      not added to the repo's dependencies.
- [x] In high-contrast mode the panel is fully opaque (computed `opacity` of the expanded and
      collapsed panel is 1), and labels, tab names, button texts and reflog entries have
      computed `font-weight` >= 700 at an unchanged `font-size` (16px body text).
- [x] Active tab, focused control (keyboard focus), disabled buttons and the selected reflog
      entry each differ from their normal counterpart in at least one non-colour computed
      property (border width/style, outline, text decoration, or font weight) in high-contrast
      mode; checked in the browser and recorded in `## Outcome`.
- [x] In standard mode the panel is pixel-identical to before (before/after screenshots of
      every tab and both dialogs).
- [x] Toggling writes no action-log line, no reflog entry and does not change the undo history
      (unchanged from git-canvas-q931w).
- [x] The manual's "High Contrast" section covers the control panel.
- [x] Full verification build passes (`sh gradlew allTests jsBrowserProductionWebpack jvmJar
      asciidoctor --warning-mode all`) and the CLAUDE.md smoke test shows no new console errors.
- [ ] On a projector, the control panel in high-contrast mode is comfortably readable and the
      active tab, focus, disabled buttons and selected reflog entry are recognisable at a glance.
      [human-eye]

## Notes
- The checkbox handler and storage come from git-canvas-q931w (`switchCanvasStyle` in `App.kt`,
  `ui/ViewSettingStore.kt`); hook the panel class into the same place so there is one code path.
- ADR 0012 treats canvas styling as a view setting outside the graph model. The panel class is
  the same kind of view setting; if the worker extends ADR 0012 (amendment) rather than writing a
  new ADR, that is fine. The ADR's "no visual literals outside CanvasStyle" rule is about the
  Konva canvas, not about the panel CSS in `index.html`.
- Bulma variables/classes: prefer scoped overrides under the root class in the `<style>` block of
  `src/commonMain/resources/index.html` over touching Bulma itself.
- The reflog list styling was changed in git-canvas-hknw8 (1rem bold, 40vh); keep it.
- Port 9090 may be taken by another process during verification; use another port or static
  serving of the webpack output.

## Outcome
The panel follows the one `High contrast` checkbox: `applyPanelContrast(on)` in `App.kt` toggles `high-contrast` on `<body>`
(called from `switchCanvasStyle` and the startup restore); all CSS is scoped under it in `src/commonMain/resources/index.html`.
ADR 0012 amended; README and manual ("High Contrast") updated. No Kotlin unit test (pure CSS plus a class toggle; checked in a browser).

Checks (Playwright headless Chromium, static serving on a spare port, axe-core 4.14.1 from a scratch dir, nothing added to the repo):
- axe rule `color-contrast`, HighContrast on: 0 violations on each of the 7 tabs (39/34/32/32/33/36/33 passing nodes), the collapsed panel
  (17 passing), `#addRepoDialog` open (19 pass) and `#confirmationDialog` open (20 pass). The 23 "incomplete" nodes with a dialog open are
  panel elements under the dark modal overlay (background undeterminable), not dialog content. Test-only: axe needs
  `html,body{overflow:visible;height:100%}` injected because the page's `overflow:hidden` body makes it skip fixed-position text
  (without it only inputs were checked). Control: the same run on the old standard page reports violations (e.g. `#activeRepoLabel`, `#generalTabControl`).
- Opacity: expanded and collapsed panel computed `opacity` = 1 (standard 0.9). Body text 16px; labels, checkbox labels, tab names,
  buttons, reflog entries `font-weight` 700, `font-size` 16px.
- Non-colour cues (computed): active tab border-bottom 6px solid vs 1px solid; keyboard-focused control (`:focus-visible`) outline solid 4px vs none;
  disabled button `border-style` dashed + `text-decoration-line` line-through vs solid/none; selected reflog entry outline solid 3px (+ inverted row, fw 700) vs none.
- Toggle: checkbox off -> body class empty, panel opacity 0.9, localStorage false; on -> class back; reload restores class and checkbox. No error in the browser console (hc and standard runs).
- Standard mode: 10 screenshots (7 tabs, both dialogs, collapsed panel) of the old index.html vs the new one are byte-identical PNGs.
- `sh gradlew allTests jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all`: BUILD SUCCESSFUL.
- Toggle writes no action-log/reflog/undo entry (unchanged code path from q931w; only a class toggle added).
- `[human-eye]` criterion left unchecked.
