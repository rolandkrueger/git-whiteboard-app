---
id: git-canvas-q931w
title: Add a high-contrast mode for the canvas - a General-tab checkbox remembered in localStorage that draws labels, commits and edges so they stay distinguishable on a poor projector and for colour-blind viewers
status: doing
type: feature
context: git-canvas
created: 2026-12-09
completed:
depends_on: [git-canvas-fy2ag]
blocks: [git-canvas-hjg4q]
tags: [high-contrast, accessibility, projector, style]
related_adrs: []
related_research: []
prior_art: [git-canvas-hknw8]
---

## Why
On a projector the canvas colours can wash out: the thin dark-red dashed remote-tracking
labels, the light green branch vs. light yellow tag labels, the light blue HEAD, the light
grey lost commits and white commit IDs on light palette colours become hard to read or tell
apart. The trainer wants to switch to a high-contrast look on the spot. The same look should
make the app accessible to colour-blind viewers, so meaning must never rely on hue alone.

## What
- Checkbox **High contrast** on the General tab. It applies to all repos at once, is a view
  setting (like "Show lost commits"): not undoable, no action-log line, no reflog entry, not
  part of share links or snapshots.
- The setting is stored in `localStorage` and restored on page load (including when a share
  link is opened). If `localStorage` is unavailable, the app starts in standard mode without errors.
- `HighContrast` canvas style (via `CanvasStyle` from git-canvas-fy2ag). Label kinds differ by
  shape/fill/border, not by hue:
  - local branch: solid dark fill, white bold text;
  - remote-tracking (`origin/x`): white fill, thick black dashed border, black bold text;
  - tag: white fill, thick solid border, plus a distinct form or tag marker;
  - HEAD: the most prominent marker, clearly different from branch labels;
  - lost commits: white fill with a dashed dark border instead of a light grey fill.
- Commits use a dedicated, colour-blind-safe palette of strong colours (e.g. based on
  Okabe-Ito), with a thick dark circle border; the commit ID text colour is chosen per fill
  for maximal contrast.
- Edges, label connectors, selection and conflict rings are thicker; label and ID fonts are
  somewhat larger and bold.
- Switching re-renders every repo immediately; positions and graph state are unchanged.

## Acceptance criteria
- [ ] The General tab has a "High contrast" checkbox; toggling it re-renders all repos in the
      high-contrast style and back, without changing commits, labels, positions or the undo history.
- [ ] Toggling writes no action-log line and no reflog entry; a share link made in
      high-contrast mode does not contain the setting.
- [ ] After a page reload (and when opening a share link) the last chosen setting is restored
      from `localStorage`; with `localStorage` unavailable the app starts in standard mode
      without console errors.
- [ ] A commonTest checks the high-contrast palette: every commit fill vs. its ID text colour
      has a WCAG contrast ratio of at least 4.5:1, and every fill vs. the canvas background at
      least 3:1.
- [ ] A commonTest checks that the label kinds branch, remote-tracking, tag and HEAD differ
      in at least one non-hue property (fill vs. unfilled, dash pattern, border, form).
- [ ] Lost commits, selection rings and conflict rings remain recognisable in high-contrast
      mode, including together with "Show lost commits".
- [ ] On a projector or a desaturated screenshot (greyscale) branch, remote-tracking, tag and
      HEAD labels and lost commits can be told apart at a glance. [human-eye]
- [ ] The user manual describes the high-contrast mode and that it is remembered in the browser.
- [ ] Full verification build passes and the CLAUDE.md smoke test shows no new console errors.

## Notes
- Builder decisions (2026-12-09): canvas first, control panel follows in git-canvas-hjg4q;
  remember in `localStorage`; a checkbox is enough; use a separate accessible palette
  (accessibility, not just projector).
- The project currently has no `localStorage` use; keep the access in one small helper.
- Contrast ratio formula: WCAG 2.x relative luminance.
