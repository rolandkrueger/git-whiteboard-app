---
id: infrastructure-h8gtr
title: Make the static site fully offline-capable by bundling Bulma and Font Awesome via npm and dropping Google Fonts from the manual
status: doing
type: chore
context: infrastructure
created: 2026-12-13
completed:
depends_on: []
blocks: []
tags: [build, offline, cdn, bulma, fontawesome, static-hosting]
related_adrs: []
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
- [ ] The control panel looks the same as before the change (Bulma 0.9.0 -> 0.9.x). [human-eye]
- [ ] `sh gradlew jsBrowserProductionWebpack jvmJar asciidoctor --warning-mode all` succeeds and
      `kotlin-js-store/yarn.lock` is updated and committed.
- [ ] Bulma and Font Awesome license notices are present in the shipped site or README.

## Notes
- Captured after the static-deployment work on branch `feature/static-site-deploy` (Gradle tasks
  `assembleSite` / `updateTryItOut`, README "Deployment" section).
- Bundle-size impact: Bulma CSS adds ~200 KB unminified; the subset Font Awesome library adds only
  a few KB, whereas `all.js` would add >1 MB.
- `navigator.clipboard` ("Save as link") still needs HTTPS or localhost; unrelated to this task.
