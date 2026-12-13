---
id: git-canvas-tjjx3
title: A local tracking branch created by checking out <name> (DWIM) takes the colour of origin/<name> instead of the next palette colour
status: done
type: bug
context: git-canvas
created: 2026-12-13
completed: 2026-12-13
depends_on: []
blocks: []
tags: [branch-colors, remote-tracking, checkout, clone]
related_adrs: ["0005"]
related_research: []
prior_art: [git-canvas-pjz9w]
---

## Why
Builder report (2026-12-13, with screenshot and share link): in `my-repo-clone` the builder
checked out `zweig`, which only existed as `origin/zweig`, and committed `z6`. `z6` and the
`zweig` label were drawn in main's purple, not the pink of the `zweig` commits below
(`z3*(z3,z2)`, `z4*`, `z5*`). The branch looks like main and breaks the colour story the
demo relies on.

Cause: the DWIM checkout in `GitGraph` (around `GitGraph.kt:690`) creates the local branch with
`createBranchAt(id, remote.commit, BranchColors.nextColor())`. `BranchColors` is an app-wide
counter that is not restored with a share link, so after loading a link it starts again at
palette slot 0, which is main's colour. The `origin/<name>` label already carries the right
colour: `RemoteBranch.commitColor` is set from its tip commit's colour, which is the
branch colour from the origin repo.

## What
- In the DWIM checkout path, create the local tracking branch with the colour of its
  `origin/<name>` remote-tracking branch (`remote.commitColor`), not `BranchColors.nextColor()`.
- Nothing else changes: an explicit "create branch" still uses `nextColor()`, and so does the
  initial branch of a new repo.

## Acceptance criteria
- [x] Loading the share link from the builder report (see Notes), checking out `zweig` in
      `my-repo-clone` and committing gives a new commit and a `zweig` label in the same colour
      as `z5*` (the colour stored in `origin/zweig`), not main's colour.
- [x] The same holds without a share link: in a fresh session, create branch `feature` in
      `my-repo`, commit on it, clone, check out `feature` in the clone, commit. The new
      commit's stored `commitColor` equals the `feature` colour in `my-repo`.
- [x] The stored colour is a Standard-palette colour in high-contrast mode too (ADR 0012: the
      style only maps colours at draw time).
- [x] Checking out `origin/<name>` (detached HEAD) and creating a branch with the
      "create branch" command behave as before.
- [x] The git-canvas README entry for the DWIM checkout says that the tracking branch takes the
      colour of `origin/<name>`.
- [x] `sh gradlew allTests jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all`
      succeeds, and `try-it-out/` is refreshed via `sh gradlew updateTryItOut`.

## Notes
- Share link from the builder report (run on the dev server, `sh gradlew run`):
  `http://localhost:9090/#state=H4sIAAAAAAAAE-2XTW_iMBCG_0o0eylVUCEktPVti7oS0qpbdY8VB0MmwWpiI9vpB4j_vnISSiAJpNWmVaXeiD0zfmZszTus4BGlYoIDcWzg-KxHIo6ZHvtAzm2QuBAKyP0q_XVDYwQC8UvXfIENz3-CQKEG0rPhpfA7jMSURlmkmySeogRysVn--8TiiHIciYRrs-PYMEtNs5OYb87ogw0R43grFNMpX88GlbumHwsqkaegPIkiG2KUIfq3e6tZ5JGIhAQCP372LvrXv8AGpn4Lpcf8DoNIhEACGik05jyI2Ewzvllb2znS0ikh9YtI_SJSlkAjpOvB5fDSq0DSMjlCNCgROfVEKX_bRG6JaHCAaPABRF6JyD1A5H7ErZ2eLAf20umUyLwimfO_31ODJ-6elpiG9Uw7mbTO5pXZzg-wpam0BTWxYSopn82x2LMo47DXpDSVIRZ6anaPdU1JzYXUI-GnXRa2qT8hC2Ev11LkrEB1uRVDL8EkoGlo4Cc2zJH6QFZ5yKs0sXHxYB81nc3R355mCrk2GwFNotxlWwKJsdB4ta3QxKxlRb1f5YwF6BiVoqFBkzilCq0us04Cxpmad4glUSeSMx5aWlgSA3VmgNVZRmeq1Czggs0eOsQyFvtO7lEnt-y0-_oP-G4NS7A7rtmOISwDVhu6Zahqw0HJ0Kk2dPYN88bzajjH2YNINLFi8WjuJJAitsy9m9upvJL9COmOdcI404xGHWLFfVhPjFN5yOjOIsGxOGp03V5x2rgcetXzhvfl5416nWh37nifThyaPD5bJw7NIK3qxCvU8E1TiNeY6R3vqyXtShZKS6QxEBCShYyfbWI2FbV-lagN33Tka9BW1C6TtTtciDH38TktUlMFXAHPG1tmUFVcU5vcasNSqfLrejkdVnf14TGZrG7rS--0tqs3i7ARhp37OaIPpuOT3D3_q3lYHrpOUSAa6oP7rQ_f-vDZ-vDJvbhZX8x9v3BbbNZhJut_JJxGFg4TAAA`
- Prior art: git-canvas-pjz9w introduced the DWIM tracking-branch checkout.
- Related, deliberately out of scope: after a share-link restore `BranchColors` restarts at slot
  0, so a branch created with "create branch" can also get a colour that is already in use (for
  example main's). Picking the first palette colour not used by a live branch would fix that;
  capture separately if wanted.

## Outcome
Fix: the DWIM branch of `GitGraph.checkout` now calls `createBranchAt(id, remote.commit, remote.commitColor)`
(`src/jsMain/kotlin/graph/GitGraph.kt`), so the tracking branch takes the stored colour of `origin/<name>`.
`BranchColors.nextColor()` is untouched. The stored colour is always a Standard-palette colour (ADR 0012).
README "Checkout DWIM" entry updated. No ADR change needed (ADR 0005 says nothing about colour).

Runtime evidence (headless Chrome, static builds served on 8769 new / 8770 old, share-link state decoded after "Save as link"):
- Builder share link, checkout `zweig` in `my-repo-clone-2` + commit: OLD build stored `zweig` and new commit `z7` as
  `#A081EF` (main's purple, the bug); NEW build stores both as `#E39695`, equal to `z5*` / origin's zweig.
- Fresh session: `feature` created in `my-repo` (`#E39695`), commit, clone, checkout `feature`, commit: clone's
  `feature` and new commit `f3` are `#E39695`, same as in `my-repo`. Same result with high-contrast checked
  (stored colours stay Standard-palette).
- Console: no exceptions; only the expected clipboard-unavailable warning.
- `sh gradlew allTests jsBrowserProductionWebpack jvmJar asciidoctor` ok; `assembleSite updateTryItOut` run
  (try-it-out/manual.html timestamp-only change restored). Servers stopped.
