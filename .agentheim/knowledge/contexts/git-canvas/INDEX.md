## ADRs scoped to this BC

<!-- adr-local:start -->
- **0012** — Canvas styling is a view setting held in `CanvasStyle` (not in snapshots, undo/redo, action log or share links); a style switch re-renders all repos and keeps the reflog selection; no-literals rule is prose-only — `knowledge/decisions/0012-canvas-style-is-a-view-setting.md`
- **0011** — HEAD reflog per repo, stored as an optional field of the repo snapshot (carried by Undo/Redo and share URLs; not written for push into a remote) — `knowledge/decisions/0011-head-reflog-model-and-snapshot-field.md`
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
- Task board (tasks by status) for this BC: `../../../board/git-canvas/INDEX.md`
