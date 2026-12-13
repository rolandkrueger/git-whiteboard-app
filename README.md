# Git Whiteboard App

The Git Whiteboard App is a stateless (i.e. purely client-side) web application that allows you to quickly and easily create Git graphs in your browser for demonstration purposes. The application is designed to provide all the visual possibilities that are usually required on a whiteboard to draw Git graphs: Commit graphs, HEAD, branch and tag labels, simplified commit IDs, commits which are lost in the reflog, etc. The handling must be quick and easy, so that during a Git training course, for example, you can create a simple demo Git graph with a few mouse clicks to explain a specific Git concept. The Git Whiteboard App's goal is to eliminate the need to use a whiteboard or flipchart to draw Git Graphs during a training session or lecture.

This is the app in action. It shows a simple demo Git history which can be used to explain and demonstrate a number of Git features:

![ScreenShot of the app](docs/img/screenshot1.png)

With the current version (2.0), you can demonstrate the following Git features:

**Commits and history**

* add commits and amend the HEAD commit,
* cherry-pick and revert commits,
* check out individual commits, branches and tags, resulting in a detached HEAD where appropriate, and create commits on a detached HEAD,
* show commits which have been lost, show/hide them, and remove them with a garbage collection,
* show the HEAD reflog and recover lost commits from a reflog entry,
* reset branches (only the branch label is moved; soft, hard and mixed resets are not visualized separately).

**Branches, tags and merging**

* add and delete branches and tags; every branch has a short code that prefixes its commit ids (e.g. `m1`, `f2`),
* merge branches with and without fast-forward,
* rebase one branch onto another, including an interactive rebase of HEAD~n (pick, squash/fixup, drop, reorder),
* demonstrate merge and rebase conflicts: the operation pauses until you choose `Continue` or `Abort`.

**Remote repositories**

* work with up to three repositories on one shared canvas,
* clone a repository; the clone checks out the origin's default branch and gets `origin/<branch>` remote-tracking labels,
* push (fast-forward, or rejected with a message), fetch, pull and pull with rebase,
* set the default branch of a repository.

**Presenting and sharing**

* undo and redo every Git command (last 50 actions, `Ctrl+Z` / `Ctrl+Shift+Z`),
* tidy the layout of a repository into a clean, deterministic commit graph,
* switch to a high-contrast mode for washed-out projectors and colour-blind viewers,
* follow every action in a one-line-per-command log in the browser console,
* save the complete canvas as a link (`Save as link`) and restore it later by opening that link.

This project was initiated as part of the two We-Ship-It-Days at the [Mannheim offices of Trivadis Germany GmbH](https://www.oio.de/).

## Try it out

You can try out the app at [https://git-whiteboard.netlify.app/](https://git-whiteboard.netlify.app/). Alternatively, you can run the pre-built version of the Git Whiteboard App locally in directory `/try-it-out`. Just open the `index.html` file in your browser.

## How to build and run

To build the app, run the following command on the console:

```
sh gradlew run
```

Then visit `http://localhost:9090` in your browser. You need to have a JDK installed for this.

To build the standalone production version of the app, run

```
sh gradlew assembleSite
```

This writes the complete static site to `build/site` (`index.html`, `GitWhiteboardApp.js` and `manual.html`). It can be run by just loading `index.html` in a browser. To refresh the pre-built version in `/try-it-out` with the same files, run `sh gradlew updateTryItOut`.

## Third-party notices

The app bundles Bulma 0.9 (MIT License) and Font Awesome Free 5 (icons: CC BY 4.0, fonts: SIL OFL 1.1, code: MIT License) from npm, so the site works fully offline. Konva is bundled as well (MIT License).

## Deployment

The app needs no server, so the contents of `build/site` can be uploaded to any static web host. Serve it over HTTPS: the "Save as link" button copies the link to the clipboard, which browsers only allow in a secure context.

The live demo on Netlify is deployed manually with the Netlify CLI:

```
sh gradlew assembleSite
npx netlify-cli login                              # once; links the CLI to your Netlify account
npx netlify-cli link                               # once; select the existing site
npx netlify-cli deploy --dir=build/site            # draft deploy with a preview URL
npx netlify-cli deploy --dir=build/site --prod     # publish to production
```

## Motivation
One problem that arises with any Git training is that when explaining Git functionality, it is relatively cumbersome for the trainer to adequately illustrate the dynamics of a Git history as it evolves. To date, a trainer has only the following three tools to visually demonstrate the creation of a Git History. Each of these three has its own specific drawbacks:

* Creation of a Git Graph across multiple PowerPoint slides: only depict a simple and predefined scenario. Offers no possibility to vary or extend a scenario.

* Demonstrating the creation of a Git history on the command line with Git commands: this is cumbersome, because in order to achieve certain steps (e.g., create some sample commits), you must perform many manual steps that are irrelevant to the example (e.g., make local changes several times, invent a commit message, perform a commit).

* Drawing on the whiteboard or flipchart: In order to be able to display the dynamics of a Git history, you must constantly wipe away parts of the drawings on the whiteboard and redraw them, which is not possible on a flipchart. When you move the HEAD pointer and branch labels, you quickly reach the limits of what is possible. Some trainers help themselves with small pieces of paper on which the branch names are written, and adhesive tape. Furthermore, space is limited; especially flipcharts are unsuitable for Git history graphs.
  
The Git Whiteboard App is supposed to offer another flexible alternative. With this web application, it must be at least as easy to visualize a Git history as on a whiteboard. But in contrast to drawing on the whiteboard, dynamically changing the history should be much easier. For example, it should be possible to move a branch pointer anywhere in the Git graph, as with Git reset. Also, functions like Git rebase should be easier to display visually than on the whiteboard.

## User manual

You can find the user manual [here](src/docs/asciidoc/manual.adoc). You can open the manual directly from the application on the `About` tab.

## Implementation

The Git Whiteboard App is exclusively implemented with Kotlin/JS, i.e. the application is written with Kotlin and compiled into JavaScript code. The app is stateless. This means that no server is necessary to run the app. As described above, it suffices to load the `index.html` in a browser.

The following open-source projects were used to create the Git Whiteboard App:

* [Kotlin/JS](https://kotlinlang.org/docs/reference/js-overview.html)
* [Ktor for the local development mode](https://ktor.io/)
* [Konva.js canvas library](https://konvajs.org/)
* [The Bulma CSS framework](https://bulma.io/)
* [Font Awesome](https://fontawesome.com/)
* [Asciidoctor for the user manual](https://asciidoctor.org/)

## Agentic Development

From the point of the Konva.js migration onward, all further feature development and bug fixes are implemented using agentic coding. Development is driven by:

* **[Claude Code](https://claude.ai/code)** — Anthropic's AI coding agent (CLI and IDE extensions)
* **[agentheim plugin](https://github.com/heimeshoff/Agentheim)** — a domain-driven development plugin for Claude Code that provides a model/work/brainstorm skill set for managing the backlog and running parallel worker agents