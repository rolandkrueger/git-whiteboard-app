---
id: git-canvas-k5h41
title: Fix the manual's Clone section - a clone gets the canonical layout, not the same layout as its source
status: done
type: chore
context: git-canvas
created: 2026-12-07
completed: 2026-12-07
depends_on: []
blocks: []
tags: [docs, manual, clone, layout]
related_adrs: [0009]
related_research: []
prior_art: [git-canvas-emdke, git-canvas-k4v7d, git-canvas-wv6va]
---

## Why
The verifier of git-canvas-emdke noticed that the Clone section of the user manual
(`src/docs/asciidoc/manual.adoc`, around line 149) still says a clone contains copies of all
commits "with the same ids, colors and layout" as its source. Since git-canvas-k4v7d (ADR 0009),
a new clone is laid out with the canonical layout (`CanonicalLayout.apply`), so its layout can
differ from the source's incremental layout.

## What
Reword that sentence in the Clone section: ids and colors stay the same, the layout is the
canonical layout (link to the `<<tidy-layout>>` subsection). Check the rest of the Clone/Remote
sections for any other claim of an identical layout and fix it the same way. Docs only.

## Acceptance criteria
- [x] The Clone section no longer claims the clone has the same layout as its source; it says ids and colors are kept and the clone is laid out with the canonical layout, with a cross-reference to `<<tidy-layout>>`.
- [x] No other passage in `manual.adoc` claims that a clone, push, fetch or pull keeps an identical layout where the canonical re-layout applies (per ADR 0009 / `App.kt`).
- [x] `sh gradlew asciidoctor --warning-mode all` succeeds without new warnings; cross-references resolve.

## Outcome
Reworded the Clone sentence in `src/docs/asciidoc/manual.adoc`: ids and colors kept, layout is the canonical layout (xref to tidy-layout). No other passage claimed an identical layout. asciidoctor build succeeds.

Verification: PASS (iteration 1) - checked against ADR 0009 and the clone handler in App.kt; whole manual re-grepped for stale layout claims.
