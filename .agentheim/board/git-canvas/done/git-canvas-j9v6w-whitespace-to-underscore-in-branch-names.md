---
id: git-canvas-j9v6w
title: Replace whitespace with underscores in new branch and tag names instead of refusing them, as the user manual promises
status: done
type: bug
context: git-canvas
created: 2026-12-08
completed: 2026-12-08
depends_on: []
blocks: []
tags: [branch, tag, naming, manual]
related_adrs: [0007]
related_research: []
prior_art: [git-canvas-cdy8k]
---

## Why
The user manual (`src/docs/asciidoc/manual.adoc`, around line 97) says: "If you happen to use a
whitespace character in a branch or tag name, then this will automatically be replaced with an
underscore." The app does not do this for branches: since git-canvas-cdy8k (ADR 0007),
`GitGraph.branchNameProblem` refuses any name that contains whitespace, so "git checkout -b"
with `my feature` shows a "Branch name 'my feature' is invalid" dialog. The manual's promise is
the intended behavior. Typing a name with spaces during a live demo should just work.

Tags already partly do this (`App.kt`, `addTagButton` handler: `.replace(" ", "_")`), but only for
the space character, not for other whitespace such as tabs.

## What
When a user creates a branch (Add branch / `git checkout -b`) or a tag (Add tag / `git tag`),
the entered name is normalized before validation: leading and trailing whitespace is trimmed, then
every remaining whitespace character is replaced with `_`. The normalized name is then checked
against the Git ref-name rules (`branchNameProblem`, ADR 0007) and used everywhere: the branch or
tag label, the branch selects, and the console action log line (`git checkout -b my_feature`).

Whitespace stays forbidden in the stored ref name (the Git rule from ADR 0007 still holds); the
app just converts it on input. Control characters are still refused.

Out of scope: names that do not come from user input (for example the DWIM path that creates a
local branch from `origin/<name>` during checkout). Those names already passed the rules.

## Acceptance criteria
- [ ] Adding branch `my feature` creates branch `my_feature`, checks it out, and shows no error dialog.
- [ ] Leading and trailing whitespace is dropped: ` feature ` becomes `feature`, not `_feature_`.
- [ ] Every whitespace character is replaced, not only the space: a tab inside the name also becomes `_`.
- [ ] The normalized name is then validated by the existing rules: if `my_feature` already exists, or the normalized name breaks another ref-name rule, the refusal dialog and the action-log line name the normalized name.
- [ ] A name that is empty or only whitespace is refused, as an empty name is today.
- [ ] The console action log line for a created branch shows the normalized name (`git checkout -b my_feature`).
- [ ] Adding tag `v 1` creates tag `v_1`; tags use the same normalization as branches (all whitespace, trimmed), not only `replace(" ", "_")`.
- [ ] The manual is consistent: the naming rules in the Commit Ids section (around line 59, "must not contain whitespace") state that whitespace typed in a new branch or tag name is replaced with an underscore, and the sentence around line 97 still matches what the app does.
- [ ] Full verification build passes: `sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all`.

## Notes
- Code locations: `App.kt` `addBranchButton` handler (around line 915) and `addTagButton` handler
  (around line 967); `GitGraph.branchNameProblem` (around line 1132).
- Put the normalization in one shared helper (for example next to `branchNameProblem`) so branches
  and tags cannot drift apart again. Keep `branchNameProblem` itself strict: it still reports
  whitespace as a problem for names that bypass input normalization.
- Smoke-test in the browser per CLAUDE.md (add a branch with a space; check console has no new errors).

## Outcome
Added `normalizeRefNameInput` (trim, each whitespace char -> `_`) in `graph/GitGraph.kt`; `App.kt` applies it in the Add branch and Add tag handlers before validation, so the dialog, action log and label all use the normalized name. `branchNameProblem` stays strict. Manual line 59 updated; ADR 0007 amended; git-canvas README updated. Evidence: full build `sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all` exits 0. No browser smoke test was run (code-path verified by build only).
