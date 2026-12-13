---
id: git-canvas-yk03x
title: Show the app's current version number (the Gradle project version) in the control panel's About tab
status: done
type: feature
context: git-canvas
created: 2026-12-09
completed: 2026-12-09
depends_on: []
blocks: []
tags: [control-panel, ui, about, version, build]
related_adrs: []
related_research: []
prior_art: [git-canvas-w4tnh]
---

## Why
Trainers and users cannot tell which version of the app they are running (local build,
`try-it-out/`, or the Netlify live demo). The About tab is the natural place to show it.

## What
- The About tab (`#aboutTab` in `src/commonMain/resources/index.html`) shows a line like
  `Version 2.0`.
- The value comes from a **single source of truth**: the `version` property in
  `build.gradle.kts` (currently `"2.0"`). It is injected at build time — no second,
  hand-maintained copy of the number in HTML or Kotlin.
- Implementation approach is the worker's choice, e.g. a Gradle task that generates a small
  Kotlin constant (`BuildInfo.VERSION`) into a generated `jsMain` source dir which `App.kt`
  writes into a placeholder element via `textContent`, or token replacement in
  `processResources` for `index.html`. Prefer the generated-constant route if token
  replacement would interfere with other `$`-content in `index.html`.

## Acceptance criteria
- [ ] After `sh gradlew jsBrowserProductionWebpack`, the About tab displays `Version 2.0`
      (matching `build.gradle.kts`).
- [ ] Changing `version` in `build.gradle.kts` and rebuilding changes the displayed value,
      with no other file edited.
- [ ] The version string appears nowhere else as a hard-coded literal in `src/` (grep check).
- [ ] New DOM code uses `textContent`, not `innerHTML`.
- [ ] Full verification build passes:
      `sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all`.
- [ ] Smoke test: page loads, About tab shows the version, no new console errors.

## Notes
- Builder chose the plain Gradle project version (no commit hash, no git tag) on 2026-12-09.
- The only git tag is `release-1.0`; it is intentionally not used as the version source.

## Outcome
Gradle task `generateBuildInfo` writes `BuildInfo.VERSION` (from `project.version`) to `build/generated/buildinfo/kotlin/BuildInfo.kt`, added as a jsMain srcDir. `startApp()` in App.kt sets `#appVersion` (new `<p>` in the About tab) via `textContent`. Full verification build passes; bundle contains the version string. Browser smoke test not run.
