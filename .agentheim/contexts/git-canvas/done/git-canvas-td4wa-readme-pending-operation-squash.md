---
id: git-canvas-td4wa
title: Update the git-canvas README "Pending operation" entry for squash merge and the renamed "Save as link" button
status: done
type: chore
context: git-canvas
created: 2026-12-02
completed: 2026-12-02
depends_on: []
blocks: []
tags: [readme, docs, squash, pending]
related_adrs: [0006]
related_research: []
prior_art: [git-canvas-m7z8d, git-canvas-c35ww]
---

## Why
The verifier of git-canvas-m7z8d (squash merge) noted that the git-canvas README's
"Pending operation / merging state" entry is out of date. It still says `continuePending`
always creates "the normal unmarked merge commit" and does not mention that a pending squash
merge creates the unmarked squash commit instead. The same entry also still lists `Share` as a
refused action, although scenario-tdhv2 renamed that button to "Save as link".

## What
Edit only the "Pending operation / merging state" bullet in
`.agentheim/contexts/git-canvas/README.md`:

- Mention that a squash merge (`merge --squash`, git-canvas-m7z8d) uses the same conflict rule
  and pending state, that `PendingOperation` records it as a squash (`squashSuffix`), and that
  `continuePending` then creates the unmarked single-parent squash commit with the range id
  instead of a merge commit.
- Replace `Share` in the list of refused actions with `Save as link`.

Documentation only; no code changes.

## Acceptance criteria
- [ ] The "Pending operation / merging state" entry states that `continuePending` creates the unmarked squash commit (single parent, range id) for a pending squash merge and the normal unmarked merge commit otherwise, and names `PendingOperation.squashSuffix`.
- [ ] The entry's list of actions refused while pending says `Save as link` instead of `Share`; `grep -n "Share" .agentheim/contexts/git-canvas/README.md` finds no reference to a Share button.
- [ ] The names used match the code (`grep -n "squashSuffix" src/jsMain/kotlin/graph/PendingOperation.kt src/jsMain/kotlin/graph/GitGraph.kt` finds them).
- [ ] No other README sections and no source files are changed.

## Notes
Source: verifier non-blocking note on git-canvas-m7z8d (2026-12-01); the stale `Share` reference was
spotted while capturing this task.

## Outcome
Updated the "Pending operation / merging state" bullet in the git-canvas README: squash merge shares the conflict rule, `PendingOperation.squashSuffix`, `continuePending` creates the unmarked squash commit vs. the normal merge commit; `Share` replaced by `Save as link`.
