---
id: git-canvas-emdke
title: Document "Tidy layout" and the automatic canonical re-layout (after gc, clone, push, fetch, pull) in the user manual
status: done
type: chore
context: git-canvas
created: 2026-12-07
completed: 2026-12-07
depends_on: []
blocks: []
tags: [docs, manual, layout]
related_adrs: [0009]
related_research: []
prior_art: [git-canvas-k4v7d, git-canvas-vj6gr]
---

## Why
A manual coverage check (2026-12-07) found that the `Tidy layout` button on the General tab is
only mentioned in passing in the Undo/Redo section ("not undoable"); what it does is not
described. The automatic canonical re-layout after `Run garbage collection`, clone, push, fetch
and pull is not mentioned at all, although trainers see the graph rearrange itself during a demo
and should know why.

## What
Extend `src/docs/asciidoc/manual.adoc` in the section "Working With the Git Graph" (or a new
subsection there) with:
- **Tidy layout:** the button on the `General` tab recomputes the commit positions of the active
  repository from its commit graph: one row per commit (parents below children), `main` (or
  `master`) in the first lane, then other branches (local and their `origin/` counterparts share
  a lane) ordered by where they fork off, then unlabeled chains, then lost commits. Equal graphs
  thus look the same in every repository. Refused while a conflict is pending; not undoable
  (cross-reference <<undo-redo>>).
- **Automatic re-layout:** the same layout is applied automatically after `Run garbage
  collection`, `Clone`, and after push/fetch/pull in the repository whose commits changed (the
  remote after a push, the local repository after fetch or pull). Other operations keep the
  incremental layout; restoring a saved link keeps the saved positions.

Source of truth for the behavior: ADR 0009, git-canvas README "Canonical layout", task
git-canvas-k4v7d. Docs only, no code changes.

## Acceptance criteria
- [x] `manual.adoc` describes the `Tidy layout` button: where it is, what it does (lane/row order as above), that it is refused while a conflict is pending and that it is not undoable.
- [x] `manual.adoc` states that the layout is recomputed automatically after `Run garbage collection`, clone, push (remote repository), fetch and pull (local repository), and that saved links keep their positions.
- [x] The described behavior matches ADR 0009 and `graph/CanonicalLayout.kt` (no invented rules).
- [x] `sh gradlew asciidoctor --warning-mode all` succeeds without new warnings; cross-references resolve.

## Outcome
Added subsection "Tidy Layout" (anchor tidy-layout) to manual.adoc under "Working With the Git Graph": button, row/lane rules, refused while pending, not undoable, and automatic re-layout triggers (gc, clone, push->remote, fetch/pull->local, only when commits changed; saved links keep positions). Asciidoctor build succeeded.

Verification: PASS (iteration 1) - every claim checked against ADR 0009, CanonicalLayout.kt and App.kt.
