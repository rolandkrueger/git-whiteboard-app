# git-canvas — Index

Catalog of everything in this bounded context: tasks by status, ADRs scoped to this BC,
research touching this BC, and concept synthesis pages.

> Updated by: `model` (tasks), `work` (BC-scoped ADRs, concept page links), `research` (BC-scoped reports).

---

## Tasks by status

<!-- task-counts:start -->
- **Backlog:** 0
- **Todo:** 1
- **Doing:** 0
- **Done:** 43
<!-- task-counts:end -->

### Todo
<!-- todo-list:start -->
- **git-canvas-emdke** — Document "Tidy layout" and the automatic canonical re-layout (after gc, clone, push, fetch, pull) in the user manual (chore) — `todo/git-canvas-emdke-manual-tidy-layout.md`
<!-- todo-list:end -->

### Doing
<!-- doing-list:start -->
<!-- doing-list:end -->

### Done (most recent 30; older entries archived verbatim under `done-archive/` — kept for prior-art search, ADR-0039 convention)
<!-- done-list:start -->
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

## ADRs scoped to this BC

<!-- adr-local:start -->
- **0010** — Undo and Redo via an in-memory history of whole-canvas snapshots (one timeline for all repos, exact commit ID reset); amends ADR 0004 — `knowledge/decisions/0010-undo-redo-via-canvas-snapshot-history.md`
- **0009** — Canonical commit layout computed from the commit graph (unique row per commit in topological order, lanes main-first by fork row); amends ADR 0001 — `knowledge/decisions/0009-canonical-commit-layout.md`
- **0008** — Interactive rebase conflicts when two marked commits are reordered (stop at the later one in plan order); amends ADR 0006 — `knowledge/decisions/0008-interactive-rebase-conflict-on-reordered-marked-commits.md`
- **0007** — Branch short codes for commit IDs and Git ref-name rules instead of first-letter uniqueness — `knowledge/decisions/0007-branch-short-codes-and-git-ref-name-rules.md`
- **0006** — Conflict demonstration without file contents: a commit-level conflict marker; merge/pull and rebase stop on a conflict until Continue or Abort — `knowledge/decisions/0006-conflict-demonstration-without-file-contents.md`
- **0001** — Multi-repo canvas layout strategy — `knowledge/decisions/0001-multi-repo-canvas-layout.md`
- **0004** — Shared commit ID allocator across repos — `knowledge/decisions/0004-shared-commit-id-allocator.md`
- **0005** — Remote operations model — `knowledge/decisions/0005-remote-operations-model.md`
<!-- adr-local:end -->

## Research touching this BC

<!-- research-local:start -->
<!-- research-local:end -->

## Concepts

<!-- concepts:start -->
<!-- concepts:end -->

## Pointers

- BC README (ubiquitous language, invariants): `README.md`
