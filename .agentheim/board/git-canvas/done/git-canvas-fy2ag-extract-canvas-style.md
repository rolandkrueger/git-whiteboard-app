---
id: git-canvas-fy2ag
title: Collect the canvas's hard-coded colours, stroke widths and font sizes into one CanvasStyle object, with no visible change, as groundwork for a high-contrast mode
status: done
type: refactor
context: git-canvas
created: 2026-12-09
completed: 2026-12-09
depends_on: []
blocks: [git-canvas-q931w]
tags: [high-contrast, accessibility, projector, style]
related_adrs: [0012]
related_research: []
prior_art: [git-canvas-hknw8]
---

## Why
A trainer fears that a projector washes out the canvas colours, so that, for example,
remote-tracking labels are hard to recognise. A switchable high-contrast mode
(git-canvas-q931w) needs one place that decides how the canvas is drawn. Today hex values,
stroke widths and font sizes are spread over `CommitLabel`, `CommitCircle`, `LabelConnector`,
`CommitEdge`, `CommitIdLabel`, `GitGraph` (selection and conflict rings), `App.kt` (canvas
overlay) and `BranchColors`.

## What
- Introduce a `CanvasStyle` (name may vary) that holds every visual constant the Konva canvas
  uses: label fills/borders/text colours per label kind (branch, remote-tracking, tag, HEAD),
  lost-commit look, commit circle stroke and ID text colour, the branch colour palette, edge
  and connector colours/widths, selection and conflict ring colours/widths, font sizes.
- Components read the active style when they render instead of using literals.
- The style can be switched at runtime and all repos re-render with it (the mechanism the
  high-contrast toggle will use). Only the `Standard` style exists after this task.
- Write an ADR: canvas styling is a view setting outside the graph model (not part of
  snapshots, undo/redo, the action log or share links); components get their look from the
  active `CanvasStyle`; a style switch re-renders all repos.

## Acceptance criteria
- [x] No hex colour literal is left in `src/jsMain/kotlin/components/` or in the canvas
      drawing code of `GitGraph.kt`/`App.kt`; they come from the style object (grep-checkable).
- [x] `BranchColors` takes its palette from the active style.
- [x] A runtime style switch re-renders every repo (commits, edges, all label kinds, lost
      commits, selection/conflict rings) without losing positions, lost flags or labels.
- [x] With the `Standard` style the canvas looks the same as before (smoke-test screenshots
      before/after of a scenario with branches, a remote-tracking label, a tag, detached
      HEAD, a lost commit and a pending conflict).
- [x] ADR written as described in "What".
- [x] Full verification build passes and the CLAUDE.md smoke test shows no new console errors.

## Notes
- Builder decisions (2026-12-09 modeling session): canvas first, control panel later
  (git-canvas-hjg4q); setting remembered in `localStorage`; a checkbox is enough (no
  keyboard shortcut); in high-contrast mode commits use a dedicated accessible palette.
- Keep the change narrow: no visual tweaks here, those belong to git-canvas-q931w.
- The "no visual literals outside CanvasStyle" rule (ADR 0012, decision 2) is **prose-only,
  unenforced** (builder decision 2026-12-09 after verifier iteration 2, ADR-0059): no lint or
  build check; it is checked by grep in review and verification.

## Outcome
Added `components/CanvasStyle.kt` (data class with every canvas colour, stroke width and font
size; `Standard` instance; `CanvasStyle.active` / `switchTo`). Components, `BranchColors`, the
selection/conflict rings in `GitGraph.kt` and the origin connector in `App.kt` read the active
style; no hex/rgba literal and no numeric stroke width / font size is left outside `ui/` and
`CanvasStyle.kt` (only `"transparent"` and fixed geometry stay, as structure; see ADR 0012).
`switchCanvasStyle(style)` (top-level in `App.kt`, for the q931w checkbox) switches the style
and rebuilds all repos via `restoreCanvas(captureState())` (no undo entry), then rebinds the
reflog list to the new graph and redraws the selected reflog entry's ring. ADR 0012 and BC README
updated.

Verification (Playwright/Chromium, scratch dir, nothing committed): scenario in one clone repo with
branches, remote-tracking label, tag, detached HEAD, lost commit (phase A) and then a pending merge
conflict with conflict rings and badges (phase B, `pendingControls` visible).
- Standard vs pre-task build (HEAD bundle): screenshots of phase A and phase B byte-identical (cmp),
  no console errors. This includes the pending-conflict state.
- Runtime switch with a temporary second style (all colours/widths/fonts changed; temporary code
  removed again) and a selected reflog entry in each phase: after switching to the temp style the
  canvas differs everywhere (edges, circles, labels, lost commit, selection and conflict rings),
  reflog row stays selected, branch/tag lists, repo name and pending state are unchanged; switching
  back gives a screenshot byte-identical to before in phase B and in phase A except that the stacking
  order of the two labels on one commit swaps (main/feature) - the existing snapshot-restore
  behaviour, same as Undo, not caused by the style.
- `sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor allTests` passes. No unit test added:
  `CanvasStyle` lives in jsMain with Konva dependencies and has no pure logic to test in commonTest.

## Verifier note (iteration 1)

**REASONS:**
- AC "A runtime style switch re-renders every repo (commits, edges, all label kinds, lost commits, selection/conflict rings) without losing positions, lost flags or labels" is not covered by any test or inspectable artifact. `applyCanvasStyle` (src/jsMain/kotlin/App.kt:651) is a local function inside `startApp()` that is never called or exposed, so it cannot run at all. The worker's return confirms it was not exercised.
- The mechanism also breaks the selection-ring part of that AC. `restoreCanvas` (App.kt:620) destroys every `GitGraph` and builds new ones, so `activeGraph` becomes a new object. On the next 300 ms tick, `renderReflog` (App.kt:530-532) sees `g !== reflogShownGraph`, sets `reflogSelected = null` and calls `highlightCommit(null)` on all graphs. The reflog selection ring is removed instead of redrawn in the new style, and the user's selection is lost. That is fine for Undo/Redo, which change state, but not for a style switch, which per ADR 0012 must leave the view state alone.
- AC "With the Standard style the canvas looks the same as before (... a pending conflict)": the only evidence is screenshots in an uninspectable scratch folder, and the worker's own outcome says no pending conflict ring was reached. The conflict-ring substitution looks value-identical when read from the diff, but no pending-conflict comparison was made.
- "What" asks for every visual constant, including font sizes, and both the BC README line and ADR 0012 decision 1 claim CanvasStyle holds every colour, stroke width and font size. That is false. Hard-coded values remain in:
  - CommitCircle.kt:49 (strokeWidth 2) and :64 (fontSize 16)
  - CommitIdLabel.kt:32 (strokeWidth 1)
  - RepoRegion.kt:57/105/117/141 (fontSize 36/26/28/13), :45-46 and :246-258 (stroke widths 3/1/6, "transparent")
  - App.kt:279/286 (origin connector strokeWidth 3, fontSize 32)
- Note: TDD_SKIPPED claimed there is no unit-test infrastructure, but src/commonTest/kotlin exists.

**SUGGESTED_FIX:**
- Make the style switch callable, and keep the view state across the rebuild: keep the reflog selection and its ring, e.g. by not resetting `reflogSelected` when the rebuild came from a style switch and re-applying `highlightCommit` afterwards.
- Prove the switch works, with a test or a scripted browser check using a temporary second style, and include a pending-conflict scenario.
- Either move the remaining stroke widths and font sizes into CanvasStyle, or correct the README and ADR 0012 to say exactly what is covered.

**ITERATION_HINT:** likely-fixable

## Verifier note (iteration 2)

**REASONS:** All iteration-1 reasons resolved (build green, `switchCanvasStyle` callable and preserving the reflog selection/ring, remaining widths and font sizes in CanvasStyle, Standard byte-identical to the pre-task build incl. a pending conflict, independently re-checked). Check 6c failed only because the new convention in ADR 0012 decision 2 carried neither an enforcement check nor a "prose-only, unenforced" marker.
**SUGGESTED_FIX:** Add an automated check, or record an explicit "prose-only, unenforced" marker.
**ITERATION_HINT:** likely-fixable

**Resolution (conductor, builder decision 2026-12-09):** marked prose-only, unenforced in `## Notes` and in ADR 0012 decision 2.
