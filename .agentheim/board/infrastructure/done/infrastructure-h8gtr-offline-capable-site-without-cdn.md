---
id: infrastructure-h8gtr
title: Make the static site fully offline-capable by bundling Bulma and Font Awesome via npm and dropping Google Fonts from the manual
status: done
type: chore
context: infrastructure
created: 2026-12-13
completed: 2026-12-13
depends_on: []
blocks: []
tags: [build, offline, cdn, bulma, fontawesome, static-hosting]
related_adrs: ["0013"]
related_research: []
prior_art: []
---

## Why
The app is fully client-side and is deployed as a static site (`sh gradlew assembleSite` ->
`build/site` with `index.html`, `GitWhiteboardApp.js`, `manual.html`; `updateTryItOut` copies the
same files into `try-it-out/`). It still loads three things from external servers:

- Bulma 0.9.0 CSS from jsDelivr (`src/commonMain/resources/index.html`)
- Font Awesome 5.12 `all.js` from use.fontawesome.com (`src/commonMain/resources/index.html`)
- Google Fonts in `manual.html` (Asciidoctor's default stylesheet)

Without network access (training rooms, a local `try-it-out` copy opened via `file://`, a
homepage with a strict CSP) the control panel loses its styling and icons. Konva is already
bundled from npm; Bulma and Font Awesome should follow the same path so the site is
self-contained.

## What
Variant agreed with the builder ("variant A"):

- Add npm dependencies in `jsMain`: `bulma` pinned to 0.9.x (e.g. `0.9.4`) and Font Awesome 5.x
  (`@fortawesome/fontawesome-svg-core`, `@fortawesome/free-solid-svg-icons`,
  `@fortawesome/free-regular-svg-icons`, all 5.x).
- Enable CSS bundling in the Kotlin/JS `browser {}` block (`cssSupport { enabled.set(true) }`) and
  import `bulma/css/bulma.min.css` from Kotlin (`@JsModule` / `require`) so webpack inlines it into
  `GitWhiteboardApp.js`.
- Use `fontawesome-svg-core` with a library containing only the icons actually used
  (`library.add(...)` + `dom.watch()`), not `all.js`. `dom.watch()` must also cover icons inserted
  later from Kotlin (`RebasePlanDialog.kt` adds `fa-arrow-up` / `fa-arrow-down` at runtime).
  Icons in use at capture time (`fas` unless noted): level-down-alt, trash, undo, redo, tag,
  sync-alt, star, share, save, plus-circle, plus, list-ol, hourglass-end, gamepad,
  exclamation-triangle, eraser, compress-alt, code-branch, cloud-upload-alt, cloud-download-alt,
  clone, broom, band-aid, angle-double-down, chevron-right, chevron-left, arrow-up, arrow-down,
  and `far` hand-lizard. Re-grep `index.html` and `src/jsMain/kotlin` for `fa-` before finalizing
  the list.
- Remove the jsDelivr `<link>` and the use.fontawesome.com `<script>` from `index.html`.
- Set the Asciidoctor attribute `webfonts!` in `build.gradle.kts` so `manual.html` uses system
  fonts and loads nothing from Google.
- Update `kotlin-js-store/yarn.lock` via `sh gradlew kotlinUpgradeYarnLock`.
- Keep license notices: Bulma (MIT) and Font Awesome Free (icons CC BY 4.0, code MIT). The
  bundled sources keep their banner comments only if webpack's minifier preserves them; otherwise
  mention both in the About tab or README.
- Refresh `try-it-out/` via `sh gradlew updateTryItOut`.

Out of scope: Bulma 1.x (class/variable changes) and Font Awesome 6 (icon renames, e.g.
`fa-level-down-alt` -> `fa-turn-down`).

## Acceptance criteria
- [ ] `src/commonMain/resources/index.html` contains no `http(s)://` URLs in `<link>` or `<script>` tags.
- [ ] `build/site/manual.html` contains no reference to `fonts.googleapis.com`.
- [ ] `build/site` still consists of exactly `index.html`, `GitWhiteboardApp.js` and `manual.html`.
- [ ] Loading `build/site` over HTTP with DevTools cache disabled and the network set to Offline
      issues no request to any external host and logs no console errors.
- [ ] Opening `try-it-out/index.html` via `file://` with networking disabled shows the styled control
      panel and the initial canvas (`my-repo`, `m1`, `main`, `HEAD`).
- [ ] Every icon listed in "What" renders, including the rebase-plan up/down arrows that appear only
      after opening the rebase plan dialog. [human-eye]
- [x] The control panel looks the same as before the change (Bulma 0.9.0 -> 0.9.x). [human-eye] (confirmed by builder 2026-12-13)
- [ ] `sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all` succeeds and
      `kotlin-js-store/yarn.lock` is updated and committed.
- [ ] Bulma and Font Awesome license notices are present in the shipped site or README.

## Notes
- Captured after the static-deployment work on branch `feature/static-site-deploy` (Gradle tasks
  `assembleSite` / `updateTryItOut`, README "Deployment" section).
- Bundle-size impact: Bulma CSS adds ~200 KB unminified; the subset Font Awesome library adds only
  a few KB, whereas `all.js` would add >1 MB.
- `navigator.clipboard` ("Save as link") still needs HTTPS or localhost; unrelated to this task.

## Outcome
Bulma 0.9.4 CSS is inlined by webpack (`cssSupport`); Font Awesome 5 (svg-core 1.2.36, icon packs 5.15.4) is a subset library registered in `src/jsMain/kotlin/ui/Assets.kt`, called first in `startApp()`, with `dom.watch()` covering runtime icons. CDN link/script removed from `index.html`; manual built with `webfonts!`, and `assembleSite` filters the one commented-out Google Fonts `@import` line Asciidoctor still emits. License notices added to About tab and README. `yarn.lock` and `try-it-out/` refreshed.

Verified: index.html has no external link/script URLs; `build/site/manual.html` has no `googleapis`; site is exactly 3 files; headless Chrome loading `file://.../index.html` shows styled panel, canvas with my-repo/m1/main/HEAD, no console errors, and all 32 `<i>` icons replaced by `<svg>`. Full build and `allTests` pass.

Left for a human: side-by-side visual parity with Bulma 0.9.0, the rebase-plan dialog arrows (runtime-inserted icons, covered by `dom.watch()` but not exercised headlessly), and a true offline/DevTools check.

## Verifier note (iteration 1)

**REASONS:**
- Checks 1-5 pass (build green, build/site exact, no Google Fonts, no external link/script, yarn.lock updated, try-it-out refreshed, all 29 icons registered, headless file:// load clean, runtime-inserted arrows covered by dom.watch(), license notices present, [human-eye] items honestly pending).
- Check 6 (ADRs for decisions): the diff makes an architectural decision with real downstream consequences -- self-hosting all front-end assets with no CDN, using a hand-registered Font Awesome subset (`fontawesome-svg-core` + `library.add` + `dom.watch()` in `ui/Assets.kt`) instead of `all.js`, and pinning Bulma 0.9.x / FA 5 instead of Bulma 1.x / FA 6 -- but no ADR records it. Rejected options and rationale live only in the task file.
- Check 6c: the BC README now states a forward-looking rule ("New icons used in `index.html` or Kotlin must be added to the list in `ui/Assets.kt`") that nothing enforces, and the task file carries no "prose-only, unenforced" marker.

**SUGGESTED_FIX:** Write the next free ADR (scope: infrastructure) recording "self-contained static site: npm-bundled Bulma 0.9 + subset Font Awesome 5 SVG library, no CDN", naming the rejected options (CDN, FA `all.js`, FA6, Bulma 1.x), the reasons, and the consequence that every new icon must be registered in `ui/Assets.kt`. Link it from the task's `related_adrs` and the BC README. For the icon-registration rule, either add an enforcement check (e.g. a Gradle task or test comparing `fa-*` uses against `Assets.kt`) or add an explicit "prose-only, unenforced" marker to the task file's `## Notes`.

**ITERATION_HINT:** likely-fixable

## Outcome (iteration 2)
Wrote ADR-0013 (decision, rejected options, icon-registration consequence), linked it from the BC README and `related_adrs`. Enforced the icon rule with `src/jvmTest/kotlin/IconRegistrationTest.kt`, which scans `index.html` and `src/jsMain/kotlin` for `fa-*` classes and asserts each is registered in `ui/Assets.kt`.

## Verifier note (iteration 2)

**REASONS:**
- Checks 1-6b pass: full build with `--rerun-tasks` exits 0, `TEST-IconRegistrationTest.xml` reports 1 test / 0 failures, ADR-0013 well-formed and linked, scope clean, test reads the right files and does not pass vacuously (29 icons found, `fa-2x` excluded).
- Check 6c: `src/jvmTest/kotlin/IconRegistrationTest.kt:22` uses `camel(it) !in assets`, a plain substring search over the whole text of `Assets.kt`. Any icon whose camel-case name is a prefix of an already registered icon passes unregistered: `fa-code` (`faCodeBranch`), `fa-sync` (`faSyncAlt`), `fa-list` (`faListOl`), `fa-cloud` (`faCloudUploadAlt`), `fa-compress` (`faCompressAlt`), `fa-hourglass` (`faHourglassEnd`), `fa-exclamation` (`faExclamationTriangle`). Removing the `faPlus` registration would also still pass (`faPlusCircle`).
- Minor: the style prefix (`fas` vs `far`) is ignored; `far fa-star` would pass because solid `faStar` is registered.

**SUGGESTED_FIX:** Match whole identifiers, not substrings -- e.g. extract the set of registered `fa[A-Z]\w*` identifiers from `Assets.kt` (or use a word-boundary regex) and test set membership. Optionally also check that the `far`/`fas` prefix matches the icon pack it was registered from.

**ITERATION_HINT:** likely-fixable

## Outcome (iteration 3)
IconRegistrationTest now matches whole identifiers: registered `fa[A-Z]\w*` identifiers are extracted from `Assets.kt` (solid vs. regular by import pack) and each `fa-<name>` use must be a set member; the `fas`/`far` style prefix is checked against the matching pack. Pure helpers (`usesIn`, `registeredIn`, `unregisteredIcons`) are unit-tested for the `code`/`codeBranch` and `plus`/`plusCircle` prefix collisions, `far` vs solid-only, and modifiers (5 tests, 0 failures).
