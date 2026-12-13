---
id: git-canvas-bswsh
title: Stop the Konva warning "Looks like your canvas has a destroyed shape in it" while a graph is built step by step - a destroyed shape is still drawn on a hit canvas
status: done
type: bug
context: git-canvas
created: 2026-12-02
completed: 2026-12-02
depends_on: []
blocks: []
tags: [konva, rendering, console, destroy]
related_adrs: [0003]
related_research: []
prior_art: [git-canvas-gk980]
---

## Why
The browser console shows this warning (reported by the builder, and seen repeatedly by the
verifiers of git-canvas-r8kx4 and git-canvas-m7z8d during ordinary graph operations):

    Konva warning: Looks like your canvas has a destroyed shape in it. Do not reuse shape
    after you destroyed it. If you want to reuse shape you should call remove() instead of destroy()

It pollutes the console that now doubles as the action log (git-canvas-r8kx4), and it signals a
real rendering bug: a shape that was destroyed is still a child of a layer.

## What
Mechanism (Konva 10.3.0, `konva/lib/Shape.js` `drawHit`): the warning fires when a shape without
a `colorKey` is drawn on the hit canvas. `destroy()` deletes the shape's `colorKey`; so some
shape is destroyed and afterwards still sits in (or is re-added to) a layer/group that gets
redrawn. Candidate call sites that destroy Konva nodes (`grep -rn "destroy()" src/jsMain/kotlin`):
`CommitCircle` (circle, badge, badgeMark), `CommitLabel`, `CommitIdLabel`, `CommitEdge`,
`Line`, `LabelConnector`, `RepoRegion`, `GitGraph.destroy` / `pendingRings`, and `App.kt:247`.
Likely shapes of the bug: a component destroys a shape it later re-adds (e.g. a badge that is
toggled), or a shape is destroyed twice / destroyed but kept in a collection that is re-added on
rebuild (growth re-layout, branch move, label move).

Find the offending call site(s) and fix them so no destroyed shape stays in or returns to a layer:
either stop reusing the object (create a new shape) or use `remove()` where the object is meant to
be re-added. Keep graph semantics and rendering otherwise unchanged.

Reproduction: the warning appears while a graph is built **step by step** on the canvas, not when
a finished graph is restored. The builder confirmed (2026-12-02) that opening a saved link of a
graph that had shown the warning does **not** reproduce it. So suspect the incremental update paths
(adding commits, moving branch/HEAD labels, growth re-layout, rebase copies, lost commits, clone),
not the snapshot restore.

For reference, the state the builder had built step by step when the warning appeared (restoring it
does not trigger the warning; rebuild it by hand instead: commits m1-m3 on main, branch test with
x4, x5, commit m6 and m7 on main, rebase producing m7*, plus a clone my-repo-clone with origin refs):

    http://localhost:9090/#state=H4sIAAAAAAAAE-2XTY_aMBCG_8v0VhkVEgiQWxdtJaRqu9oeKw4mmQRLjo1sp80K8d8rO6EbCInYD3aRyi1xnJlnJqP3jTfwG5VmUkDoERBYmJnMMmbmMYQTAgrXUkP4a-Ou7miGEEL22LN3QKD4kSQaDYR9Ao-165TLJeVlpLs8W6KCcLxb_vmHZZwKnMlcGPvEIxC5rWUmFtscAyDAmcB7qZlxfH0CunrV3aypQuFARc45gQxVivH9wWoZeSa5VBDCp6_9yeD2GxBg-rvUZi4eMOEyhTChXKPdLhLOIsPEbm1LdkheA2nQilQWcHYkv4HkdSB574BUDBtIfh1psI_kn4p060-D6ehlSKMG0rAdyRVwbqQsaCCNOj7cyV16zSyNPzeYgg6m4IxMCwJLRUW0wrokUCbgAMhQlWJNsqoq2gj0Siozk7FTMfhXukFt4GAiGpHdFLVNQD2wActvaGrZFwRWSGMIN1XEG1fXvFZQjIZGK4yfctk2bq34ZtLgzVMjFpa4KcS9iEuBdTnuDft1RZ4Go-OaPGnV5OFVk_8fTfYvT5P9D9Dk8TtrslH5s11iT5G9y3CJcYe_f7xLHNPybpfI19oopBmEIBVLmfiyC3qiffjPtY9mxl3MWsbibX3lAddyLmIs3GQ3vGYDojKZMtrRHtoWVNsq4GN1bzt9q-fVnWvfuCZei3EF18PE1biuh4mLO0y84sc9eANFvih9DE6Xx8X2L8vH0J6IEQAA

The verifiers also saw the warning (3 per step) on a fresh page for simple steps such as creating a
branch and adding a commit on it, so a short step-by-step script should reproduce it.

## Acceptance criteria
- [x] Rebuilding the builder's graph step by step on a fresh page (main m1-m3, branch with two commits, more commits on main, a rebase, a clone with push/fetch) produces no "destroyed shape" warning in the browser console.
- [x] A scripted step-by-step headless-Chrome session on a fresh page (create branch, commit on it, checkout, merge incl. conflict + Continue/Abort, rebase, reset with lost commits, toggle "Show lost commits", GC, add repo + clone, push/fetch/pull, Save as link + reload) produces no "destroyed shape" warning; the same script run against the current develop build does produce it (control).
- [x] The root cause (which call site destroyed which shape and how it got drawn again) is written into the task's `## Outcome`.
- [x] No other new console warnings or errors; the action log lines are unchanged.
- [x] Full verification build passes (`sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all`).

## Notes
- Konva hint from the warning: `remove()` detaches a node but keeps it reusable; `destroy()` makes it unusable.
- The warning was confirmed as pre-existing (not caused by r8kx4) by the r8kx4 verifier's baseline build.
- If, mid-investigation, the call site turns out to be several independent ones, fix all of them in this task; only split out a follow-up if a fix would require a broader refactor of `GitGraph` rendering.

## Outcome
Root cause: `Commit.show(doShow, layer)` (src/jsMain/kotlin/graph/Commit.kt), called by `GitGraph.showLostCommits` for every lost commit after most operations, did `removeFrom(layer)` and then `render(layer)`. `removeFrom` calls `CommitCircle.removeFrom`, which `destroy()`s the circle, the `CommitIdLabel` rect and text and the conflict badge. `render` then re-added those same destroyed Konva nodes with `layer.add`. `destroy()` deletes `colorKey`, so the next hit-canvas draw of the re-added, listening shapes (circle, id rect; the text and badge shapes in the scan too) logged the warning (3 per redraw for a lost commit). Edges are rebuilt by `render`, so they were unaffected. Restoring a saved link builds fresh shapes, hence no warning there.

Fix: `Commit.show` now detaches the circle with the new `CommitCircle.detach()` / `CommitIdLabel.detach()` (Konva `remove()`, shape stays reusable, double-click handlers survive) and only destroys the edges; added the `remove()` binding to `Node` in konvajs/KonvaBindings.kt.

Verification: headless-Chrome script (hooked `Shape.drawHit` and `Node.destroy`) on a fresh page: commit, conflicting commit, amend, branch, commit, reset, hide/show lost, merge, rebase, GC, clone, push/fetch/pull. Control build (unfixed develop): 3-5 warnings per step from the amend onwards, stack ending in `Commit.show`/`removeFrom`. Fixed build: 0 warnings, no errors, action log unchanged. Full verification build passes. Key files: Commit.kt, CommitCircle.kt, CommitIdLabel.kt, KonvaBindings.kt.
