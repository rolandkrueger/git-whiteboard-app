# Protocol

Chronological log of everything that happens in this project.
Newest entries on top.

---

## 2026-12-13 12:13 -- Work session ended

**Type:** Work / Session end
**Duration:** ~13m (batch start 12:00 to session end)
**Completed:** 2 (first-try PASS: 2, re-dispatched: 0, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-tjjx3: 1, git-canvas-nyxqb: 1
**Commits:** 5 (2 batch starts, 2 task commits, 1 session end)
**Vision-conformance:** none — batch aligns with vision
**Batch mix:** 100% product-facing / 0% harness / 0% bookkeeping (2 tasks)
**Carry-over:** left behind (user WIP, 1 file)
**Notes:** Run in two sequential waves because both tasks regenerate try-it-out/GitWhiteboardApp.js and touch the same nextColor call sites. 765cbab (bold origin/* labels, builder-requested) touches CanvasStyle.kt governed by ADR 0012; no re-alignment needed.

---

## 2026-12-13 12:13 -- Task verified and completed: git-canvas-nyxqb - A newly created branch gets the first palette colour not used by any live branch on the canvas, so branches stop sharing colours after a share-link restore

**Type:** Work / Task completion
**Task:** git-canvas-nyxqb - A newly created branch gets the first palette colour not used by any live branch on the canvas, so branches stop sharing colours after a share-link restore
**Summary:** new branches take the first palette colour not used by any live branch on the canvas
**Duration:** ~7m
**Verification:** PASS (iteration 1)
**Files changed:** 8
**Tests added:** 4
**ADRs written:** none

---

## 2026-12-13 12:05 -- Batch started: [git-canvas-nyxqb]

**Type:** Work / Batch start
**Tasks:** git-canvas-nyxqb - A newly created branch gets the first palette colour not used by any live branch on the canvas, so branches stop sharing colours after a share-link restore
**Parallel:** no (1 worker; second wave after git-canvas-tjjx3, same files)

---

## 2026-12-13 12:05 -- Task verified and completed: git-canvas-tjjx3 - A local tracking branch created by checking out <name> (DWIM) takes the colour of origin/<name> instead of the next palette colour

**Type:** Work / Task completion
**Task:** git-canvas-tjjx3 - A local tracking branch created by checking out <name> (DWIM) takes the colour of origin/<name> instead of the next palette colour
**Summary:** tracking branch created by DWIM checkout takes the origin/<name> colour
**Duration:** ~6m
**Verification:** PASS (iteration 1)
**Files changed:** 3
**Tests added:** 0
**ADRs written:** none

---

## 2026-12-13 12:00 -- Batch started: [git-canvas-tjjx3]

**Type:** Work / Batch start
**Tasks:** git-canvas-tjjx3 - A local tracking branch created by checking out <name> (DWIM) takes the colour of origin/<name> instead of the next palette colour
**Parallel:** no (1 worker; git-canvas-nyxqb held to next wave: both change the nextColor call sites in GitGraph.kt, the git-canvas README and the regenerated try-it-out/GitWhiteboardApp.js bundle, which would conflict at merge-back; nyxqb builds on tjjx3 DWIM change)

---

## 2026-12-13 11:59 -- Modeling / Captured: git-canvas-nyxqb - A newly created branch gets the first palette colour not used by any live branch on the canvas

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** `BranchColors.nextColor()` restarts at palette slot 0 after a share-link restore, so new branches can reuse main's or another branch's colour; new branches should take the first palette colour not used by any live branch in any repo, falling back to cycling when the palette is exhausted.

---

## 2026-12-13 11:55 -- Modeling / Captured: git-canvas-tjjx3 - A local tracking branch created by checking out <name> (DWIM) takes the colour of origin/<name> instead of the next palette colour

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** Checking out `zweig` in a clone (only `origin/zweig` existed) gave the new branch main's colour, because the DWIM path uses the app-wide `BranchColors.nextColor()` counter, which restarts at slot 0 after a share-link restore. The tracking branch should take the colour of `origin/<name>`.

---

## 2026-12-13 11:44 -- Work session ended

**Type:** Work / Session end
**Duration:** ~6m (batch start 11:38 to session end)
**Completed:** 1 (first-try PASS: 1, re-dispatched: 0, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-vz9ep: 1
**Commits:** 3 (1 batch start, 1 task commit, 1 session end), plus 1 builder-approved fix commit before the batch (705a4f9, clipboard)
**Vision-conformance:** none — batch aligns with vision
**Batch mix:** 100% product-facing / 0% harness / 0% bookkeeping (1 task)
**Carry-over:** left behind (user WIP, 1 file)
**Notes:** [human-eye] pending: HC readability of short, rebased and squash-range IDs (worker screenshots in the session scratchpad, vz9ep/new-*-hc.png).

---

## 2026-12-13 11:42 -- Task verified and completed: git-canvas-vz9ep - In high-contrast mode, draw commit IDs on an opaque plate like in standard mode, so long IDs stay readable

**Type:** Work / Task completion
**Task:** git-canvas-vz9ep - In high-contrast mode, draw commit IDs on an opaque plate like in standard mode, so long IDs stay readable
**Summary:** opaque commit-ID plate with ink text in high-contrast mode
**Duration:** ~5m
**Verification:** PASS (iteration 1)
**Files changed:** 7
**Tests added:** 1
**ADRs written:** 0012 (amended)

---

## 2026-12-13 11:38 -- Batch started: [git-canvas-vz9ep]

**Type:** Work / Batch start
**Tasks:** git-canvas-vz9ep - In high-contrast mode, draw commit IDs on an opaque plate like in standard mode, so long IDs stay readable
**Parallel:** no (1 worker; only ready task)

---

## 2026-12-13 11:35 -- Modeling / Captured: git-canvas-vz9ep - In high-contrast mode, draw commit IDs on an opaque plate like in standard mode, so long IDs stay readable

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** High-contrast mode gets the commit-ID plate back (opaque white, 2 px ink border, ink text) because long IDs such as `z3*(z3,z2)` overflow the circle and become hard to read; plate opacity becomes a style field, standard mode unchanged, ADR 0012 amended.

---

## 2026-12-13 10:14 -- Work session ended

**Type:** Work / Session end
**Duration:** ~10m (batch start 10:04 to session end)
**Completed:** 1 (first-try PASS: 0, re-dispatched: 1, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** infrastructure-h8gtr: 3
**Commits:** 3 (1 batch start, 1 task commit, 1 session end)
**Vision-conformance:** none — batch aligns with vision
**Batch mix:** 0% product-facing / 100% harness / 0% bookkeeping (1 task)
**Carry-over:** none — working tree clean
**Notes:** Iteration 1 was functionally complete; iteration 2 added ADR-0013 and an icon-registration test; iteration 3 fixed that test's substring matching (prefix collisions) and added a fas/far pack check. [human-eye] pending: control panel visual parity with Bulma 0.9.0 and the rebase-plan up/down arrows. 16 empty stale directories under .worktrees/ were removed at session start.

---

## 2026-12-13 10:13 -- Task verified and completed: infrastructure-h8gtr - Make the static site fully offline-capable by bundling Bulma and Font Awesome via npm and dropping Google Fonts from the manual

**Type:** Work / Task completion
**Task:** infrastructure-h8gtr - Make the static site fully offline-capable by bundling Bulma and Font Awesome via npm and dropping Google Fonts from the manual
**Summary:** self-contained static site: Bulma and a Font Awesome icon subset bundled from npm, no Google Fonts in the manual
**Duration:** ~19m
**Verification:** PASS (iteration 3)
**Files changed:** 15
**Tests added:** 5
**ADRs written:** 0013

---

## 2026-12-13 10:17 -- Verification failed: infrastructure-h8gtr - Make the static site fully offline-capable by bundling Bulma and Font Awesome via npm and dropping Google Fonts from the manual

**Type:** Work / Verification failure
**Task:** infrastructure-h8gtr - Make the static site fully offline-capable by bundling Bulma and Font Awesome via npm and dropping Google Fonts from the manual
**Iteration:** 2 of 3
**Reasons:** IconRegistrationTest uses substring matching against Assets.kt, so prefix-named icons (fa-code, fa-sync, fa-list, ...) pass unregistered; fas/far prefix ignored
**Iteration hint:** likely-fixable
**Next:** re-dispatched worker

---

## 2026-12-13 10:10 -- Verification failed: infrastructure-h8gtr - Make the static site fully offline-capable by bundling Bulma and Font Awesome via npm and dropping Google Fonts from the manual

**Type:** Work / Verification failure
**Task:** infrastructure-h8gtr - Make the static site fully offline-capable by bundling Bulma and Font Awesome via npm and dropping Google Fonts from the manual
**Iteration:** 1 of 3
**Reasons:** no ADR for the self-hosted assets / Font Awesome subset / Bulma 0.9 + FA5 pin decision, icon-registration rule in BC README is unenforced and unmarked
**Iteration hint:** likely-fixable
**Next:** re-dispatched worker

---

## 2026-12-13 10:04 -- Batch started: [infrastructure-h8gtr]

**Type:** Work / Batch start
**Tasks:** infrastructure-h8gtr - Make the static site fully offline-capable by bundling Bulma and Font Awesome via npm and dropping Google Fonts from the manual
**Parallel:** no (1 worker; only ready task)

---

## 2026-12-13 09:20 -- Modeling / Captured: infrastructure-h8gtr - Make the static site fully offline-capable by bundling Bulma and Font Awesome via npm and dropping Google Fonts from the manual

**Type:** Modeling / Capture
**BC:** infrastructure
**Filed to:** todo
**Summary:** Replace the Bulma (jsDelivr) and Font Awesome (use.fontawesome.com) CDN tags with npm dependencies bundled by webpack, using a Font Awesome SVG-core subset of the icons in use, and disable Asciidoctor webfonts so the manual loads no Google Fonts. Bulma 1.x and Font Awesome 6 are out of scope.

---

## 2026-12-09 17:32 -- Work session ended

**Type:** Work / Session end
**Duration:** ~5m (batch start 17:27 to session end)
**Completed:** 1 (first-try PASS: 1, re-dispatched: 0, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-dmnkj: 1
**Commits:** 3 (1 batch start, 1 task commit, 1 session end)
**Vision-conformance:** none — batch aligns with vision
**Batch mix:** 100% product-facing / 0% harness / 0% bookkeeping (1 task)
**Carry-over:** left behind (user WIP, 1 file)
**Notes:** Rename-follows criterion has no code path (the app has no branch rename; verifier confirmed, recorded in ADR 0005 amendment and BC README). The checkpoint verb refused the task file, BC README and ADR as bookkeeping paths under this project's board/knowledge layout; the conductor staged them explicitly. Stale KDoc on GitGraph.buildCloneSnapshot noted by verifier (non-blocking). 16 empty, unregistered directories remain under .worktrees/.

---

## 2026-12-09 17:32 -- Task verified and completed: git-canvas-dmnkj - Give every repo an explicit default branch and let a clone check out the origin's default branch instead of whatever is currently checked out in the origin

**Type:** Work / Task completion
**Task:** git-canvas-dmnkj - Give every repo an explicit default branch and let a clone check out the origin's default branch instead of whatever is currently checked out in the origin
**Summary:** repos get an explicit default branch and clones check it out
**Duration:** ~8m
**Verification:** PASS (iteration 1)
**Files changed:** 11
**Tests added:** 5
**ADRs written:** 0005 (amended)

---

## 2026-12-09 17:27 -- Batch started: [git-canvas-dmnkj]

**Type:** Work / Batch start
**Tasks:** git-canvas-dmnkj - Give every repo an explicit default branch and let a clone check out the origin's default branch instead of whatever is currently checked out in the origin
**Parallel:** no (1 worker; only ready task)

---

## 2026-12-09 17:24 -- Modeling / Captured: git-canvas-dmnkj - Clone checks out the origin's default branch

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** Repos get an explicit, persisted default branch (initially `main`, set in the Refs tab, rename follows, delete refused); a clone checks out the origin's default branch instead of the origin's current checkout, as with hosted bare repos in real Git. No origin/HEAD label for now.

---

## 2026-12-09 16:19 -- Work session ended

**Type:** Work / Session end
**Duration:** 6m (batch start 16:13 to session end)
**Completed:** 1 (first-try PASS: 1, re-dispatched: 0, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-tfgbj: 1
**Commits:** 3 (1 batch start, 1 task commit, 1 session end)
**Vision-conformance:** none — batch aligns with vision
**Batch mix:** 100% product-facing / 0% harness / 0% bookkeeping (1 task)
**Carry-over:** left behind (user WIP, 1 file)
**Notes:** Verifier confirmed the U+25B6+U+FE0E marker renders monochrome, moves with checkout, disappears in detached HEAD, fits the label box (U+FE0E adds ~13px slack, not visibly odd), and standard mode is pixel-identical vs batch start. [human-eye] projector check pending (screenshots in the session scratchpad, tfgbj/shots/).

---

## 2026-12-09 16:19 -- Task verified and completed: git-canvas-tfgbj - In high-contrast mode, mark the checked-out branch label with a leading marker symbol ("▶ main") instead of only the *…* asterisks

**Type:** Work / Task completion
**Task:** git-canvas-tfgbj - In high-contrast mode, mark the checked-out branch label with a leading marker symbol ("▶ main") instead of only the *…* asterisks
**Summary:** high-contrast mode marks the checked-out branch with a leading marker glyph
**Duration:** ~7m
**Verification:** PASS (iteration 1)
**Files changed:** 6
**Tests added:** 1
**ADRs written:** none

---

## 2026-12-09 16:13 -- Batch started: [git-canvas-tfgbj]

**Type:** Work / Batch start
**Tasks:** git-canvas-tfgbj - In high-contrast mode, mark the checked-out branch label with a leading marker symbol ("▶ main") instead of only the *…* asterisks
**Parallel:** no (1 worker; only ready task)

---

## 2026-12-09 16:12 -- Modeling / Captured: git-canvas-tfgbj - High-contrast marker for the checked-out branch

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** In high-contrast mode all branch labels are bold, so the checked-out branch differs only by *…*. Builder chose a leading marker glyph ("▶ main") from the active CanvasStyle; standard mode keeps *main*.

---

## 2026-12-09 16:09 -- Work session ended

**Type:** Work / Session end
**Duration:** 6m (batch start 16:03 to session end)
**Completed:** 1 (first-try PASS: 1, re-dispatched: 0, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-t0840: 1
**Commits:** 3 (1 batch start, 1 task commit, 1 session end)
**Vision-conformance:** none — batch aligns with vision
**Batch mix:** 100% product-facing / 0% harness / 0% bookkeeping (1 task)
**Carry-over:** left behind (user WIP, 1 file)
**Notes:** The worker substituted a computed-style comparison for the standard-mode screenshot criterion; the verifier took the screenshots itself (byte-identical) and confirmed the HC disabled look, unchanged enabled/hover styles and 0 axe-core color-contrast violations.

---

## 2026-12-09 16:09 -- Task verified and completed: git-canvas-t0840 - In high-contrast mode, make disabled filled buttons (e.g. the Add Repository confirm button) look disabled - not a black fill with an invisible dashed border

**Type:** Work / Task completion
**Task:** git-canvas-t0840 - In high-contrast mode, make disabled filled buttons (e.g. the Add Repository confirm button) look disabled - not a black fill with an invisible dashed border
**Summary:** high-contrast disabled filled buttons get the visible disabled look
**Duration:** ~6m
**Verification:** PASS (iteration 1)
**Files changed:** 1
**Tests added:** 0
**ADRs written:** none

---

## 2026-12-09 16:03 -- Batch started: [git-canvas-t0840]

**Type:** Work / Batch start
**Tasks:** git-canvas-t0840 - In high-contrast mode, make disabled filled buttons (e.g. the Add Repository confirm button) look disabled - not a black fill with an invisible dashed border
**Parallel:** no (1 worker; only ready task)

---

## 2026-12-09 16:03 -- Modeling / Captured: git-canvas-t0840 - High-contrast disabled filled buttons

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** In high-contrast mode, disabled filled Bulma buttons keep the black variant fill (CSS specificity), so their dashed border is invisible; they must get the same visible disabled look as outlined buttons. Follow-up to the git-canvas-hjg4q verifier observation.

---

## 2026-12-09 15:59 -- Work session ended

**Type:** Work / Session end
**Duration:** 10m (batch start 15:49 to session end)
**Completed:** 1 (first-try PASS: 1, re-dispatched: 0, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-hjg4q: 1
**Commits:** 3 (1 batch start, 1 task commit, 1 session end)
**Vision-conformance:** none — batch aligns with vision
**Batch mix:** 100% product-facing / 0% harness / 0% bookkeeping (1 task)
**Carry-over:** left behind (user WIP, 1 file)
**Notes:** Verifier re-ran axe-core color-contrast independently (0 violations on all 7 tabs, collapsed panel, both dialogs, hover/selected/disabled/focus/error states) and confirmed standard mode pixel-identical (11 screenshot pairs). Non-blocking observation: a disabled filled button (e.g. `#addRepoConfirmButton`, `is-success`) keeps its black fill in high contrast, so its dashed border is hard to see; the strike-through still marks it disabled. The [human-eye] projector criterion is pending the builder's eye-check (screenshots in the session scratchpad, hc-panel-eyecheck/).

---

## 2026-12-09 15:59 -- Task verified and completed: git-canvas-hjg4q - Extend the high-contrast mode to the control panel (tabs, buttons, inputs, reflog list, dialogs)

**Type:** Work / Task completion
**Task:** git-canvas-hjg4q - Extend the high-contrast mode to the control panel (tabs, buttons, inputs, reflog list, dialogs)
**Summary:** high-contrast mode extends to the control panel and dialogs
**Duration:** ~12m
**Verification:** PASS (iteration 1)
**Files changed:** 5
**Tests added:** 0
**ADRs written:** none (0012 amended)

---

## 2026-12-09 15:49 -- Batch started: [git-canvas-hjg4q]

**Type:** Work / Batch start
**Tasks:** git-canvas-hjg4q - Extend the high-contrast mode to the control panel (tabs, buttons, inputs, reflog list, dialogs)
**Parallel:** no (1 worker; only ready task)

---

## 2026-12-09 15:49 -- Modeling / Promoted: git-canvas-hjg4q - Extend the high-contrast mode to the control panel (tabs, buttons, inputs, reflog list, dialogs)

**Type:** Modeling / Promote
**BC:** git-canvas
**From → To:** backlog → todo

---

## 2026-12-09 15:49 -- Modeling / Refined: git-canvas-hjg4q - Extend the high-contrast mode to the control panel

**Type:** Modeling / Refine
**BC:** git-canvas
**Status after:** todo
**Summary:** Builder decisions: light black-on-white panel look, fully opaque panel, bold text at unchanged size, contrast verified with axe-core in headless Chromium (0 violations on every tab, collapsed panel and both dialogs). Scope, non-colour state cues (active tab, focus, disabled buttons, selected reflog entry) and standard-mode pixel identity made concrete; one [human-eye] projector criterion.
**ADRs written:** none (linked 0012)

---

## 2026-12-09 09:33 -- Work session ended

**Type:** Work / Session end
**Duration:** 1h08m (first batch start 08:25 to session end)
**Completed:** 4 (first-try PASS: 2, re-dispatched: 2, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-e9ggv: 1, git-canvas-fy2ag: 2, git-canvas-kyz2y: 1, git-canvas-q931w: 2
**Commits:** 9 (4 batch starts, 4 task commits, 1 session end)
**Vision-conformance:** none — batch aligns with vision
**Batch mix:** 75% product-facing / 25% harness / 0% bookkeeping (4 tasks)
**Carry-over:** none — working tree clean
**Notes:** Tasks arrived mid-run from a concurrent modeling session; the first claim of fy2ag was refused (INDEX Todo count 0) because its task files were not yet committed, and it was claimed once that session committed. The e9ggv squash-merge hit a false conflict: git's directory-rename detection treated doing/ -> done/ as a folder rename and moved the concurrently-claimed fy2ag task with it; resolved with `git reset --hard HEAD` (main tree had no foreign changes) and `git -c merge.directoryRenames=false merge --squash`, used for all later merges. fy2ag failed verification once (style switch not callable, reflog selection lost on switch, widths/fonts not centralised) and its iteration-2 check-6c finding was resolved by the builder choosing a prose-only, unenforced marker for ADR 0012's no-visual-literals rule. q931w failed once (high-contrast colours leaked into stored commit colours and share links); fixed in iteration 2. q931w's [human-eye] criterion is pending the builder's eye-check (greyscale screenshots in the session scratchpad). The checkpoint verb again refused `.agentheim/` paths; the conductor staged them explicitly. A `git add` slip left fy2ag's bookkeeping out of its task commit; it was amended into the same unpushed commit.

---

## 2026-12-09 09:32 -- Task verified and completed: git-canvas-q931w - Add a high-contrast mode for the canvas - a General-tab checkbox remembered in localStorage that draws labels, commits and edges so they stay distinguishable on a poor projector and for colour-blind viewers

**Type:** Work / Task completion
**Task:** git-canvas-q931w - Add a high-contrast mode for the canvas - a General-tab checkbox remembered in localStorage that draws labels, commits and edges so they stay distinguishable on a poor projector and for colour-blind viewers
**Summary:** high-contrast canvas mode, a General-tab checkbox remembered in localStorage
**Duration:** ~35m
**Verification:** PASS (iteration 2)
**Files changed:** 15
**Tests added:** 5
**ADRs written:** none (0012 amended)

---

## 2026-12-09 09:26 -- Verification failed: git-canvas-q931w - Add a high-contrast mode for the canvas

**Type:** Work / Verification failure
**Task:** git-canvas-q931w - Add a high-contrast mode for the canvas
**Iteration:** 1 of 3
**Reasons:** BranchColors.nextColor()/HEAD_COLOR read the active style, so commits and branches created in high-contrast mode store HC colours in the model (share links, standard mode after switching back)
**Iteration hint:** likely-fixable
**Next:** re-dispatched worker

---

## 2026-12-09 09:07 -- Batch started: [git-canvas-q931w]

**Type:** Work / Batch start
**Tasks:** git-canvas-q931w - Add a high-contrast mode for the canvas - a General-tab checkbox remembered in localStorage that draws labels, commits and edges so they stay distinguishable on a poor projector and for colour-blind viewers
**Parallel:** no (1 worker; only ready task)

---

## 2026-12-09 09:07 -- Task verified and completed: git-canvas-fy2ag - Collect the canvas's hard-coded colours, stroke widths and font sizes into one CanvasStyle object, with no visible change, as groundwork for a high-contrast mode

**Type:** Work / Task completion
**Task:** git-canvas-fy2ag - Collect the canvas's hard-coded colours, stroke widths and font sizes into one CanvasStyle object, with no visible change, as groundwork for a high-contrast mode
**Summary:** collect canvas colours, stroke widths and font sizes into CanvasStyle with a runtime style switch
**Duration:** ~30m
**Verification:** PASS (iteration 2; check 6c resolved by builder prose-only marker)
**Files changed:** 15
**Tests added:** 0
**ADRs written:** 0012

---

## 2026-12-09 08:35 -- Task verified and completed: git-canvas-kyz2y - Fix the reflog highlight - selecting the entry of a lost commit (e.g. HEAD@{5} m6 after an amend) draws no ring around that commit

**Type:** Work / Task completion
**Task:** git-canvas-kyz2y - Fix the reflog highlight - selecting the entry of a lost commit (e.g. HEAD@{5} m6 after an amend) draws no ring around that commit
**Summary:** reflog entries ring lost commits after a share-URL restore and follow the Show lost commits toggle
**Duration:** ~7m
**Verification:** PASS (iteration 1)
**Files changed:** 2
**Tests added:** 0
**ADRs written:** none

---

## 2026-12-09 08:33 -- Verification failed: git-canvas-fy2ag - Collect the canvas's hard-coded colours, stroke widths and font sizes into one CanvasStyle object

**Type:** Work / Verification failure
**Task:** git-canvas-fy2ag - Collect the canvas's hard-coded colours, stroke widths and font sizes into one CanvasStyle object
**Iteration:** 1 of 3
**Reasons:** runtime style switch not callable and unexercised, restoreCanvas-based switch drops the reflog selection ring, no pending-conflict comparison, stroke widths/font sizes still hard-coded while README/ADR 0012 claim otherwise
**Iteration hint:** likely-fixable
**Next:** re-dispatched worker

---

## 2026-12-09 08:29 -- Batch started: [git-canvas-kyz2y]

**Type:** Work / Batch start
**Tasks:** git-canvas-kyz2y - Fix the reflog highlight - selecting the entry of a lost commit (e.g. HEAD@{5} m6 after an amend) draws no ring around that commit
**Parallel:** yes (alongside git-canvas-fy2ag; both touch GitGraph highlight/selection rings, merged sequentially; git-canvas-q931w held — depends on fy2ag)

---

## 2026-12-09 08:29 -- Task verified and completed: git-canvas-e9ggv - When git gc keeps lost commits because the reflog still refers to them, tell the user which ones and that Expire reflog lets gc remove them

**Type:** Work / Task completion
**Task:** git-canvas-e9ggv - When git gc keeps lost commits because the reflog still refers to them, tell the user which ones and that Expire reflog lets gc remove them
**Summary:** git gc names lost commits kept by the reflog and points to Expire reflog
**Duration:** ~5m
**Verification:** PASS (iteration 1)
**Files changed:** 6
**Tests added:** 1
**ADRs written:** none

---

## 2026-12-09 08:28 -- Modeling / Captured: git-canvas-kyz2y - Fix the reflog highlight for lost commits

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** Builder report with share URL: selecting reflog entry HEAD@{5} (m6, lost after amend) draws no highlight ring. Reproduce, find root cause, fix; cover both "Show lost commits" states.

---

## 2026-12-09 08:25 -- Batch started: [git-canvas-fy2ag]

**Type:** Work / Batch start
**Tasks:** git-canvas-fy2ag - Collect the canvas's hard-coded colours, stroke widths and font sizes into one CanvasStyle object, with no visible change, as groundwork for a high-contrast mode
**Parallel:** yes (2nd worker alongside git-canvas-e9ggv; both touch GitGraph.kt/App.kt, merged sequentially; git-canvas-q931w held — depends on fy2ag)

---

## 2026-12-09 08:25 -- Batch started: [git-canvas-e9ggv]

**Type:** Work / Batch start
**Tasks:** git-canvas-e9ggv - When git gc keeps lost commits because the reflog still refers to them, tell the user which ones and that Expire reflog lets gc remove them
**Parallel:** no (1 worker; git-canvas-fy2ag/q931w not yet committed by a concurrent modeling session, left alone)

---

## 2026-12-09 08:24 -- Modeling / Captured: git-canvas-fy2ag, git-canvas-q931w, git-canvas-hjg4q - High-contrast mode

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo (git-canvas-fy2ag, git-canvas-q931w), backlog (git-canvas-hjg4q)
**Summary:** Switchable high-contrast mode for poor projectors and colour-blind viewers: first collect canvas styling into a CanvasStyle (refactor), then a localStorage-remembered General-tab checkbox with a high-contrast canvas style and an accessible commit palette, later the control panel.

---

## 2026-12-09 08:17 -- Work session ended

**Type:** Work / Session end
**Duration:** ~15m (batch start 08:11 to session end)
**Completed:** 2 (first-try PASS: 2, re-dispatched: 0, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-yk03x: 1, git-canvas-hknw8: 1
**Commits:** 4 (1 batch start, 2 task commits, 1 session end)
**Vision-conformance:** none — batch aligns with vision
**Batch mix:** 100% product-facing / 0% harness / 0% bookkeeping (2 tasks)
**Carry-over:** none — working tree clean
**Notes:** hknw8: a hard scroll failure did not reproduce in headless Chromium; the defect found was the 60vh list overflowing the viewport bottom (scrollbar/oldest entries off-screen) with wheel chaining into the panel — fixed with max-height 40vh + overscroll-behavior: contain, verified at 1024x768, 1280x720, 1280x800, 1920x1080. Its [human-eye] projector-readability criterion is pending the builder's eye-check. The checkpoint verb again refused `.agentheim/` paths as bookkeeping-path; the conductor staged the task moves explicitly. Merged develop rebuilt green (allTests, webpack, jvmJar, asciidoctor).

---

## 2026-12-09 08:17 -- Task verified and completed: git-canvas-hknw8 - Make the Reflog tab readable on a projector (entries 1rem bold) and fix the reflog list so older entries can be reached by scrolling

**Type:** Work / Task completion
**Task:** git-canvas-hknw8 - Make the Reflog tab readable on a projector (entries 1rem bold) and fix the reflog list so older entries can be reached by scrolling
**Summary:** reflog entries 1rem bold; reflog list fits the viewport and contains wheel scrolling
**Duration:** ~8m
**Verification:** PASS (iteration 1)
**Files changed:** 1
**Tests added:** 0
**ADRs written:** none

---

## 2026-12-09 08:14 -- Task verified and completed: git-canvas-yk03x - Show the app's current version number (the Gradle project version) in the control panel's About tab

**Type:** Work / Task completion
**Task:** git-canvas-yk03x - Show the app's current version number (the Gradle project version) in the control panel's About tab
**Summary:** show the Gradle project version in the About tab
**Duration:** ~4m
**Verification:** PASS (iteration 1)
**Files changed:** 3
**Tests added:** 0
**ADRs written:** none

---

## 2026-12-09 08:13 -- Modeling / Captured: git-canvas-e9ggv - git gc explains kept lost commits

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** After `Run garbage collection`, a message dialog names the lost commits gc kept because the reflog still refers to them and points to `Expire reflog`. Triggered by a report of gc "not removing" z7, which was correct behaviour (ADR 0011).

---

## 2026-12-09 08:10 -- Batch started: [git-canvas-hknw8, git-canvas-yk03x]

**Type:** Work / Batch start
**Tasks:** git-canvas-hknw8 - Make the Reflog tab readable on a projector (entries 1rem bold) and fix the reflog list so older entries can be reached by scrolling, git-canvas-yk03x - Show the app's current version number (the Gradle project version) in the control panel's About tab
**Parallel:** yes (2 workers; both touch index.html/App.kt, merged sequentially)

---

## 2026-12-09 08:09 -- Modeling / Captured: git-canvas-hknw8 - Reflog tab readability and scrolling

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** Reflog entries are raised to 1rem bold for projector use, and the reflog list's broken scrolling is fixed so the oldest entries can be reached and selected.

---

## 2026-12-09 08:03 -- Modeling / Captured: git-canvas-yk03x - Show the app's current version number in the About tab

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** The About tab shows `Version <x>`, sourced at build time from the Gradle project `version` in build.gradle.kts as the single source of truth (no commit hash, no git tag).

---

## 2026-12-08 18:15 -- Work session ended

**Type:** Work / Session end
**Duration:** 1h03m (batch start 17:12 to session end)
**Completed:** 3 (first-try PASS: 1, re-dispatched: 2, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-b5p4g: 1, git-canvas-hbw7k: 2, git-canvas-eakvx: 2
**Commits:** 6 (2 batch starts, 3 task commits, 1 session end)
**Vision-conformance:** none — batch aligns with vision
**Batch mix:** 100% product-facing / 0% harness / 0% bookkeeping (3 tasks)
**Carry-over:** none — working tree clean
**Notes:** eakvx iteration-1 verifier hint "task-under-specified" was conditional on no browser being available; the conductor re-dispatched because playwright/headless Chromium works in this project. The eakvx branch was merged with develop in its worktree before verification (append/append conflict in ReflogTest.kt, both kept); the verifier built and checked the merged state. The checkpoint verb refused `.agentheim/` paths (task move, BC README, ADR) as bookkeeping-path; the conductor staged them explicitly, as in earlier sessions.

---

## 2026-12-08 18:15 -- Task verified and completed: git-canvas-eakvx - Recover from a reflog entry - create a branch at it, check it out detached, or reset the current branch to it

**Type:** Work / Task completion
**Task:** git-canvas-eakvx - Recover from a reflog entry - create a branch at it, check it out detached, or reset the current branch to it
**Summary:** recover from a reflog entry: create branch, detached checkout, or reset to it
**Duration:** 25m
**Verification:** PASS (iteration 2)
**Files changed:** 6
**Tests added:** 1
**ADRs written:** none

---

## 2026-12-08 18:09 -- Task verified and completed: git-canvas-hbw7k - Let the reflog protect lost commits from git gc, and add an "Expire reflog" command that clears it so gc can remove them

**Type:** Work / Task completion
**Task:** git-canvas-hbw7k - Let the reflog protect lost commits from git gc, and add an "Expire reflog" command that clears it so gc can remove them
**Summary:** reflog protects lost commits from git gc, plus an Expire reflog command
**Duration:** 14m
**Verification:** PASS (iteration 2)
**Files changed:** 9
**Tests added:** 4
**ADRs written:** 0011 (amended)

---

## 2026-12-08 18:06 -- Verification failed: git-canvas-eakvx - Recover from a reflog entry - create a branch at it, check it out detached, or reset the current branch to it

**Type:** Work / Verification failure
**Task:** git-canvas-eakvx - Recover from a reflog entry - create a branch at it, check it out detached, or reset the current branch to it
**Iteration:** 1 of 3
**Reasons:** UI criteria and CLAUDE.md smoke test ticked on code review only, no browser exercise recorded; no blocking code defect found
**Iteration hint:** task-under-specified (conditional on no browser; overridden — playwright/headless Chromium is available in this project)
**Next:** re-dispatched worker

---

## 2026-12-08 18:04 -- Verification failed: git-canvas-hbw7k - Let the reflog protect lost commits from git gc, and add an "Expire reflog" command that clears it so gc can remove them

**Type:** Work / Verification failure
**Task:** git-canvas-hbw7k - Let the reflog protect lost commits from git gc, and add an "Expire reflog" command that clears it so gc can remove them
**Iteration:** 1 of 3
**Reasons:** Expire reflog keeps the newest entry even when it does not name the current HEAD (unlogged HEAD move via push into a checked-out remote branch; empty reflog from old share links), gc/highlight wiring unevidenced, no browser smoke test
**Iteration hint:** likely-fixable
**Next:** re-dispatched worker

---

## 2026-12-08 18:01 -- Batch started: [git-canvas-eakvx, git-canvas-hbw7k]

**Type:** Work / Batch start
**Tasks:** git-canvas-eakvx - Recover from a reflog entry - create a branch at it, check it out detached, or reset the current branch to it, git-canvas-hbw7k - Let the reflog protect lost commits from git gc, and add an "Expire reflog" command that clears it so gc can remove them
**Parallel:** yes (2 workers — both touch GitGraph.kt, App.kt, index.html, manual and git-canvas README; merged sequentially)

---

## 2026-12-08 18:01 -- Task verified and completed: git-canvas-b5p4g - Record a HEAD reflog per repo and show it as a list in the control panel, so trainers can show where HEAD pointed over time

**Type:** Work / Task completion
**Task:** git-canvas-b5p4g - Record a HEAD reflog per repo and show it as a list in the control panel, so trainers can show where HEAD pointed over time
**Summary:** HEAD reflog per repo with a Reflog tab in the control panel
**Duration:** 48m
**Verification:** PASS (iteration 1)
**Files changed:** 13
**Tests added:** 5
**ADRs written:** 0011

---

## 2026-12-08 17:12 -- Batch started: [git-canvas-b5p4g]

**Type:** Work / Batch start
**Tasks:** git-canvas-b5p4g - Record a HEAD reflog per repo and show it as a list in the control panel, so trainers can show where HEAD pointed over time
**Parallel:** no (1 worker — git-canvas-eakvx and git-canvas-hbw7k depend on git-canvas-b5p4g and follow in the next wave)

---

## 2026-12-08 17:11 -- Modeling / Captured: git-canvas-b5p4g, git-canvas-eakvx, git-canvas-hbw7k - HEAD reflog with recovery and gc protection

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** HEAD reflog per repo shown as a control-panel list (b5p4g, part of RepoSnapshot so undo and share URL carry it); recovery actions branch/checkout/reset from an entry (eakvx); gc keeps reflog-referenced commits plus an "Expire reflog" command (hbw7k). eakvx and hbw7k depend on b5p4g.

---

## 2026-12-08 08:45 -- Work session ended

**Type:** Work / Session end
**Duration:** 8m (batch start 08:37 to session end)
**Completed:** 1 (first-try PASS: 1, re-dispatched: 0, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-j9v6w: 1
**Commits:** 3 (1 batch start, 1 task commit, 1 session end)
**Vision-conformance:** none — batch aligns with vision
**Batch mix:** 0% product-facing / 100% harness / 0% bookkeeping (1 task)
**Carry-over:** none — working tree clean

---

## 2026-12-08 08:40 -- Task verified and completed: git-canvas-j9v6w - Replace whitespace with underscores in new branch and tag names instead of refusing them, as the user manual promises

**Type:** Work / Task completion
**Task:** git-canvas-j9v6w - Replace whitespace with underscores in new branch and tag names instead of refusing them, as the user manual promises
**Summary:** whitespace in new branch and tag names becomes an underscore
**Duration:** 4m
**Verification:** PASS (iteration 1)
**Files changed:** 5
**Tests added:** 0
**ADRs written:** 0007 (amended)

---

## 2026-12-08 08:37 -- Batch started: [git-canvas-j9v6w]

**Type:** Work / Batch start
**Tasks:** git-canvas-j9v6w - Replace whitespace with underscores in new branch and tag names instead of refusing them, as the user manual promises
**Parallel:** no (1 worker)

---

## 2026-12-08 10:00 -- Modeling / Captured: git-canvas-j9v6w - Replace whitespace with underscores in new branch and tag names instead of refusing them, as the user manual promises

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** The manual promises that whitespace in a new branch or tag name becomes an underscore, but branches with whitespace are refused as invalid (and tags only convert plain spaces). Normalize input (trim, whitespace -> `_`) for both before the ADR 0007 ref-name validation, and align the manual's naming-rules section.

---

## 2026-12-07 15:56 -- Work session ended

**Type:** Work / Session end
**Duration:** 5m (batch start 15:51 to session end)
**Completed:** 1 (first-try PASS: 1, re-dispatched: 0, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-k5h41: 1
**Commits:** 3 (1 batch start, 1 task commit, 1 session end)
**Vision-conformance:** none — batch aligns with vision
**Batch mix:** 0% product-facing / 100% harness / 0% bookkeeping (1 task)
**Carry-over:** none — working tree clean

---

## 2026-12-07 15:52 -- Task verified and completed: git-canvas-k5h41 - Fix the manual's Clone section - a clone gets the canonical layout, not the same layout as its source

**Type:** Work / Task completion
**Task:** git-canvas-k5h41 - Fix the manual's Clone section - a clone gets the canonical layout, not the same layout as its source
**Summary:** manual Clone section: clone keeps ids and colors and gets the canonical layout
**Duration:** 3m
**Verification:** PASS (iteration 1)
**Files changed:** 1
**Tests added:** 0
**ADRs written:** none

---

## 2026-12-07 15:51 -- Batch started: [git-canvas-k5h41]

**Type:** Work / Batch start
**Tasks:** git-canvas-k5h41 - Fix the manual's Clone section - a clone gets the canonical layout, not the same layout as its source
**Parallel:** no (1 worker)

---

## 2026-12-07 15:55 -- Modeling / Captured: git-canvas-k5h41 - Manual Clone section: canonical layout instead of "same layout"

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** The manual's Clone section still claims a clone has the same layout as its source; since ADR 0009 a clone gets the canonical layout. Reword it (ids and colors kept) and cross-reference the Tidy Layout subsection.

---

## 2026-12-07 15:50 -- Work session ended

**Type:** Work / Session end
**Duration:** 9m (batch start 15:41 to session end)
**Completed:** 1 (first-try PASS: 1, re-dispatched: 0, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-emdke: 1
**Commits:** 4 (1 layout migration, 1 batch start, 1 task commit, 1 session end)
**Vision-conformance:** none — batch aligns with vision
**Batch mix:** 0% product-facing / 100% harness / 0% bookkeeping (1 task)
**Carry-over:** none — working tree clean

---

## 2026-12-07 15:44 -- Task verified and completed: git-canvas-emdke - Document "Tidy layout" and the automatic canonical re-layout (after gc, clone, push, fetch, pull) in the user manual

**Type:** Work / Task completion
**Task:** git-canvas-emdke - Document "Tidy layout" and the automatic canonical re-layout (after gc, clone, push, fetch, pull) in the user manual
**Summary:** document Tidy layout and the automatic canonical re-layout in the user manual
**Duration:** 4m
**Verification:** PASS (iteration 1)
**Files changed:** 1
**Tests added:** 0
**ADRs written:** none

---

## 2026-12-07 15:41 -- Batch started: [git-canvas-emdke]

**Type:** Work / Batch start
**Tasks:** git-canvas-emdke - Document "Tidy layout" and the automatic canonical re-layout (after gc, clone, push, fetch, pull) in the user manual
**Parallel:** no (1 worker)

---

## 2026-12-07 09:15 -- Modeling / Captured: git-canvas-emdke - Document Tidy layout and automatic re-layout in the manual

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** A manual coverage check found the `Tidy layout` button and the automatic canonical re-layout after gc, clone, push, fetch and pull undocumented; add a manual section based on ADR 0009.

---

## 2026-12-07 09:00 -- Modeling / Vision decision: no bundled scenario library

**Type:** Modeling / Decision
**Summary:** Resolved the open vision question on scenario sources: scenarios stay purely user-generated and shared via URL ("Save as link"); a bundled preset library is out of scope and recorded as a non-goal in vision.md.

---

## 2026-12-02 18:46 -- Work session ended

**Type:** Work / Session end
**Duration:** 9m (batch start 18:37 to session end)
**Completed:** 1 (first-try PASS: 1, re-dispatched: 0, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-pr5cw: 1
**Commits:** 3
**Vision-conformance:** none — batch aligns with vision
**Batch mix:** 100% product-facing / 0% harness / 0% bookkeeping (1 task)
**Carry-over:** .agentheim/.dashboard/: left behind (owner: agentheim dashboard, local runtime artifact predating this session); left behind (user WIP, 1 files)

---

## 2026-12-02 18:45 -- Task verified and completed: git-canvas-pr5cw - Add Undo and Redo for user actions - in-memory stacks of canvas snapshots restored on Undo/Redo

**Type:** Work / Task completion
**Task:** git-canvas-pr5cw - Add Undo and Redo for user actions - in-memory stacks of canvas snapshots restored on Undo/Redo
**Summary:** add canvas-wide Undo and Redo via an in-memory snapshot history
**Duration:** 8m40s
**Verification:** PASS (iteration 1)
**Files changed:** 11
**Tests added:** 7
**ADRs written:** none

---

## 2026-12-02 18:37 -- Batch started: [git-canvas-pr5cw]

**Type:** Work / Batch start
**Tasks:** git-canvas-pr5cw - Add Undo and Redo for user actions - in-memory stacks of canvas snapshots restored on Undo/Redo
**Parallel:** no (1 worker)

---

## 2026-12-02 18:35 -- Modeling / Promoted: git-canvas-pr5cw - Add Undo and Redo for user actions - in-memory stacks of canvas snapshots restored on Undo/Redo

**Type:** Modeling / Promote
**BC:** git-canvas
**From → To:** backlog → todo

---

## 2026-12-02 17:45 -- Modeling / Re-id: git-canvas-1dlhv -> git-canvas-pr5cw

**Type:** Modeling / Refine
**BC:** git-canvas
**Summary:** The capture minted an out-of-grammar id (`1dlhv`: leading digit, `l` not in the token alphabet); renamed to `git-canvas-pr5cw` before promotion. Earlier commits carry the old `[git-canvas-1dlhv]` trailer.

---

## 2026-12-02 17:40 -- Modeling / Refined: git-canvas-pr5cw - Add Undo and Redo for user actions

**Type:** Modeling / Refine
**BC:** git-canvas
**Status after:** backlog
**Summary:** Builder decided: one canvas-wide history, repo management undoable, Tidy layout and lost-commits view not undoable, commit IDs reused after Undo. Acceptance criteria written.
**ADRs written:** 0010

---

## 2026-12-02 17:25 -- Capture / Updated: git-canvas-pr5cw - Redo added to scope

**Type:** Capture
**BC:** git-canvas
**Filed to:** backlog
**Summary:** Redo is now part of the task (was optional): redo stack, cleared by any new action after Undo.

---

## 2026-12-02 17:21 -- Capture / Captured: git-canvas-pr5cw - Add Undo (and optional Redo) for user actions

**Type:** Capture
**BC:** git-canvas
**Filed to:** backlog
**Summary:** Undo/Redo via an in-memory stack of canvas snapshots (not share links), with pre-capture analysis notes.

---

## 2026-12-02 17:01 -- Work session ended

**Type:** Work / Session end
**Duration:** ~12m (batch start 16:49 to session end)
**Completed:** 1 (first-try PASS: 0, re-dispatched: 1, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-k4v7d: 2
**Commits:** 3 (1 batch start, 1 task commit incl. the verification-failure log, 1 session end)
**Vision-conformance:** none — batch aligns with vision (equal histories look equal across repos, keeping training focus on history rather than shape)
**Batch mix:** 100% product-facing / 0% harness / 0% bookkeeping (1 task)
**Carry-over:** .agentheim/.dashboard/: left behind (owner: Agentheim dashboard, runtime state of the running /dashboard server)

---

## 2026-12-02 17:00 -- Task verified and completed: git-canvas-k4v7d - Canonical re-layout - recompute a repo's commit positions from its commit graph after gc, clone, fetch, pull and push, and on a manual button, so equal graphs look equal in every repo

**Type:** Work / Task completion
**Task:** git-canvas-k4v7d - Canonical re-layout - recompute a repo's commit positions from its commit graph after gc, clone, fetch, pull and push, and on a manual button, so equal graphs look equal in every repo
**Summary:** add canonical re-layout after gc, clone, push, fetch and pull plus a Tidy layout button
**Duration:** 11m
**Verification:** PASS (iteration 2)
**Files changed:** 4
**Tests added:** 0
**ADRs written:** none

---

## 2026-12-02 16:57 -- Verification failed: git-canvas-k4v7d - Canonical re-layout

**Type:** Work / Verification failure
**Task:** git-canvas-k4v7d - Canonical re-layout - recompute a repo's commit positions from its commit graph after gc, clone, fetch, pull and push, and on a manual button, so equal graphs look equal in every repo
**Iteration:** 1 of 3
**Reasons:** re-layout trigger compares commits AND refs, so push also re-lays out the pushing local repo and a ref-only fetch re-lays out (contradicts ADR 0009 Decision 4), README reworded to "commits or refs changed" without an ADR
**Iteration hint:** likely-fixable
**Next:** re-dispatched worker

---

## 2026-12-02 16:49 -- Batch started: [git-canvas-k4v7d]

**Type:** Work / Batch start
**Tasks:** git-canvas-k4v7d - Canonical re-layout - recompute a repo's commit positions from its commit graph after gc, clone, fetch, pull and push, and on a manual button, so equal graphs look equal in every repo
**Parallel:** no (1 worker)

---

## 2026-12-02 16:45 -- Modeling / Promoted: git-canvas-k4v7d - Canonical re-layout - recompute a repo's commit positions from its commit graph after gc, clone, fetch, pull and push, and on a manual button, so equal graphs look equal in every repo

**Type:** Modeling / Promote
**BC:** git-canvas
**From → To:** backlog → todo

---

## 2026-12-02 10:30 -- Modeling / Refined: git-canvas-k4v7d - Canonical re-layout

**Type:** Modeling / Refine
**BC:** git-canvas
**Status after:** todo
**Summary:** Fixed the layout rule set (unique row per commit in topological order with id-number tie-break; lanes main-first, then ref groups by fork row with origin/ stripped, then anonymous chains, then lost commits), restricted re-layout to gc/clone/fetch/pull/push and a `Tidy layout` button refused while pending, and kept Share-URL restores position-faithful. Acceptance criteria made concrete.
**ADRs written:** 0009

---

## 2026-12-02 10:05 -- Work session ended

**Type:** Work / Session end
**Duration:** ~1h40m (batch start 08:26 to session end)
**Completed:** 2 (first-try PASS: 1, re-dispatched: 1, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-w3n8h: 1, git-canvas-snjqw: 2
**Commits:** 6 (1 INDEX count reconcile, 1 batch start, 1 verification-failure log, 2 task commits, 1 session end); combined develop build after both merges: exit 0
**Vision-conformance:** none — batch aligns with vision (interactive rebase is core Git training content; readable labels after gc)
**Batch mix:** 100% product-facing / 0% harness / 0% bookkeeping (2 tasks)
**Carry-over:** .agentheim/.dashboard/: left behind (owner: Agentheim dashboard, runtime state of the running /dashboard server)

---

## 2026-12-02 09:13 -- Task verified and completed: git-canvas-snjqw - Add interactive rebase in place (rebase -i HEAD~n) - a plan dialog with pick/squash/fixup/drop and reordering, replayed onto the base commit

**Type:** Work / Task completion
**Task:** git-canvas-snjqw - Add interactive rebase in place (rebase -i HEAD~n) - a plan dialog with pick/squash/fixup/drop and reordering, replayed onto the base commit
**Summary:** add interactive rebase in place (rebase -i HEAD~n) with a pick/squash/fixup/drop plan dialog
**Duration:** 1h20m
**Verification:** PASS (iteration 2)
**Files changed:** 11
**Tests added:** 0
**ADRs written:** 0008

---

## 2026-12-02 09:40 -- Verification failed: git-canvas-snjqw - Add interactive rebase in place (rebase -i HEAD~n)

**Type:** Work / Verification failure
**Task:** git-canvas-snjqw - Add interactive rebase in place (rebase -i HEAD~n) - a plan dialog with pick/squash/fixup/drop and reordering, replayed onto the base commit
**Iteration:** 1 of 3
**Reasons:** new in-place conflict rule (reordering two marked commits) extends ADR 0006's "exactly when" rule without an ADR, README attributes it to ADR 0006
**Iteration hint:** likely-fixable
**Next:** re-dispatched worker

---

## 2026-12-02 08:57 -- Task verified and completed: git-canvas-w3n8h - Fix overlapping branch, remote-tracking and HEAD labels after git gc - the labels of the HEAD commit end up stacked on top of each other next to the wrong commit

**Type:** Work / Task completion
**Task:** git-canvas-w3n8h - Fix overlapping branch, remote-tracking and HEAD labels after git gc - the labels of the HEAD commit end up stacked on top of each other next to the wrong commit
**Summary:** re-attach all ref labels after git gc so branch, origin and HEAD labels stay on their commits
**Duration:** 34m
**Verification:** PASS (iteration 1)
**Files changed:** 1
**Tests added:** 0
**ADRs written:** none

---

## 2026-12-02 08:26 -- Batch started: [git-canvas-snjqw, git-canvas-w3n8h]

**Type:** Work / Batch start
**Tasks:** git-canvas-snjqw - Add interactive rebase in place (rebase -i HEAD~n) - a plan dialog with pick/squash/fixup/drop and reordering, replayed onto the base commit, git-canvas-w3n8h - Fix overlapping branch, remote-tracking and HEAD labels after git gc - the labels of the HEAD commit end up stacked on top of each other next to the wrong commit
**Parallel:** yes (2 workers; both touch GitGraph.kt - merge sequentially, w3n8h first as the smaller fix)

---

## 2026-12-02 08:45 -- Work session ended

**Type:** Work / Session end
**Duration:** ~36m (batch start 08:09 to session end)
**Completed:** 2 (first-try PASS: 2, re-dispatched: 0, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-bswsh: 1, git-canvas-td4wa: 1
**Commits:** 4 (1 batch start, 2 task commits, 1 session end)
**Vision-conformance:** none — batch aligns with vision (clean console during demos; README matches squash merge)
**Batch mix:** 50% product-facing / 0% harness / 50% bookkeeping (2 tasks)
**Carry-over:** .agentheim/.dashboard/: left behind (owner: Agentheim dashboard, runtime state of the running /dashboard server); left behind (user WIP, 1 files)

---

## 2026-12-02 08:24 -- Task verified and completed: git-canvas-bswsh - Stop the Konva warning "Looks like your canvas has a destroyed shape in it" while a graph is built step by step - a destroyed shape is still drawn on a hit canvas

**Type:** Work / Task completion
**Task:** git-canvas-bswsh - Stop the Konva warning "Looks like your canvas has a destroyed shape in it" while a graph is built step by step - a destroyed shape is still drawn on a hit canvas
**Summary:** detach lost-commit shapes with remove() instead of destroy() so Konva no longer warns about destroyed shapes
**Duration:** 24m
**Verification:** PASS (iteration 1)
**Files changed:** 4
**Tests added:** 0
**ADRs written:** none

---

## 2026-12-02 08:35 -- Modeling / Captured: git-canvas-w3n8h - Overlapping ref labels after git gc

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** After git gc the main/origin/main/HEAD labels of the HEAD commit are drawn stacked and away from their commit; realignCommits re-attaches only the current branch. Split out of git-canvas-k4v7d.

---

## 2026-12-02 08:16 -- Modeling / Promoted: git-canvas-snjqw - Add interactive rebase in place (rebase -i HEAD~n) - a plan dialog with pick/squash/fixup/drop and reordering, replayed onto the base commit

**Type:** Modeling / Promote
**BC:** git-canvas
**From → To:** backlog → todo

---

## 2026-12-02 08:45 -- Modeling / Refined: git-canvas-snjqw - Interactive rebase in place (rebase -i HEAD~n)

**Type:** Modeling / Refine
**BC:** git-canvas
**Status after:** todo
**Summary:** Scoped to in-place `rebase -i HEAD~n` with a plan dialog (pick/squash/fixup/drop, up/down reorder); unchanged leading picks are kept, squash results get id `<first>*(<range>)`, reordering two marked commits stops via the existing rebasing state. Concrete graph-shaped acceptance criteria added.
**Split into:** -
**ADRs written:** none

---

## 2026-12-02 08:30 -- Modeling / Captured: git-canvas-k4v7d - Canonical re-layout of a repo's commit graph

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** backlog
**Summary:** Recompute commit positions deterministically from the graph after gc, clone/fetch/pull/push and via a manual button, so a clone looks like its remote once their histories match (builder example: gc of a lost m7 leaves the clone skewed with overlapping labels). Layout rule set still to be designed in refinement.

---

## 2026-12-02 08:12 -- Task verified and completed: git-canvas-td4wa - Update the git-canvas README "Pending operation" entry for squash merge and the renamed "Save as link" button

**Type:** Work / Task completion
**Task:** git-canvas-td4wa - Update the git-canvas README "Pending operation" entry for squash merge and the renamed "Save as link" button
**Summary:** describe the squash Continue path and Save as link in the README pending-operation entry
**Duration:** 6m
**Verification:** PASS (iteration 1)
**Files changed:** 1
**Tests added:** 0
**ADRs written:** none

---

## 2026-12-02 08:09 -- Batch started: [git-canvas-bswsh, git-canvas-td4wa]

**Type:** Work / Batch start
**Tasks:** git-canvas-bswsh - Stop the Konva warning "Looks like your canvas has a destroyed shape in it" while a graph is built step by step - a destroyed shape is still drawn on a hit canvas, git-canvas-td4wa - Update the git-canvas README "Pending operation" entry for squash merge and the renamed "Save as link" button
**Parallel:** yes (2 workers; both may touch the git-canvas README - merge sequentially)

---

## 2026-12-02 08:25 -- Modeling / Refined: git-canvas-bswsh - Konva "destroyed shape" warning while building a graph step by step

**Type:** Modeling / Refine
**BC:** git-canvas
**Status after:** todo
**Summary:** Builder confirmed the saved link does not reproduce the warning; it appears only while building the graph step by step. Repro and acceptance criteria now target the incremental update paths instead of snapshot restore.

---

## 2026-12-02 08:15 -- Modeling / Captured: git-canvas-bswsh - Stop the Konva "destroyed shape" console warning

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** Konva warns that a destroyed shape is drawn on a hit canvas (Shape.drawHit, missing colorKey); find the destroy() call site whose shape stays in or returns to a layer and fix it. Builder repro state URL included; pre-existing per the r8kx4 baseline check.

---

## 2026-12-02 08:00 -- Modeling / Captured: git-canvas-td4wa - Update the git-canvas README "Pending operation" entry for squash merge and "Save as link"

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** Docs-only follow-up from the m7z8d verifier: the README's pending-operation entry should describe the squash Continue path (squashSuffix) and say "Save as link" instead of Share.

---

## 2026-12-01 09:45 -- Work session ended

**Type:** Work / Session end
**Duration:** ~65m (batch start 08:42 to session end)
**Completed:** 3 (first-try PASS: 3, re-dispatched: 0, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-r8kx4: 1, scenario-tdhv2: 1, git-canvas-m7z8d: 1
**Commits:** 6 (2 batch start, 3 task commits, 1 session end)
**Vision-conformance:** none — batch aligns with vision (squash merge is core Git training content; the action log helps retrace demos; "Save as link" clarifies the snapshot feature)
**Batch mix:** 100% product-facing / 0% harness / 0% bookkeeping (3 tasks)
**Carry-over:** .agentheim/.dashboard/: left behind (owner: Agentheim dashboard, runtime state of the running /dashboard server); left behind (user WIP, 1 files)

---

## 2026-12-01 09:24 -- Task verified and completed: git-canvas-m7z8d - Add merge --squash - a single commit without a second parent

**Type:** Work / Task completion
**Task:** git-canvas-m7z8d - Add merge --squash - a single commit without a second parent
**Summary:** add squash merge - a single commit without a second parent
**Duration:** 22m
**Verification:** PASS (iteration 1)
**Files changed:** 7
**Tests added:** 0
**ADRs written:** none

---

## 2026-12-01 09:07 -- Batch started: [git-canvas-m7z8d]

**Type:** Work / Batch start
**Tasks:** git-canvas-m7z8d - Add merge --squash - a single commit without a second parent
**Parallel:** no (1 worker; second wave after git-canvas-r8kx4 so the squash merge logs via the new action log)

---

## 2026-12-01 09:07 -- Task verified and completed: git-canvas-r8kx4 - Complete the console action log - every graph and repo action writes one Git-command-style line, so the browser console shows the full history of what happened

**Type:** Work / Task completion
**Task:** git-canvas-r8kx4 - Complete the console action log - every graph and repo action writes one Git-command-style line, so the browser console shows the full history of what happened
**Summary:** add a console action log - every graph and repo action writes one Git-command-style line
**Duration:** 28m
**Verification:** PASS (iteration 1)
**Files changed:** 7
**Tests added:** 0
**ADRs written:** none

---

## 2026-12-01 08:45 -- Task verified and completed: scenario-tdhv2 - Rename the Share button to "Save as link", give it a floppy-disk icon and the standard full-width button style, and move it to the bottom of the General tab below Clear graph

**Type:** Work / Task completion
**Task:** scenario-tdhv2 - Rename the Share button to "Save as link", give it a floppy-disk icon and the standard full-width button style, and move it to the bottom of the General tab below Clear graph
**Summary:** rename Share to Save as link with floppy icon and move it below Clear graph in the General tab
**Duration:** 6m
**Verification:** PASS (iteration 1)
**Files changed:** 4
**Tests added:** 0
**ADRs written:** none

---

## 2026-12-01 08:42 -- Batch started: [git-canvas-r8kx4, scenario-tdhv2]

**Type:** Work / Batch start
**Tasks:** git-canvas-r8kx4 - Complete the console action log - every graph and repo action writes one Git-command-style line, so the browser console shows the full history of what happened, scenario-tdhv2 - Rename the Share button to "Save as link", give it a floppy-disk icon and the standard full-width button style, and move it to the bottom of the General tab below Clear graph
**Parallel:** yes (2 workers — git-canvas-m7z8d held to next wave: it changes the same merge code in GitGraph.kt/App.kt as r8kx4 and should log via the new action log, per r8kx4 notes)

---

## 2026-12-01 09:05 -- Work session ended

**Type:** Work / Session end
**Duration:** ~45m (batch start 08:20 to session end)
**Completed:** 2 (first-try PASS: 1, re-dispatched: 1, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-h6v3t: 1, git-canvas-arwt4: 2
**Commits:** 5 (1 INDEX count reconcile, 1 batch start, 2 task commits, 1 session end); note: h6v3t's code + task move landed in a concurrent modeling session's commit 9033a09 (race between squash-merge and commit), 2945552 carries only its protocol entry
**Vision-conformance:** none — batch aligns with vision (canvas fills a zoomed-out projector window; consistent control panel buttons)
**Batch mix:** 100% product-facing / 0% harness / 0% bookkeeping (2 tasks)
**Carry-over:** .agentheim/.dashboard/: left behind (owner: Agentheim dashboard, runtime state of the running /dashboard server); left behind (user WIP, 1 files)

---

## 2026-12-01 08:38 -- Task verified and completed: git-canvas-arwt4 - Give the Push, Fetch and Pull buttons in the Remote tab icons and let them share the full panel width, matching the other control panel buttons

**Type:** Work / Task completion
**Task:** git-canvas-arwt4 - Give the Push, Fetch and Pull buttons in the Remote tab icons and let them share the full panel width, matching the other control panel buttons
**Summary:** give the Push, Fetch and Pull buttons icons and equal full-width layout in the Remote tab
**Duration:** 28m
**Verification:** PASS (iteration 2)
**Files changed:** 1
**Tests added:** 0
**ADRs written:** none

---

## 2026-12-01 08:24 -- Task verified and completed: git-canvas-h6v3t - Resize the Konva stage with the browser viewport, so the canvas fills the window after browser zoom or window resize

**Type:** Work / Task completion
**Task:** git-canvas-h6v3t - Resize the Konva stage with the browser viewport, so the canvas fills the window after browser zoom or window resize
**Summary:** resize the Konva stage with the browser viewport so the canvas fills the window after zoom or resize
**Duration:** 11m
**Verification:** PASS (iteration 1)
**Files changed:** 1
**Tests added:** 0
**ADRs written:** none

---

## 2026-12-01 08:55 -- Modeling / Captured: git-canvas-r8kx4 - Complete the console action log

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** Every graph and repo action (not pure UI) writes exactly one Git-command-style console line `[repo] command -> result`; refusals as console.warn; existing ad-hoc log lines are replaced by the uniform action log.

---

## 2026-12-01 08:31 -- Verification failed: git-canvas-arwt4 - Give the Push, Fetch and Pull buttons in the Remote tab icons and let them share the full panel width

**Type:** Work / Verification failure
**Task:** git-canvas-arwt4 - Give the Push, Fetch and Pull buttons in the Remote tab icons and let them share the full panel width
**Iteration:** 1 of 3
**Reasons:** buttons span the full row but are not equal width (137/142/128px) - Bulma is-expanded keeps flex-basis auto
**Iteration hint:** likely-fixable
**Next:** re-dispatched worker

---

## 2026-12-01 08:21 -- Batch started: [git-canvas-arwt4, git-canvas-h6v3t]

**Type:** Work / Batch start
**Tasks:** git-canvas-arwt4 - Give the Push, Fetch and Pull buttons in the Remote tab icons and let them share the full panel width, matching the other control panel buttons, git-canvas-h6v3t - Resize the Konva stage with the browser viewport, so the canvas fills the window after browser zoom or window resize
**Parallel:** yes (2 workers)

---

## 2026-12-01 08:21 -- Modeling / Promoted: git-canvas-m7z8d - Add merge --squash - a single commit without a second parent

**Type:** Modeling / Promote
**BC:** git-canvas
**From → To:** backlog → todo

---

## 2026-12-01 08:35 -- Modeling / Refined: git-canvas-m7z8d - Add merge --squash

**Type:** Modeling / Refine
**BC:** git-canvas
**Status after:** todo
**Summary:** Squash merge via a checkbox next to No fast-forward (mutually exclusive), commits immediately, single-parent commit with range id m4(f1..f3) in the current branch's color; conflicts reuse the MERGE pending state; acceptance criteria written.

---

## 2026-12-01 08:40 -- Modeling / Captured: scenario-tdhv2 - Share button becomes "Save as link"

**Type:** Modeling / Capture
**BC:** scenario
**Filed to:** todo
**Summary:** The Share button in the panel header suggests social-media sharing and looks out of place. Rename it to "Save as link", give it a floppy-disk icon and the standard full-width outlined style, and move it to the General tab directly below Clear graph; update manual and scenario README.

---

## 2026-12-01 08:22 -- Work session ended

**Type:** Work / Session end
**Duration:** ~10m (batch start 08:12 to session end)
**Completed:** 1 (first-try PASS: 1, re-dispatched: 0, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-gk980: 1
**Commits:** 4 (1 id fix, 1 batch start, 1 task commit, 1 session end)
**Vision-conformance:** none — batch aligns with vision (removes a runtime console error during training demos)
**Batch mix:** 100% product-facing / 0% harness / 0% bookkeeping (1 task)
**Carry-over:** .agentheim/.dashboard/: left behind (owner: Agentheim dashboard, runtime state of the running /dashboard server)

---

## 2026-12-01 08:17 -- Task verified and completed: git-canvas-gk980 - Fix "Cannot read properties of undefined (reading 'isDragging')" thrown by Konva when the pointer leaves the canvas

**Type:** Work / Task completion
**Task:** git-canvas-gk980 - Fix "Cannot read properties of undefined (reading 'isDragging')" thrown by Konva when the pointer leaves the canvas
**Summary:** import Konva Core for its side effects so Konva.DD exists and pointerleave no longer throws
**Duration:** 4m40s
**Verification:** PASS (iteration 1)
**Files changed:** 2
**Tests added:** 0
**ADRs written:** none

---

## 2026-12-01 08:25 -- Modeling / Captured: git-canvas-arwt4 - Push/Fetch/Pull buttons: icons and full width

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** The Push, Fetch and Pull buttons in the Remote tab lack icons and sit as small buttons at the left edge. Give each a Font Awesome icon and lay them out as three equal-width buttons spanning the full panel width, like the other control panel buttons.

---

## 2026-12-01 08:12 -- Batch started: [git-canvas-gk980]

**Type:** Work / Batch start
**Tasks:** git-canvas-gk980 - Fix "Cannot read properties of undefined (reading 'isDragging')" thrown by Konva when the pointer leaves the canvas
**Parallel:** no (1 worker)

---

## 2026-12-01 08:20 -- Modeling / Captured: git-canvas-h6v3t - Resize the Konva stage with the browser viewport

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** The Konva stage is sized once from window.innerWidth/innerHeight at startup and never updated, so after browser zoom-out or window enlargement the canvas stays at its old size and graphs get cut off. Fix with a window resize listener that updates stage width/height.

---

## 2026-12-01 08:15 -- Modeling / Captured: git-canvas-gk980 - Fix Konva isDragging TypeError on pointerleave

**Type:** Modeling / Capture
**BC:** git-canvas
**Filed to:** todo
**Summary:** Konva.DD is undefined because the bindings import only individual konva/lib modules, never _CoreInternals; Stage._pointerleave then throws on Konva.isDragging(). Fix by side-effect-importing konva/lib/Core once at startup.

---

## 2026-12-01 06:17 -- Work session ended

**Type:** Work / Session end
**Duration:** batch start 2026-11-30 08:24 to session end (work itself ~15m; final integration waited on the builder)
**Completed:** 2 (first-try PASS: 1, re-dispatched: 1, skipped: 0)
**Bounced:** 0
**Failed:** 0
**Escalated after verification:** 0
**Dispatches:** git-canvas-vbxva: 1, git-canvas-w4tnh: 2
**Commits:** 4 (1 batch start, 2 task commits, 1 session end)
**Vision-conformance:** none — batch aligns with vision (force push vs. lease is core Git training content; a narrower panel leaves more canvas for the graphs)
**Batch mix:** 100% product-facing / 0% harness / 0% bookkeeping (2 tasks)
**Carry-over:** .agentheim/.dashboard/: left behind (owner: Agentheim dashboard, runtime state of the running /dashboard server)

---

