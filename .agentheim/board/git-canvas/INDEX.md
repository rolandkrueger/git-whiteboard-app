# git-canvas — Index

Catalog of everything in this bounded context: tasks by status, ADRs scoped to this BC,
research touching this BC, and concept synthesis pages.

> Updated by: `model` (tasks), `work` (BC-scoped ADRs, concept page links), `research` (BC-scoped reports).

---

## Tasks by status

<!-- task-counts:start -->
- **Backlog:** 0
- **Todo:** 1
- **Doing:** 1
- **Done:** 60
<!-- task-counts:end -->

### Todo
<!-- todo-list:start -->
- **git-canvas-nyxqb** — A newly created branch gets the first palette colour not used by any live branch on the canvas, so branches stop sharing colours after a share-link restore (bug) — `todo/git-canvas-nyxqb-new-branch-avoids-used-colors.md`
<!-- todo-list:end -->

### Doing
<!-- doing-list:start -->
- **git-canvas-tjjx3** — A local tracking branch created by checking out <name> (DWIM) takes the colour of origin/<name> instead of the next palette colour (bug) — `doing/git-canvas-tjjx3-tracking-branch-inherits-remote-color.md`
<!-- doing-list:end -->

### Done (current-month entries live; older months archived verbatim under `done-archive/` — kept for prior-art search, ADR-0039 convention)
<!-- done-list:start -->
- **git-canvas-vz9ep** — In high-contrast mode, draw commit IDs on an opaque plate like in standard mode, so long IDs stay readable (feature) — `done/git-canvas-vz9ep-hc-commit-id-plate.md`
- **git-canvas-dmnkj** — Give every repo an explicit default branch and let a clone check out the origin's default branch instead of whatever is currently checked out in the origin (feature) — `done/git-canvas-dmnkj-clone-checks-out-default-branch.md`
- **git-canvas-tfgbj** — In high-contrast mode, mark the checked-out branch label with a leading marker symbol ("▶ main") instead of only the *…* asterisks (feature) — `done/git-canvas-tfgbj-hc-checked-out-branch-marker.md`
- **git-canvas-t0840** — In high-contrast mode, make disabled filled buttons (e.g. the Add Repository confirm button) look disabled - not a black fill with an invisible dashed border (bug) — `done/git-canvas-t0840-hc-disabled-filled-button.md`
- **git-canvas-hjg4q** — Extend the high-contrast mode to the control panel (tabs, buttons, inputs, reflog list, dialogs) (feature) — `done/git-canvas-hjg4q-high-contrast-control-panel.md`
- **git-canvas-q931w** — Add a high-contrast mode for the canvas - a General-tab checkbox remembered in localStorage that draws labels, commits and edges so they stay distinguishable on a poor projector and for colour-blind viewers (feature) — `done/git-canvas-q931w-high-contrast-canvas.md`
- **git-canvas-fy2ag** — Collect the canvas's hard-coded colours, stroke widths and font sizes into one CanvasStyle object, with no visible change, as groundwork for a high-contrast mode (refactor) — `done/git-canvas-fy2ag-extract-canvas-style.md`
- **git-canvas-kyz2y** — Fix the reflog highlight - selecting the entry of a lost commit (e.g. HEAD@{5} m6 after an amend) draws no ring around that commit (bug) — `done/git-canvas-kyz2y-reflog-highlight-misses-lost-commit.md`
- **git-canvas-e9ggv** — When git gc keeps lost commits because the reflog still refers to them, tell the user which ones and that Expire reflog lets gc remove them (feature) — `done/git-canvas-e9ggv-gc-explains-kept-lost-commits.md`
- **git-canvas-hknw8** — Make the Reflog tab readable on a projector (entries 1rem bold) and fix the reflog list so older entries can be reached by scrolling (bug) — `done/git-canvas-hknw8-reflog-tab-readability-and-scrolling.md`
- **git-canvas-yk03x** — Show the app's current version number (the Gradle project version) in the control panel's About tab (feature) — `done/git-canvas-yk03x-show-version-in-about-tab.md`
- **git-canvas-eakvx** — Recover from a reflog entry - create a branch at it, check it out detached, or reset the current branch to it (feature) — `done/git-canvas-eakvx-recover-from-reflog-entry.md`
- **git-canvas-hbw7k** — Let the reflog protect lost commits from git gc, and add an "Expire reflog" command that clears it so gc can remove them (feature) — `done/git-canvas-hbw7k-reflog-protects-commits-from-gc.md`
- **git-canvas-b5p4g** — Record a HEAD reflog per repo and show it as a list in the control panel, so trainers can show where HEAD pointed over time (feature) — `done/git-canvas-b5p4g-head-reflog-record-and-panel.md`
- **git-canvas-j9v6w** — Replace whitespace with underscores in new branch and tag names instead of refusing them, as the user manual promises (bug) — `done/git-canvas-j9v6w-whitespace-to-underscore-in-branch-names.md`
- **git-canvas-k5h41** — Fix the manual's Clone section - a clone gets the canonical layout, not the same layout as its source (chore) — `done/git-canvas-k5h41-manual-clone-layout-wording.md`
- **git-canvas-emdke** — Document "Tidy layout" and the automatic canonical re-layout (after gc, clone, push, fetch, pull) in the user manual (chore) — `done/git-canvas-emdke-manual-tidy-layout.md`
- **git-canvas-pr5cw** — Add Undo and Redo for user actions - in-memory stacks of canvas snapshots restored on Undo/Redo (feature) — `done/git-canvas-pr5cw-undo.md`
- **git-canvas-k4v7d** — Canonical re-layout - recompute a repo's commit positions from its commit graph after gc, clone, fetch, pull and push, and on a manual button, so equal graphs look equal in every repo (feature) — `done/git-canvas-k4v7d-canonical-relayout.md`
- **git-canvas-snjqw** — Add interactive rebase in place (rebase -i HEAD~n) - a plan dialog with pick/squash/fixup/drop and reordering, replayed onto the base commit (feature) — `done/git-canvas-snjqw-interactive-rebase.md`
- **git-canvas-w3n8h** — Fix overlapping branch, remote-tracking and HEAD labels after git gc - the labels of the HEAD commit end up stacked on top of each other next to the wrong commit (bug) — `done/git-canvas-w3n8h-labels-overlap-after-gc.md`
- **git-canvas-bswsh** — Stop the Konva warning "Looks like your canvas has a destroyed shape in it" while a graph is built step by step - a destroyed shape is still drawn on a hit canvas (bug) — `done/git-canvas-bswsh-konva-destroyed-shape-warning.md`
- **git-canvas-td4wa** — Update the git-canvas README "Pending operation" entry for squash merge and the renamed "Save as link" button (chore) — `done/git-canvas-td4wa-readme-pending-operation-squash.md`
- **git-canvas-m7z8d** — Add merge --squash - a single commit without a second parent (feature) — `done/git-canvas-m7z8d-merge-squash.md`
- **git-canvas-r8kx4** — Complete the console action log - every graph and repo action writes one Git-command-style line, so the browser console shows the full history of what happened (feature) — `done/git-canvas-r8kx4-complete-console-action-log.md`
- **git-canvas-arwt4** — Give the Push, Fetch and Pull buttons in the Remote tab icons and let them share the full panel width, matching the other control panel buttons (feature) — `done/git-canvas-arwt4-remote-op-buttons-look-and-feel.md`
- **git-canvas-h6v3t** — Resize the Konva stage with the browser viewport, so the canvas fills the window after browser zoom or window resize (bug) — `done/git-canvas-h6v3t-resize-stage-with-viewport.md`
- **git-canvas-gk980** — Fix "Cannot read properties of undefined (reading 'isDragging')" thrown by Konva when the pointer leaves the canvas (bug) — `done/git-canvas-gk980-konva-dd-undefined-on-pointerleave.md`
<!-- done-list:end -->

### Backlog
<!-- backlog-list:start -->
<!-- backlog-list:end -->


## Pointers

- Knowledge half (ADRs / research / concepts / BC README) for this BC: `../../knowledge/contexts/git-canvas/INDEX.md`
