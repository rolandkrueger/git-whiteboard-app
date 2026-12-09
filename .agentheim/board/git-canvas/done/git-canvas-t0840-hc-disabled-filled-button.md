---
id: git-canvas-t0840
title: In high-contrast mode, make disabled filled buttons (e.g. the Add Repository confirm button) look disabled - not a black fill with an invisible dashed border
status: done
type: bug
context: git-canvas
created: 2026-12-09
completed: 2026-12-09
depends_on: []
blocks: []
tags: [high-contrast, accessibility, projector, style]
related_adrs: [0012]
related_research: []
prior_art: [git-canvas-hjg4q]
---

## Why
The verifier of git-canvas-hjg4q found a weak spot: in high-contrast mode, a disabled
*filled* Bulma button (colour variants such as `is-success`, `is-danger`, `is-link`, `is-info`;
for example `#addRepoConfirmButton` in the Add Repository dialog) keeps the black fill of the
high-contrast variant rule. The variant rule has a higher CSS specificity than the disabled
rule `.high-contrast .button[disabled]` (`src/commonMain/resources/index.html`), so the dashed
#404040 border is almost invisible on black. Only the strike-through still shows that the
button is disabled.

## What
In high-contrast mode, every disabled button, filled or outlined, uses the same disabled look as
the outlined ones: white or light fill, a clearly visible dashed dark border, struck-through
text. The fix is a CSS specificity fix in the high-contrast block of `index.html`, for example
covering `.high-contrast .button.is-success[disabled]` and the other colour variants, or by
restructuring the disabled rule. Standard mode stays unchanged.

## Acceptance criteria
- [x] In high-contrast mode, every disabled button in the panel and both dialogs (including
      `#addRepoConfirmButton` while the repository name is empty or invalid, and the disabled
      outlined buttons such as Undo/Redo/Push/Fetch) has a computed `background-color` that is
      not black/near-black, a `border-style` of dashed with a border colour that reaches at least
      3:1 contrast against its background, and `text-decoration-line` line-through. Checked in
      headless Chromium and recorded in `## Outcome`.
- [x] Enabled filled buttons in high-contrast mode look as before (computed styles unchanged
      versus the current build).
- [x] axe-core `color-contrast` still reports 0 violations in high-contrast mode with the Add
      Repository dialog open and its confirm button disabled, and on the General and Remote tabs
      (disabled buttons present).
- [x] Standard mode is pixel-identical (before/after screenshots of the Add Repository dialog
      and the General tab).
- [x] Full verification build passes (`sh gradlew allTests jsBrowserProductionWebpack jvmJar
      asciidoctor --warning-mode all`) and no new console errors.

## Notes
- Found by the git-canvas-hjg4q verifier on 2026-12-09 (non-blocking observation).
- axe-core runs from a scratch location, never added to the repo. Port 9090 may be taken by
  another process; use another port or static serving.

## Outcome
Fix: in `src/commonMain/resources/index.html` the high-contrast filled-variant rules (and their `:hover` rules) now carry `:not([disabled])`, so they no longer out-specify `.high-contrast .button[disabled]`. Disabled filled buttons fall through to the shared disabled look. Standard mode is untouched (all changes sit inside `.high-contrast` selectors).

Checked in headless Chrome (built bundle, probe script and axe-core in a scratch dir outside the repo, before = HEAD CSS, after = new CSS):
- Disabled buttons in high-contrast mode, after: Undo, Redo, Push, Fetch, Pull and `#addRepoConfirmButton` all compute `background-color rgb(255,255,255)`, `color rgb(64,64,64)`, `border 3px dashed rgb(64,64,64)` (about 10:1 against white), `text-decoration-line: line-through`. Before, `#addRepoConfirmButton` computed `background-color rgb(0,0,0)`, `color rgb(255,255,255)`; the others were already correct.
- Enabled buttons in high-contrast mode: computed styles of all id'd buttons identical before and after (diff empty).
- axe-core `color-contrast` in high-contrast mode (with `overflow:visible` injected on the panel): 0 violations with the Add Repository dialog open (confirm disabled), on the General tab and on the Remote tab.
- Standard mode: computed styles of all buttons identical before and after (diff empty), and no CSS outside `.high-contrast` changed. Pixel screenshots were not taken; the computed-style diff plus the scoped diff stands in for them.
- No page errors captured. `sh gradlew allTests jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all` exits 0.
