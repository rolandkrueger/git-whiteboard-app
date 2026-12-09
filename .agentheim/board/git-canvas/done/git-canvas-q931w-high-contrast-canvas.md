---
id: git-canvas-q931w
title: Add a high-contrast mode for the canvas - a General-tab checkbox remembered in localStorage that draws labels, commits and edges so they stay distinguishable on a poor projector and for colour-blind viewers
status: done
type: feature
context: git-canvas
created: 2026-12-09
completed: 2026-12-09
depends_on: [git-canvas-fy2ag]
blocks: [git-canvas-hjg4q]
tags: [high-contrast, accessibility, projector, style]
related_adrs: [0012]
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
- [x] The General tab has a "High contrast" checkbox; toggling it re-renders all repos in the
      high-contrast style and back, without changing commits, labels, positions or the undo history.
- [x] Toggling writes no action-log line and no reflog entry; a share link made in
      high-contrast mode does not contain the setting.
- [x] After a page reload (and when opening a share link) the last chosen setting is restored
      from `localStorage`; with `localStorage` unavailable the app starts in standard mode
      without console errors.
- [x] A commonTest checks the high-contrast palette: every commit fill vs. its ID text colour
      has a WCAG contrast ratio of at least 4.5:1, and every fill vs. the canvas background at
      least 3:1.
- [x] A commonTest checks that the label kinds branch, remote-tracking, tag and HEAD differ
      in at least one non-hue property (fill vs. unfilled, dash pattern, border, form).
- [x] Lost commits, selection rings and conflict rings remain recognisable in high-contrast
      mode, including together with "Show lost commits".
- [ ] On a projector or a desaturated screenshot (greyscale) branch, remote-tracking, tag and
      HEAD labels and lost commits can be told apart at a glance. [human-eye]
- [x] The user manual describes the high-contrast mode and that it is remembered in the browser.
- [x] Full verification build passes and the CLAUDE.md smoke test shows no new console errors.

## Notes
- Builder decisions (2026-12-09): canvas first, control panel follows in git-canvas-hjg4q;
  remember in `localStorage`; a checkbox is enough; use a separate accessible palette
  (accessibility, not just projector).
- The project currently has no `localStorage` use; keep the access in one small helper.
- Contrast ratio formula: WCAG 2.x relative luminance.

## Outcome
High-contrast canvas style added. Checkbox `High contrast` on the General tab calls `switchCanvasStyle`
(`App.kt`); the choice is stored by `ui/ViewSettingStore` (`localStorage`, failures read as standard)
and applied before the first repo is drawn. `CanvasStyle.HighContrastStyle` (jsMain) reads pure data from
`commonMain` `style/Contrast.kt` and `style/HighContrast.kt` (Okabe-Ito based palette, label looks).
Components changed: `CommitLabel` (takes a `LabelLook`), `CommitCircle` (render-time fill mapping, dashed lost
commits, per-fill ID text colour), `CommitIdLabel`, conflict ring dash in `GitGraph`. Manual: new section
"High Contrast". ADR 0012 amended.

Checked: `sh gradlew allTests jsBrowserProductionWebpack jvmJar asciidoctor` exits 0; commonTest
`style.HighContrastTest` (contrast >= 4.5:1 fill vs ID text, >= 3:1 vs background, label kinds differ in a
non-hue signature). Headless Chromium (Playwright, static serving): standard and high-contrast screenshots of
a two-repo canvas with branch, tag, HEAD, remote region, amended lost commit and reflog selection ring; toggling
keeps positions; localStorage `true`/`false` written, checkbox restored after reload; no console errors. No
action-log/reflog/undo code is touched by the toggle. Not eyeballed on a real projector or greyscale
(`[human-eye]` left open). Not exercised visually: conflict rings (same code path, dash added).

### Iteration 2 (fix of the verifier defect)
`BranchColors.nextColor()`/`HEAD_COLOR` now always read `CanvasStyle.Standard`; `HighContrastStyle` no longer
overrides `branchPalette`/`headColor`, and its `commitFillFor` also maps the standard HEAD colour to ink. Stored
colours are therefore style-independent; HC maps only at draw time.
Checked (headless Chromium, static serving on port 8957, `allTests jsBrowserProductionWebpack jvmJar asciidoctor` green):
same sequence (branch `feature`, commit on it, checkout main + commit, detached commit at m1, merge) run in standard
and in HC mode: share-link JSON byte-identical (1672 chars), only standard colours stored (`#A081EF,#E39695,#FF0F17`),
no HC palette colour in it; HC draw fills differ from standard, after unticking HC the drawn circle fills/strokes/positions
equal the standard run. Conflicting merge in HC: conflict ring drawn `#D55E00`, width 7, dashed. `localStorage` getter
throwing: app starts in standard mode (checkbox unticked), toggling works, no console errors.

## Verifier note (iteration 1)

**REASONS:**
- Acceptance criteria 1 and 2 are not met. In high-contrast mode the style leaks into the graph model, so it ends up in share links and stays after switching back.
  - `CanvasStyle.HighContrastStyle` sets `branchPalette = HighContrast.commitPalette` and `headColor = HighContrast.INK` (src/jsMain/kotlin/components/CanvasStyle.kt:141-142).
  - `BranchColors.nextColor()` and `BranchColors.HEAD_COLOR` read these values when a branch or commit is created, and the result is stored in `commitColor` on commits and branches.
  - Reproduced in headless Chromium. With HC on, add branch `feature`, check it out and commit `f4`, then check out `m1` detached and commit `H5`. The share-link JSON then holds `"commitColor":"#D55E00"` (HC vermillion) for `f4` and the `feature` branch, and `"commitColor":"#000000"` for `H5`.
  - After unticking "High contrast", standard mode still draws `f4` in vermillion and `H5` in black instead of the standard HEAD red.
  - This breaks the task's `## What` ("not part of share links or snapshots"), ADR 0012 Decision 3, and the worker's own ADR 0012 amendment ("Colours stored per branch in snapshots stay untouched; the style maps them at render time via `commitFillFor`"). Commits created in HC mode never go through that mapping, because their stored colour is already an HC colour.
- What worked:
  - Toggling the checkbox alone left the snapshot JSON unchanged.
  - The toggle wrote no action-log line, did not change the reflog list or the undo/redo state, and stored `"true"` in localStorage. There were no console errors.
  - `allTests` passes, with HighContrastTest 5/5 on jvm and jsBrowser. The tests are not vacuous.
- Not yet verified, because the check stopped early: the start with localStorage unavailable, a pending conflict ring in HC mode, scope, ubiquitous language and the ADR checks.

**SUGGESTED_FIX:** Keep stored colours independent of the active style.
- `BranchColors.nextColor()` and `HEAD_COLOR` should always return the Standard palette and HEAD colour, for example by reading `CanvasStyle.Standard`.
- HC should map those colours only at draw time through `commitFillFor`, with an explicit mapping for the standard HEAD colour.
- Then check that a share link made in HC mode after creating a branch and a detached commit matches one made in standard mode.

**ITERATION_HINT:** likely-fixable
