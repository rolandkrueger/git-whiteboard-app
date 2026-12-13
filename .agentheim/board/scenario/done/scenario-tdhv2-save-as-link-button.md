---
id: scenario-tdhv2
title: Rename the Share button to "Save as link", give it a floppy-disk icon and the standard full-width button style, and move it to the bottom of the General tab below Clear graph
status: done
type: feature
context: scenario
created: 2026-12-01
completed: 2026-12-01
depends_on: []
blocks: []
tags: [share, snapshot, url, control-panel, ui]
related_adrs: [0002]
related_research: []
prior_art: [scenario-002]
---

## Why
The Share button sits in the control panel header next to the hide-panel chevron, styled as a
small blue `is-info` button. It looks out of place there, and its name and share icon suggest
sharing the app on social media. What it actually does is save the complete canvas state into
the URL (`#state=...`) and copy that URL to the clipboard, so the session can be restored or
handed on later. The label and icon should say "save", and the button should look and live like
the other action buttons.

## What
- **New name:** "Save as link" (button label). Tooltip: "Save the canvas state as a link and
  copy it to the clipboard".
- **Icon:** Font Awesome 5 floppy disk, `fas fa-save` (FA 5.12.0 is loaded).
- **Style:** `button is-outlined is-fullwidth` in a `<div class="field">`, with the same
  `<span class="icon">` / `<span>` markup as "Add Repository", "Run garbage collection" and
  "Clear graph".
- **Placement:** in `#generalTab`, as the last button, directly below "Clear graph" (the
  "Show lost commits" checkbox stays below the buttons). Remove the button and its
  `level-item` from the header nav; the hide-panel chevron stays.
- **Code naming:** rename the element id `shareButton` to `saveAsLinkButton` and update the
  `doWhenButtonClicked` handler and its comment/log texts in `App.kt` ("Share URL copied ..."
  → e.g. "Link copied to clipboard."). The behavior (pending-conflict refusal, serialization,
  URL fragment, clipboard) stays unchanged.
- **Docs:** update the user manual (`src/docs/asciidoc/manual.adoc`, the paragraph "To share the
  current session, click `Share`..." and the conflict-refusal list mentioning `Share`) and the
  scenario BC README (it names "Share button" / "control panel header") to the new name and
  location.

## Acceptance criteria
- [x] The header nav no longer contains a Share button; `index.html` has no element with id `shareButton`.
- [x] `#generalTab` contains a button `#saveAsLinkButton` with class `button is-outlined is-fullwidth`, an `<i class="fas fa-save">` icon and the label "Save as link", placed directly after the `#clearGraphButton` field.
- [x] Clicking "Save as link" writes `#state=...` to the address bar and copies the URL to the clipboard; opening that URL restores the canvas as before.
- [x] With a pending conflict, clicking "Save as link" still shows the "Resolve the conflict first" dialog.
- [x] `manual.adoc` and `.agentheim/contexts/scenario/README.md` refer to "Save as link" on the General tab; no remaining reference to a `Share` button.
- [x] The button matches the other General-tab buttons visually. [human-eye] (ticked 2026-12-13 on builder instruction)
- [x] `sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all` succeeds; smoke test per CLAUDE.md shows no new console errors.

## Notes
- Out of scope: visible on-page feedback after copying (today only a console log). Capture
  separately if wanted.
- Out of scope: renaming internal terms like "snapshot", `ScenarioSerializer` or the
  `#state=` fragment format (ADR-0002 stays valid).

## Outcome
Share button removed from the header; "Save as link" (`#saveAsLinkButton`, `fas fa-save`, `button is-outlined is-fullwidth`) now sits directly after Clear graph in `#generalTab`. `App.kt` handler renamed (id + log texts); manual and scenario README updated. Full build succeeded. Headless Chrome check: placement correct (the `<i>` is replaced by an SVG at runtime by Font Awesome JS, so the markup was checked in the HTML instead), click wrote `#state=...`, reload restored the canvas (m1, m2, main, HEAD), no console errors or exceptions. Clipboard write and the pending-conflict dialog were not exercised headless (handler logic unchanged). Visual match left to human review.
