import config.GitGraphConfiguration
import graph.AbstractBranch
import graph.BranchColors
import graph.ActionLog
import graph.CommitIdAllocator
import graph.GitGraph
import graph.PendingOperation
import history.UndoHistory
import graph.RemoteBranch
import konvajs.Layer
import konvajs.Line
import konvajs.LineConfig
import konvajs.Text
import konvajs.TextConfig
import konvajs.Stage
import konvajs.StageConfig
import components.jso
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.events.KeyboardEvent
import org.w3c.dom.events.Event
import org.w3c.dom.events.MouseEvent
import org.w3c.dom.events.WheelEvent
import scenario.MultiRepoSnapshot
import scenario.ScenarioSerializer
import scenario.compressToBase64Url
import scenario.decompressFromBase64Url
import ui.ConfirmationDialog
import ui.UiControl
import ui.UiControl.Companion.activateTab
import ui.UiControl.Companion.doWhenButtonClicked
import ui.UiControl.Companion.doWhenCheckboxClicked
import ui.UiControl.Companion.doWhenLinkClicked
import ui.UiControl.Companion.getSelectedOption
import ui.UiControl.Companion.getUserInput
import ui.UiControl.Companion.hideElements
import ui.UiControl.Companion.isCheckboxChecked
import ui.UiControl.Companion.setCheckbox
import ui.UiControl.Companion.showElements

/** Whole-canvas state for Undo/Redo (ADR 0010); the active repo is kept but does not count as a change. */
private class CanvasState(
    val snapshot: MultiRepoSnapshot,
    val repoIds: List<Int>,
    val pendings: List<PendingOperation?>,
    val cleared: List<Boolean>,
    val activeIndex: Int
) {
    fun sameCanvas(other: CanvasState): Boolean =
        snapshot == other.snapshot && repoIds == other.repoIds && pendings == other.pendings && cleared == other.cleared
}

/** [label] names the user action that leads away from [state] (Undo) or back to it (Redo). */
private class HistoryEntry(val state: CanvasState, val label: String)

private var canvasStyleSwitcher: ((components.CanvasStyle) -> Unit)? = null

/** Switches the canvas style and re-renders every repo (ADR 0012); the entry point for the high-contrast toggle. */
fun switchCanvasStyle(style: components.CanvasStyle) {
    applyPanelContrast(style == components.CanvasStyle.HighContrastStyle)
    canvasStyleSwitcher?.invoke(style)
}

/** The control panel follows the canvas style through one root class (ADR 0012 amendment); see index.html. */
private fun applyPanelContrast(on: Boolean) {
    document.body?.classList?.toggle("high-contrast", on)
}

fun startApp() {
    ui.installAssets()
    // Reference Konva Core so its side effects (Konva.DD) are bundled before any Stage exists
    check(konvajs.Konva.DD != null) { "Konva.DD missing" }
    document.getElementById("appVersion")?.textContent = "Version ${BuildInfo.VERSION}"
    // Restore the remembered canvas style before the first repo is drawn (view setting, ADR 0012)
    val highContrastRemembered = ui.ViewSettingStore.highContrast
    if (highContrastRemembered) components.CanvasStyle.switchTo(components.CanvasStyle.HighContrastStyle)
    applyPanelContrast(highContrastRemembered)
    (document.getElementById("highContrastCheckbox") as? org.w3c.dom.HTMLInputElement)?.checked = highContrastRemembered
    // Create a container div for Konva and append it to the root element
    val containerDiv = document.createElement("div")
    containerDiv.id = "konvaContainer"
    containerDiv.setAttribute("class", "fullscreenCanvas")
    document.getElementById("root")?.appendChild(containerDiv)

    val stage = Stage(
        jso<StageConfig> {
            container = "konvaContainer"
            width = window.innerWidth
            height = window.innerHeight
        }
    )

    // Browser zoom and window resize change the viewport; keep the canvas filling it (scale/position untouched)
    window.addEventListener("resize", {
        stage.width(window.innerWidth)
        stage.height(window.innerHeight)
        stage.batchDraw()
    })

    val repoSeparation = 800

    // Connector layer sits below all repo layers; its shapes never listen, so clicks and panning pass through.
    val connectorLayer = Layer()
    stage.add(connectorLayer.asDynamic())

    // Dynamic list of graphs — starts with one "my-repo" graph
    val graphs = mutableListOf<GitGraph>()
    // Single app-wide commit ID source shared by all repos (ADR 0004)
    val commitIdAllocator = CommitIdAllocator()

    var isDragging = false
    var lastPosX = 0.0
    var lastPosY = 0.0
    var dragStartX = 0.0
    var dragStartY = 0.0

    // Use native DOM events on the container for pan — Konva synthetic events are unreliable
    // when shapes with listening:true intercept the pointer, preventing bubbling to the stage.
    val container = stage.getContainer()

    container.addEventListener("mousedown", { evt ->
        val event = evt as MouseEvent
        isDragging = true
        lastPosX = event.clientX.toDouble()
        lastPosY = event.clientY.toDouble()
        dragStartX = event.clientX.toDouble()
        dragStartY = event.clientY.toDouble()
    })

    container.addEventListener("mousemove", { evt ->
        if (isDragging) {
            val event = evt as MouseEvent
            val dx = event.clientX.toDouble() - lastPosX
            val dy = event.clientY.toDouble() - lastPosY
            stage.x(stage.x().toDouble() + dx)
            stage.y(stage.y().toDouble() + dy)
            stage.batchDraw()
            lastPosX = event.clientX.toDouble()
            lastPosY = event.clientY.toDouble()
        }
    })

    // Clear drag state when pointer leaves the canvas — prevents sticky pan
    container.addEventListener("mouseleave", {
        isDragging = false
    })

    // Wheel zoom: Ctrl+scroll
    container.addEventListener("wheel", { evt ->
        val event = evt as WheelEvent
        if (event.ctrlKey) {
            event.preventDefault()
            val delta = event.deltaY
            var scaleX = stage.scaleX().toDouble()
            scaleX += if (delta > 0) -0.06 else 0.06
            if (scaleX > 3.0) scaleX = 3.0
            if (scaleX < 0.2) scaleX = 0.2

            val pointer = stage.getPointerPosition()
            if (pointer != null) {
                val mousePointTo = jso<konvajs.Vector2d> {
                    x = (pointer.x.toDouble() - stage.x().toDouble()) / stage.scaleX().toDouble()
                    y = (pointer.y.toDouble() - stage.y().toDouble()) / stage.scaleY().toDouble()
                }
                stage.scaleX(scaleX)
                stage.scaleY(scaleX)
                stage.x(pointer.x.toDouble() - mousePointTo.x.toDouble() * scaleX)
                stage.y(pointer.y.toDouble() - mousePointTo.y.toDouble() * scaleX)
            } else {
                stage.scaleX(scaleX)
                stage.scaleY(scaleX)
            }
            stage.batchDraw()
        }
    })

    // Update the active-repo indicator in the control panel header
    fun updateActiveRepoLabel(activeGraph: GitGraph) {
        document.getElementById("activeRepoLabel")?.textContent = "Active: ${activeGraph.repoName}"
        (document.getElementById("repoNameInput") as? HTMLInputElement)?.value = activeGraph.repoName
        document.getElementById("repoNameError")?.classList?.add("hidden")
    }

    // Update the "Add Repository" button disabled state based on graph count
    fun updateAddRepoButtonState() {
        val btn = document.getElementById("addRepoButton") as? HTMLButtonElement
        btn?.disabled = graphs.size >= 3
        val cloneBtn = document.getElementById("cloneRepoButton") as? HTMLButtonElement
        cloneBtn?.disabled = graphs.size >= 3
        cloneBtn?.title = if (graphs.size >= 3) "Maximum of 3 repositories reached" else "Clone the active repository"
        document.getElementById("cloneRepoHint")?.classList?.toggle("hidden", graphs.size < 3)
    }

    var nextRepoId = 1

    // Holds the currently active graph
    lateinit var activeGraph: GitGraph

    // ---- Undo / Redo (ADR 0010): one canvas-wide history of whole-canvas states ----
    val history = UndoHistory<HistoryEntry>()
    var trackingDepth = 0

    fun refreshUndoButtons() {
        (document.getElementById("undoButton") as? HTMLButtonElement)?.disabled = !history.canUndo
        (document.getElementById("redoButton") as? HTMLButtonElement)?.disabled = !history.canRedo
    }

    fun captureState(): CanvasState {
        val snapshot = MultiRepoSnapshot(
            version = 2,
            nextCommitId = commitIdAllocator.peekLast() + 1,
            repos = graphs.map { g ->
                g.getSnapshot().copy(remoteRepoIndex = g.remoteRepoId?.let { id -> graphs.indexOfFirst { it.repoId == id }.takeIf { it >= 0 } })
            }
        )
        return CanvasState(snapshot, graphs.map { it.repoId }, graphs.map { it.pending }, graphs.map { it.wasCleared },
            graphs.indexOf(activeGraph).coerceAtLeast(0))
    }

    // Runs a user action and records an undo entry only if the canvas state actually changed (the outermost call wins).
    fun <T> tracked(label: String, action: () -> T): T {
        if (trackingDepth > 0) return action()
        trackingDepth++
        val before = captureState()
        try {
            return action()
        } finally {
            trackingDepth--
            if (!before.sameCanvas(captureState())) {
                history.push(HistoryEntry(before, label))
                refreshUndoButtons()
            }
        }
    }
    GitGraph.undoableAction = { label, action -> tracked(label, action) }

    // A repo waiting on a conflict refuses every other graph operation (ADR 0006).
    fun refuseWhilePending(g: GitGraph, command: String): Boolean {
        if (g.pending == null) return false
        ConfirmationDialog.showMessageDialog("Conflict pending", graph.RemoteOps.RESOLVE_FIRST)
        ActionLog.refused(g.repoName, command, graph.RemoteOps.RESOLVE_FIRST)
        return true
    }
    BranchColors.usedColorsProvider = { graphs.flatMap { it.branchColors() }.toSet() }
    GitGraph.onCheckoutRefused = { ConfirmationDialog.showMessageDialog("Cannot check out", it) }
    GitGraph.onPendingRefused = { ConfirmationDialog.showMessageDialog("Conflict pending", graph.RemoteOps.RESOLVE_FIRST) }
    fun doWhenGuardedButtonClicked(buttonId: String, command: String, undoable: Boolean = true, handler: () -> Unit) {
        doWhenButtonClicked(buttonId) {
            if (!refuseWhilePending(activeGraph, command)) {
                if (undoable) tracked(command, handler) else handler()
            }
        }
    }
    // Forward reference: resolveRegionOverlaps is defined after refreshRemoteLinks, which schedules it.
    var resolveRegionOverlapsRef: () -> Unit = {}
    var layoutResolutionPending = false

    // Create a new GitGraph with its own Layer at the given xOffset and add it to the stage/list
    fun createGraph(repoName: String, xOffset: Int, yOffset: Int = 0): GitGraph {
        val layer = Layer()
        stage.add(layer.asDynamic())
        val config = GitGraphConfiguration(xOffset = xOffset, yOffset = yOffset)
        return GitGraph(layer, commitIdAllocator, repoName = repoName, config = config).also { it.repoId = nextRepoId++ }
    }

    // Applies the remote cues (region styling, header badges, origin lines) from the remoteRepoId links.
    fun refreshRemoteLinks() {
        connectorLayer.destroyChildren()
        for (g in graphs) {
            g.onRegionBoundsChanged = {
                refreshRemoteLinks()
                // The callback fires mid-operation; rebuild graphs only after the operation has finished.
                if (!layoutResolutionPending) {
                    layoutResolutionPending = true
                    window.setTimeout({
                        layoutResolutionPending = false
                        resolveRegionOverlapsRef()
                    }, 0)
                }
            }
            val origin = g.remoteRepoId?.let { rid -> graphs.find { it.repoId == rid } }
            g.setRemoteLinks(graphs.any { it.remoteRepoId == g.repoId }, origin?.repoName)
            if (origin == null) continue
            val (ol, ot, ow, oh) = origin.regionBounds
            val (cl, ct, cw, ch) = g.regionBounds
            val pts: Array<Number> = if (ct >= ot + oh) {
                arrayOf(ol + ow / 2, ot + oh, cl + cw / 2, ct)
            } else if (cl >= ol + ow) {
                arrayOf(ol + ow, ot + oh / 2, cl, ct + ch / 2)
            } else if (cl + cw <= ol) {
                arrayOf(ol, ot + oh / 2, cl + cw, ct + ch / 2)
            } else {
                arrayOf(ol + ow / 2, ot, cl + cw / 2, ct + ch)
            }
            connectorLayer.add(Line(jso<LineConfig> {
                points = pts
                stroke = components.CanvasStyle.active.originColor
                strokeWidth = components.CanvasStyle.active.originLineWidth
                listening = false
            }).asDynamic())
            connectorLayer.add(Text(jso<TextConfig> {
                x = (pts[0].toInt() + pts[2].toInt()) / 2 + 10
                y = (pts[1].toInt() + pts[3].toInt()) / 2 - 38
                text = "origin"
                fontSize = components.CanvasStyle.active.originLabelFontSize
                fontStyle = "bold"
                fontFamily = "Courier New"
                fill = components.CanvasStyle.active.originColor
                listening = false
            }).asDynamic())
        }
        connectorLayer.batchDraw()
    }

    // Rebuilds a graph at new offsets (snapshot + restore into a fresh layer); keeps identity, links and view state.
    fun rebuildGraph(old: GitGraph, xOffset: Int, yOffset: Int, canonical: Boolean = false): GitGraph {
        val index = graphs.indexOf(old)
        val moved = createGraph(old.repoName, xOffset, yOffset)
        val snapshot = old.getSnapshot().copy(xOffset = xOffset, yOffset = yOffset)
        moved.restoreFromSnapshot(if (canonical) graph.CanonicalLayout.apply(snapshot) else snapshot)
        moved.repoId = old.repoId
        moved.remoteRepoId = old.remoteRepoId
        moved.wasCleared = old.wasCleared
        moved.showLostCommits(old.lostCommitsShown)
        // The snapshot does not carry a pending conflict; a growth re-layout must not drop it.
        old.pending?.let { moved.restorePending(it) }
        val wasActive = activeGraph === old
        old.destroy()
        graphs[index] = moved
        if (wasActive) {
            activeGraph = moved
            moved.isActive = true
        }
        return moved
    }

    // Pushes regions apart (ADR 0001): of a colliding pair only the lower / right region moves, down or right.
    fun resolveRegionOverlaps() {
        val vGap = GitGraphConfiguration.cloneVerticalGap
        val hGap = GitGraphConfiguration.regionHorizontalClearance
        // Mutable rects [left, top, right, bottom] per graph, plus accumulated shifts [dx, dy].
        val rects = graphs.map { g -> g.regionBounds.let { (l, t, w, h) -> intArrayOf(l, t, l + w, t + h) } }
        val shifts = graphs.map { intArrayOf(0, 0) }
        var changed = true
        var guard = 0
        while (changed && guard++ < 20) {
            changed = false
            for (i in graphs.indices) for (j in graphs.indices) {
                if (i == j) continue
                val a = rects[i]
                val b = rects[j]
                val bLower = b[3] > a[3] || (b[3] == a[3] && b[0] > a[0])
                if (!bLower) continue
                val horizontalOverlap = a[0] - hGap < b[2] && b[0] < a[2] + hGap
                if (!horizontalOverlap) continue
                if (b[3] > a[3]) {
                    val dy = a[3] + vGap - b[1]
                    if (dy > 0) {
                        b[1] += dy; b[3] += dy; shifts[j][1] += dy; changed = true
                    }
                } else if (b[1] < a[3] && a[1] < b[3]) {
                    val dx = a[2] + hGap - b[0]
                    if (dx > 0) {
                        b[0] += dx; b[2] += dx; shifts[j][0] += dx; changed = true
                    }
                }
            }
        }
        var anyMoved = false
        for (i in graphs.indices.toList()) {
            val (dx, dy) = shifts[i].let { it[0] to it[1] }
            if (dx == 0 && dy == 0) continue
            val g = graphs[i]
            rebuildGraph(g, g.xOffset + dx, g.yOffset + dy)
            anyMoved = true
        }
        if (anyMoved) refreshRemoteLinks()
    }

    resolveRegionOverlapsRef = { resolveRegionOverlaps() }

    // Canonical re-layout (ADR 0009): silent rebuild with recomputed positions, then the growth re-layout.
    fun canonicalRelayout(g: GitGraph) {
        if (g.pending != null) return
        rebuildGraph(g, g.xOffset, g.yOffset, canonical = true)
        refreshRemoteLinks()
        resolveRegionOverlaps()
    }

    // Commit-id set of a repo: the only thing that triggers a canonical re-layout after a remote operation.
    fun commitIds(g: GitGraph): Set<String> = g.getSnapshot().commits.map { it.id }.toSet()

    // Runs a remote operation and re-lays out only the repo that receives commits (ADR 0009 Decision 4:
    // the remote after push, the local repo after fetch/pull), and only if its commit set changed.
    fun <T> withRelayout(target: GitGraph?, op: () -> T): T {
        val targetId = target?.repoId
        val before = target?.let { commitIds(it) }
        val result = op()
        val g = targetId?.let { id -> graphs.find { it.repoId == id } }
        if (g != null && before != commitIds(g)) canonicalRelayout(g)
        return result
    }

    // ---- "Add Repository" dialog logic ----
    fun showAddRepoDialog(onNewGraph: (GitGraph) -> Unit) {
        val dialog = document.getElementById("addRepoDialog") ?: return
        val nameInput = document.getElementById("addRepoNameInput") as? HTMLInputElement ?: return
        val confirmBtn = document.getElementById("addRepoConfirmButton") as? HTMLButtonElement ?: return
        val errorLabel = document.getElementById("addRepoNameError") ?: return

        nameInput.value = ""
        confirmBtn.disabled = true
        errorLabel.textContent = ""
        errorLabel.classList.add("hidden")

        dialog.classList.add("is-active")
        nameInput.focus()

        fun validateName(): Boolean {
            val name = nameInput.value.trim()
            return when {
                name.isEmpty() -> false
                graphs.any { it.repoName == name } -> false
                else -> true
            }
        }

        fun showError(msg: String) {
            errorLabel.textContent = msg
            errorLabel.classList.remove("hidden")
        }

        fun hideError() {
            errorLabel.textContent = ""
            errorLabel.classList.add("hidden")
        }

        nameInput.oninput = { _: Event ->
            val name = nameInput.value.trim()
            when {
                name.isEmpty() -> {
                    hideError()
                    confirmBtn.disabled = true
                }
                graphs.any { it.repoName == name } -> {
                    showError("A repository named '$name' already exists.")
                    confirmBtn.disabled = true
                }
                else -> {
                    hideError()
                    confirmBtn.disabled = false
                }
            }
        }

        fun closeDialog() {
            dialog.classList.remove("is-active")
            nameInput.oninput = null
        }

        val cancelBtn = document.getElementById("addRepoCancelButton") as? HTMLButtonElement
        cancelBtn?.onclick = { closeDialog() }

        confirmBtn.onclick = {
            if (validateName()) {
                val name = nameInput.value.trim()
                tracked("add repo") {
                    val xOffset = graphs.last().xOffset + repoSeparation
                    val newGraph = createGraph(name, xOffset)
                    newGraph.initGraph()
                    graphs.add(newGraph)
                    ActionLog.ok(name, "add repo", "created with ${newGraph.logState().headCommit} on main")
                    updateAddRepoButtonState()
                    onNewGraph(newGraph)
                }
                closeDialog()
            }
        }
    }

    // Refresh the Remote tab from the active repo; textContent is only touched when the text changes.
    fun updateRemoteTab(g: GitGraph) {
        fun setText(id: String, text: String) {
            val el = document.getElementById(id) ?: return
            if (el.textContent != text) el.textContent = text
        }
        val remote = g.remoteRepoId?.let { rid -> graphs.find { it.repoId == rid } }
        val status = g.upstreamStatus()
        setText("remoteStatus", when {
            remote == null -> "no remote"
            !graph.RemoteOps.isAvailable(remote) -> "origin: ${remote.repoName} (not available)"
            else -> "origin: ${remote.repoName}"
        })
        setText("upstreamStatus", when {
            status.detached -> "detached HEAD - no upstream"
            status.upstream != null -> "${status.branchName} -> ${status.upstream}"
            else -> "no upstream"
        })
        (document.getElementById("pushButton") as? org.w3c.dom.HTMLButtonElement)?.let {
            val canPush = remote != null && !status.detached && status.branchName != null
            if (it.disabled == canPush) it.disabled = !canPush
            (document.getElementById("pushModeSelect") as? org.w3c.dom.HTMLSelectElement)?.let { sel ->
                if (sel.disabled == canPush) sel.disabled = !canPush
            }
        }
        (document.getElementById("fetchButton") as? org.w3c.dom.HTMLButtonElement)?.let {
            val canFetch = remote != null
            if (it.disabled == canFetch) it.disabled = !canFetch
        }
        (document.getElementById("pullButton") as? org.w3c.dom.HTMLButtonElement)?.let {
            val canPull = remote != null && !status.detached && status.branchName != null && status.upstream != null
            if (it.disabled == canPull) it.disabled = !canPull
            (document.getElementById("pullRebaseCheckbox") as? org.w3c.dom.HTMLInputElement)?.let { cb ->
                if (cb.disabled == canPull) cb.disabled = !canPull
            }
        }
        setText("aheadBehindStatus", if (status.upstream != null) "ahead ${status.ahead}, behind ${status.behind}" else "-")
    }

    // ---- Startup: restore from URL fragment if present, otherwise init blank graph ----

    // Always create the initial "my-repo" graph synchronously so activeGraph is defined.
    // This graph is either initialized normally or replaced by the hash-restore callback.
    val initialLayer = Layer()
    stage.add(initialLayer.asDynamic())
    val initialGraph = GitGraph(initialLayer, commitIdAllocator, repoName = "my-repo",
        config = GitGraphConfiguration(xOffset = 0, yOffset = 0))
    activeGraph = initialGraph

    // Graph changes come from many places (buttons, canvas double-click, restore); a cheap poll keeps the tab current.
    // Continue/Abort are shown only while the active repo has a pending conflict.
    fun updatePendingControls(g: GitGraph) {
        val pending = g.pending
        document.getElementById("pendingControls")?.classList?.toggle("hidden", pending == null)
        val msg = document.getElementById("pendingMessage")
        val text = pending?.message ?: ""
        if (msg != null && msg.textContent != text) msg.textContent = text
    }

    // Reflog tab: the list is rebuilt only when the active repo or its reflog changed; click selects, hover previews.
    var reflogShownGraph: GitGraph? = null
    var reflogShown: List<reflog.ReflogEntry>? = null
    var reflogSelected: Int? = null
    fun renderReflog(force: Boolean = false) {
        val list = document.getElementById("reflogList") ?: return
        val g = activeGraph
        val entries = g.getReflog()
        if (!force && g === reflogShownGraph && entries == reflogShown) return
        if (g !== reflogShownGraph || entries != reflogShown) {
            reflogSelected = null
            graphs.forEach { it.highlightCommit(null) }
        }
        reflogShownGraph = g
        reflogShown = entries
        list.textContent = ""
        entries.forEachIndexed { index, entry ->
            val row = document.createElement("div")
            row.classList.add("reflogEntry")
            if (index == reflogSelected) row.classList.add("is-selected")
            row.textContent = reflog.Reflog.line(index, entry)
            row.addEventListener("mouseenter", { g.highlightCommit(entry.commitId) })
            row.addEventListener("mouseleave", { g.highlightCommit(reflogSelected?.let { entries.getOrNull(it)?.commitId }) })
            row.addEventListener("click", {
                reflogSelected = if (reflogSelected == index) null else index
                for (i in 0 until list.children.length) list.children.item(i)?.classList?.toggle("is-selected", i == reflogSelected)
                g.highlightCommit(reflogSelected?.let { entries.getOrNull(it)?.commitId })
            })
            list.appendChild(row)
        }
    }

    // Recovery actions on the selected reflog entry; commands are spelled with HEAD@{n} (ADR 0011).
    fun withSelectedReflogEntry(command: String, action: (Int) -> Unit) {
        val index = reflogSelected
        if (index == null || reflogShownGraph !== activeGraph || !activeGraph.reflogEntryExists(index)) {
            val reason = "select a reflog entry first"
            ActionLog.refused(activeGraph.repoName, command, reason)
            ConfirmationDialog.showMessageDialog("No reflog entry selected", "Select an entry in the reflog list first.")
        } else action(index)
    }

    doWhenGuardedButtonClicked("reflogBranchButton", "git branch") {
        withSelectedReflogEntry("git branch") { index ->
            val branchName = graph.normalizeRefNameInput(getUserInput("reflogBranchInput"))
            val shortCode = getUserInput("reflogBranchShortCodeInput").lowercase()
            val command = "git branch $branchName ${reflog.Reflog.label(index)}"
            val nameProblem = activeGraph.branchNameProblem(branchName)
            val problem = nameProblem ?: if (shortCode.isNotEmpty()) activeGraph.shortCodeProblem(shortCode) else null
            if (problem != null) {
                ActionLog.refused(activeGraph.repoName, command, problem)
                val title = if (nameProblem != null) "Branch name '$branchName' is invalid" else "Short code '$shortCode' is invalid"
                ConfirmationDialog.showMessageDialog(title, problem)
            } else {
                ActionLog.record(activeGraph, command) { activeGraph.createBranchAtReflogEntry(index, branchName, shortCode) }
                updateBranchSelects(activeGraph.getBranches(), activeGraph.getRemoteBranches(), activeGraph.defaultBranch)
            }
        }
    }

    doWhenGuardedButtonClicked("reflogCheckoutButton", "git checkout") {
        withSelectedReflogEntry("git checkout") { index ->
            val command = "git checkout ${reflog.Reflog.label(index)}"
            val before = activeGraph.logState()
            val refusal = activeGraph.checkoutReflogEntry(index, isCheckboxChecked("showLostCommitsCheckbox"))
            if (refusal != null) ActionLog.refused(activeGraph.repoName, command, refusal)
            else ActionLog.ok(activeGraph.repoName, command, ActionLog.diff(before, activeGraph.logState()).ifEmpty { "no change" })
            updateBranchSelects(activeGraph.getBranches(), activeGraph.getRemoteBranches(), activeGraph.defaultBranch)
        }
    }

    doWhenGuardedButtonClicked("reflogResetButton", "git reset --hard") {
        withSelectedReflogEntry("git reset --hard") { index ->
            ActionLog.record(activeGraph, "git reset --hard ${reflog.Reflog.label(index)}") { activeGraph.resetToReflogEntry(index) }
        }
    }

    window.setInterval({ updateRemoteTab(activeGraph); updatePendingControls(activeGraph); renderReflog() }, 300)

    fun showRemoteResult(result: graph.RemoteOps.Result) {
        val msg = document.getElementById("remoteMessage")
        if (msg != null) {
            msg.textContent = result.message
            msg.classList.remove("is-danger", "is-success", "is-info")
            msg.classList.add(when (result.kind) {
                graph.RemoteOps.Kind.ERROR -> "is-danger"
                graph.RemoteOps.Kind.SUCCESS -> "is-success"
                graph.RemoteOps.Kind.INFO -> "is-info"
            })
            if (result.kind == graph.RemoteOps.Kind.ERROR) msg.classList.add("has-text-weight-bold")
            else msg.classList.remove("has-text-weight-bold")
        }
        updateRemoteTab(activeGraph)
        updatePendingControls(activeGraph)
        updateBranchSelects(activeGraph.getBranches(), activeGraph.getRemoteBranches(), activeGraph.defaultBranch)
    }

    // Single synchronous "restore whole canvas" used by Undo/Redo and the share-URL restore (ADR 0010):
    // destroys every current repo layer, rebuilds all repos from the state and re-activates the stored one.
    fun restoreCanvas(state: CanvasState, exactIds: Boolean) {
        val lostShown = graphs.associate { it.repoId to it.lostCommitsShown }
        graphs.toList().forEach { it.destroy() }
        graphs.clear()
        if (exactIds) commitIdAllocator.reset(state.snapshot.nextCommitId) else commitIdAllocator.seed(state.snapshot.nextCommitId)
        for ((index, repoSnapshot) in state.snapshot.repos.withIndex()) {
            val g = createGraph(repoSnapshot.repoName, repoSnapshot.xOffset, repoSnapshot.yOffset)
            g.repoId = state.repoIds[index]
            g.restoreFromSnapshot(repoSnapshot)
            g.wasCleared = state.cleared[index]
            g.showLostCommits(lostShown[g.repoId] ?: isCheckboxChecked("showLostCommitsCheckbox"))
            graphs.add(g)
        }
        for ((index, repoSnapshot) in state.snapshot.repos.withIndex()) {
            graphs[index].remoteRepoId = repoSnapshot.remoteRepoIndex?.let { graphs.getOrNull(it)?.repoId }
            state.pendings[index]?.let { graphs[index].restorePending(it) }
        }
        nextRepoId = maxOf(nextRepoId, (graphs.maxOfOrNull { it.repoId } ?: 0) + 1)
        activeGraph = graphs[state.activeIndex.coerceIn(0, graphs.size - 1)]
        activeGraph.isActive = true
        updateActiveRepoLabel(activeGraph)
        updateBranchSelects(activeGraph.getBranches(), activeGraph.getRemoteBranches(), activeGraph.defaultBranch)
        updateTagSelects(activeGraph.getTags())
        updateAddRepoButtonState()
        refreshRemoteLinks()
        updateRemoteTab(activeGraph)
        updatePendingControls(activeGraph)
    }

    // Canvas style is a view setting (ADR 0012): switch it, then rebuild all repos from the current state.
    // Not tracked: no undo entry, nothing is serialized.
    // The reflog selection is view state too: it survives the rebuild and its ring is redrawn in the new style.
    fun applyCanvasStyle(style: components.CanvasStyle) {
        val selectedId = reflogSelected?.let { reflogShown?.getOrNull(it)?.commitId }
        components.CanvasStyle.switchTo(style)
        restoreCanvas(captureState(), exactIds = true)
        reflogShownGraph = activeGraph
        renderReflog(force = true)
        if (reflogSelected != null) activeGraph.highlightCommit(selectedId)
    }
    canvasStyleSwitcher = ::applyCanvasStyle

    // Undo/Redo swap the whole canvas with the stored state; the current state moves to the opposite stack.
    fun stepHistory(undo: Boolean) {
        if (trackingDepth > 0) return
        val top = (if (undo) history.peekUndo() else history.peekRedo()) ?: return
        val current = HistoryEntry(captureState(), top.label)
        val target = (if (undo) history.undo(current) else history.redo(current)) ?: return
        restoreCanvas(target.state, exactIds = true)
        refreshUndoButtons()
        ActionLog.ok(null, if (undo) "undo" else "redo", top.label)
    }

    doWhenButtonClicked("undoButton") { stepHistory(undo = true) }
    doWhenButtonClicked("redoButton") { stepHistory(undo = false) }

    // Ctrl/Cmd+Z undo, Ctrl/Cmd+Shift+Z or Ctrl+Y redo; left alone while typing or while a dialog is open.
    document.addEventListener("keydown", { evt ->
        val event = evt as KeyboardEvent
        if (!(event.ctrlKey || event.metaKey) || event.altKey) return@addEventListener
        val tag = document.activeElement?.tagName?.uppercase()
        if (tag == "INPUT" || tag == "TEXTAREA" || tag == "SELECT") return@addEventListener
        if (document.querySelector(".modal.is-active") != null) return@addEventListener
        val key = event.key.lowercase()
        val undo = key == "z" && !event.shiftKey
        val redo = (key == "z" && event.shiftKey) || (key == "y" && event.ctrlKey && !event.shiftKey)
        if (undo || redo) {
            event.preventDefault()
            stepHistory(undo)
        }
    })

    document.getElementById("pushButton")?.addEventListener("click", {
        val remote = activeGraph.remoteRepoId?.let { rid -> graphs.find { it.repoId == rid } }
        val mode = when ((document.getElementById("pushModeSelect") as? org.w3c.dom.HTMLSelectElement)?.value) {
            "force" -> graph.RemoteOps.PushMode.FORCE
            "lease" -> graph.RemoteOps.PushMode.FORCE_WITH_LEASE
            else -> graph.RemoteOps.PushMode.NORMAL
        }
        showRemoteResult(tracked("git push") { withRelayout(remote) { graph.RemoteOps.push(activeGraph, remote, mode) } })
    })

    document.getElementById("fetchButton")?.addEventListener("click", {
        val remote = activeGraph.remoteRepoId?.let { rid -> graphs.find { it.repoId == rid } }
        showRemoteResult(tracked("git fetch") { withRelayout(activeGraph) { graph.RemoteOps.fetch(activeGraph, remote) } })
    })

    document.getElementById("pullButton")?.addEventListener("click", {
        val remote = activeGraph.remoteRepoId?.let { rid -> graphs.find { it.repoId == rid } }
        val rebase = (document.getElementById("pullRebaseCheckbox") as? org.w3c.dom.HTMLInputElement)?.checked == true
        showRemoteResult(tracked(if (rebase) "git pull --rebase" else "git pull") { withRelayout(activeGraph) { graph.RemoteOps.pull(activeGraph, remote, rebase) } })
    })

    // Populate graphs with default state (called when no URL state is present, or as fallback)
    fun setupDefaultGraph() {
        // graphs may already contain stale entries from a failed restore; clear them
        graphs.clear()
        initialGraph.initGraph()
        graphs.add(initialGraph)
        activeGraph = initialGraph
        initialGraph.isActive = true
        updateActiveRepoLabel(activeGraph)
        updateBranchSelects(activeGraph.getBranches(), activeGraph.getRemoteBranches(), activeGraph.defaultBranch)
        updateTagSelects(activeGraph.getTags())
        updateAddRepoButtonState()
        refreshUndoButtons()
    }

    // Restores graphs from an encoded URL fragment; falls back to default on error
    fun restoreFromHash(encoded: String) {
        val promise = decompressFromBase64Url(encoded)
        promise.then({ json: String ->
            val snapshot: MultiRepoSnapshot? = ScenarioSerializer.decode(json)
            if (snapshot == null || snapshot.version > 2 || snapshot.repos.isEmpty()) {
                console.warn("URL state could not be decoded; falling back to blank canvas.")
                setupDefaultGraph()
                return@then
            }
            // Restore however many repos are in the snapshot (1, 2, or 3); the placeholder initial graph is dropped.
            // The share link seeds the commit ID allocator ("at least"); history starts empty (ADR 0010).
            initialGraph.destroy()
            restoreCanvas(
                CanvasState(snapshot, snapshot.repos.indices.toList(), snapshot.repos.map { null }, snapshot.repos.map { false }, 0),
                exactIds = false
            )
            history.clear()
            refreshUndoButtons()
            resolveRegionOverlaps()
            ActionLog.ok(null, "restore from share URL", "${graphs.size} repo${if (graphs.size == 1) "" else "s"}")
        }, { _: dynamic ->
            console.warn("URL state decompression failed; falling back to blank canvas.")
            setupDefaultGraph()
        })
    }

    val hash = window.location.hash
    val statePrefix = "#state="
    if (hash.startsWith(statePrefix)) {
        val encoded = hash.removePrefix(statePrefix)
        if (encoded.isNotEmpty()) {
            restoreFromHash(encoded)
        } else {
            setupDefaultGraph()
        }
    } else {
        setupDefaultGraph()
    }

    // Use native mouseup on window so release outside canvas still clears isDragging
    window.addEventListener("mouseup", { evt ->
        val wasDragging = isDragging
        isDragging = false

        if (!wasDragging) return@addEventListener

        // Distinguish a click from a drag: only handle repo selection if the mouse barely moved
        val event = evt as MouseEvent
        val dx = event.clientX.toDouble() - dragStartX
        val dy = event.clientY.toDouble() - dragStartY
        val movedDistance = dx * dx + dy * dy
        if (movedDistance < 25) { // less than ~5px movement = click, not drag
            // Compute canvas-relative position from native event, then apply stage transform
            val rect = container.getBoundingClientRect()
            val canvasX = event.clientX.toDouble() - rect.left
            val canvasY = event.clientY.toDouble() - rect.top
            val px = (canvasX - stage.x().toDouble()) / stage.scaleX().toDouble()
            val py = (canvasY - stage.y().toDouble()) / stage.scaleY().toDouble()
            val clickedGraph = graphs.firstOrNull { it.containsPoint(px, py) }
            if (clickedGraph != null && clickedGraph != activeGraph) {
                activeGraph.isActive = false
                activeGraph = clickedGraph
                activeGraph.isActive = true
                updateActiveRepoLabel(activeGraph)
                updateBranchSelects(activeGraph.getBranches(), activeGraph.getRemoteBranches(), activeGraph.defaultBranch)
                updateTagSelects(activeGraph.getTags())
            }
        }
    })

    // ---- Save as link button: encode current canvas state to URL fragment and clipboard ----
    doWhenButtonClicked("saveAsLinkButton") {
        if (graphs.any { it.pending != null }) {
            ConfirmationDialog.showMessageDialog("Conflict pending", graph.RemoteOps.RESOLVE_FIRST)
            return@doWhenButtonClicked
        }
        val snapshot = MultiRepoSnapshot(
            version = 2,
            nextCommitId = commitIdAllocator.peekLast() + 1,
            repos = graphs.map { g ->
                g.getSnapshot().copy(remoteRepoIndex = g.remoteRepoId?.let { id -> graphs.indexOfFirst { it.repoId == id }.takeIf { it >= 0 } })
            }
        )
        val json = ScenarioSerializer.encode(snapshot)
        val compressPromise = compressToBase64Url(json)
        compressPromise.then({ encoded: String ->
            window.location.hash = "state=$encoded"
            val fullUrl = window.location.href
            // navigator.clipboard only exists in secure contexts (HTTPS, localhost), not on file:// or plain HTTP.
            val clipboard: dynamic = window.navigator.asDynamic().clipboard
            if (clipboard == null || clipboard == undefined) {
                console.warn("Clipboard API not available (insecure context); link left in the address bar.")
                ConfirmationDialog.showMessageDialog(
                    "Link created",
                    "The link is now in the browser's address bar. Copy it from there - " +
                        "automatic copying to the clipboard needs HTTPS or localhost."
                )
                return@then
            }
            clipboard.writeText(fullUrl).then({ _: dynamic ->
                console.log("Link copied to clipboard.")
            }, { err: dynamic ->
                console.warn("Could not copy to clipboard: $err")
            })
        }, { err: dynamic ->
            console.warn("Save as link: compression failed: $err")
        })
    }

    doWhenButtonClicked("addRepoButton") {
        showAddRepoDialog { newGraph ->
            activeGraph.isActive = false
            activeGraph = newGraph
            activeGraph.isActive = true
            updateActiveRepoLabel(activeGraph)
            updateBranchSelects(activeGraph.getBranches(), activeGraph.getRemoteBranches(), activeGraph.defaultBranch)
            updateTagSelects(activeGraph.getTags())
        }
    }

    doWhenGuardedButtonClicked("cloneRepoButton", "git clone") {
        if (graphs.size >= 3) return@doWhenGuardedButtonClicked
        val source = activeGraph
        var cloneName = "${source.repoName}-clone"
        var suffix = 2
        while (graphs.any { it.repoName == cloneName }) {
            cloneName = "${source.repoName}-clone-$suffix"
            suffix++
        }
        // Clones go below their origin (a clone's region starts as tall as the origin's current one);  a second clone of the same origin forms a triangle with the first.
        val cloneYOffset = source.yOffset + source.currentRegionHeight + GitGraphConfiguration.cloneVerticalGap
        val siblings = graphs.filter { it.remoteRepoId == source.repoId }
        val cloneXOffset = if (siblings.isEmpty()) source.xOffset else source.xOffset + repoSeparation / 2
        siblings.firstOrNull()?.let { first ->
            rebuildGraph(first, source.xOffset - repoSeparation / 2, cloneYOffset)
        }
        val clone = createGraph(cloneName, cloneXOffset, cloneYOffset)
        clone.restoreFromSnapshot(graph.CanonicalLayout.apply(source.buildCloneSnapshot(cloneName, cloneXOffset).copy(yOffset = cloneYOffset)))
        clone.remoteRepoId = source.repoId
        graphs.add(clone)
        ActionLog.ok(cloneName, "git clone ${source.repoName}", "origin -> ${source.repoName}; on ${clone.logState().headBranch ?: "detached HEAD"} at ${clone.logState().headCommit}")
        updateAddRepoButtonState()
        refreshRemoteLinks()
        activeGraph.isActive = false
        activeGraph = clone
        activeGraph.isActive = true
        updateActiveRepoLabel(activeGraph)
        updateBranchSelects(activeGraph.getBranches(), activeGraph.getRemoteBranches(), activeGraph.defaultBranch)
        updateTagSelects(activeGraph.getTags())
    }

    doWhenButtonClicked("renameRepoButton") {
        val input = document.getElementById("repoNameInput") as? HTMLInputElement ?: return@doWhenButtonClicked
        val errorLabel = document.getElementById("repoNameError") ?: return@doWhenButtonClicked
        val name = input.value.trim()
        when {
            name.isEmpty() -> {
                errorLabel.textContent = "Repository name must not be empty."
                errorLabel.classList.remove("hidden")
            }
            graphs.any { it != activeGraph && it.repoName == name } -> {
                errorLabel.textContent = "A repository named '$name' already exists."
                errorLabel.classList.remove("hidden")
            }
            else -> {
                tracked("rename repo") {
                    val oldName = activeGraph.repoName
                    activeGraph.renameRepository(name)
                    if (oldName != name) ActionLog.ok(oldName, "rename repo", name)
                    refreshRemoteLinks()
                    updateActiveRepoLabel(activeGraph)
                }
            }
        }
    }

    doWhenButtonClicked("expandPanelButton") {
        hideElements("collapsedControlPanel")
        showElements("expandedControlPanel")
    }
    doWhenButtonClicked("hidePanelButton") {
        hideElements("expandedControlPanel")
        showElements("collapsedControlPanel")
    }

    doWhenLinkClicked("generalTabControl") {
        activateTab("generalTab", "commitTab", "refsTab", "mergeTab", "aboutTab", "remoteTab", "reflogTab")
    }
    doWhenLinkClicked("commitTabControl") {
        activateTab("commitTab", "generalTab", "refsTab", "mergeTab", "aboutTab", "remoteTab", "reflogTab")
    }
    doWhenLinkClicked("refsTabControl") {
        activateTab("refsTab", "generalTab", "commitTab", "mergeTab", "aboutTab", "remoteTab", "reflogTab")
    }
    doWhenLinkClicked("mergeTabControl") {
        activateTab("mergeTab", "generalTab", "commitTab", "refsTab", "aboutTab", "remoteTab", "reflogTab")
    }
    doWhenLinkClicked("remoteTabControl") {
        activateTab("remoteTab", "generalTab", "commitTab", "mergeTab", "refsTab", "aboutTab", "reflogTab")
        updateRemoteTab(activeGraph)
    }
    doWhenLinkClicked("reflogTabControl") {
        activateTab("reflogTab", "generalTab", "commitTab", "mergeTab", "refsTab", "remoteTab", "aboutTab")
        renderReflog(true)
    }
    doWhenLinkClicked("aboutTabControl") {
        activateTab("aboutTab", "generalTab", "commitTab", "mergeTab", "refsTab", "remoteTab", "reflogTab")
    }

    doWhenGuardedButtonClicked("runGCButton", "git gc") {
        var kept = emptyList<String>()
        ActionLog.record(activeGraph, "git gc") { kept = activeGraph.runGarbageCollection() }
        canonicalRelayout(activeGraph)
        reflog.GcHint.message(kept)?.let { ConfirmationDialog.showMessageDialog("Garbage collection", it) }
    }

    doWhenGuardedButtonClicked("expireReflogButton", "git reflog expire") {
        ActionLog.record(activeGraph, "git reflog expire --expire=now --all") { activeGraph.expireReflog() }
    }

    doWhenGuardedButtonClicked("tidyLayoutButton", "tidy layout", undoable = false) {
        val g = activeGraph
        canonicalRelayout(g)
        ActionLog.ok(g.repoName, "tidy layout", "positions recomputed from the commit graph")
    }

    doWhenGuardedButtonClicked("clearGraphButton", "clear graph") {
        ConfirmationDialog.showConfirmationDialog(
            "Are you sure?",
            "Do you really want to reset the active repo graph and start over?"
        ) {
            tracked("clear graph") {
                ActionLog.record(activeGraph, "clear graph") { activeGraph.clearGraph() }
                updateBranchSelects(activeGraph.getBranches(), activeGraph.getRemoteBranches(), activeGraph.defaultBranch)
                updateTagSelects(activeGraph.getTags())
            }
        }
    }

    doWhenGuardedButtonClicked("addCommitButton", "git commit") {
        ActionLog.record(activeGraph, "git commit") { activeGraph.addCommit(conflicting = isCheckboxChecked("conflictingChangeCheckbox")) }
    }

    doWhenGuardedButtonClicked("amendCommitButton", "git commit --amend") {
        ActionLog.record(activeGraph, "git commit --amend") { activeGraph.amendCommit(conflicting = isCheckboxChecked("conflictingChangeCheckbox")) }
    }

    doWhenGuardedButtonClicked("toggleConflictMarkerButton", "toggle conflict marker") {
        val commitId = getUserInput("toggleConflictMarkerInput")
        val command = "toggle conflict marker $commitId"
        if (!activeGraph.doesCommitExist(commitId)) {
            ActionLog.refused(activeGraph.repoName, command, "commit does not exist")
            ConfirmationDialog.showMessageDialog(
                "Commit does not exist",
                "Unable to toggle the conflict marker of '$commitId': commit does not exist."
            )
        } else {
            ActionLog.record(activeGraph, command) { activeGraph.toggleConflictMarker(commitId) }
        }
    }

    doWhenGuardedButtonClicked("cherryPickButton", "git cherry-pick") {
        val commitId = getUserInput("cherryPickInput")
        val command = "git cherry-pick $commitId"
        if (!activeGraph.doesCommitExist(commitId)) {
            ActionLog.refused(activeGraph.repoName, command, "commit does not exist")
            ConfirmationDialog.showMessageDialog(
                "Commit does not exist",
                "Unable to cherry-pick '$commitId': commit does not exist."
            )
        } else {
            ActionLog.record(activeGraph, command) {
                activeGraph.addCommit(commitIdSuffix = "($commitId)", reflogMessage = reflog.ReflogMessages.cherryPick(commitId), commitColor = activeGraph.findCommitFor(commitId)?.commitColor,
                    conflicting = activeGraph.findCommitFor(commitId)?.conflicting ?: false)
            }
        }
    }

    doWhenGuardedButtonClicked("revertButton", "git revert") {
        val commitId = getUserInput("revertInput")
        val command = "git revert $commitId"
        val problem = activeGraph.revertProblem(commitId)
        if (problem != null) {
            ActionLog.refused(activeGraph.repoName, command, problem)
            ConfirmationDialog.showMessageDialog("Unable to revert", problem)
        } else {
            ActionLog.record(activeGraph, command) {
                activeGraph.addCommit(commitIdSuffix = "(-$commitId)", reflogMessage = reflog.ReflogMessages.revert(commitId),
                    conflicting = activeGraph.findCommitFor(commitId)?.conflicting ?: false)
            }
        }
    }

    doWhenGuardedButtonClicked("checkoutCommitButton", "git checkout") {
        activeGraph.checkoutLogged(getUserInput("checkoutCommitInput"), isCheckboxChecked("showLostCommitsCheckbox"))
        updateBranchSelects(activeGraph.getBranches(), activeGraph.getRemoteBranches(), activeGraph.defaultBranch)
    }

    doWhenGuardedButtonClicked("addBranchButton", "git checkout -b") {
        val branchName = graph.normalizeRefNameInput(getUserInput("addBranchInput"))
        val shortCode = getUserInput("addBranchShortCodeInput").lowercase()
        val problem = activeGraph.branchNameProblem(branchName)
            ?: if (shortCode.isNotEmpty()) activeGraph.shortCodeProblem(shortCode) else null
        if (problem != null) {
            ActionLog.refused(activeGraph.repoName, "git checkout -b $branchName", problem)
            val title = if (activeGraph.branchNameProblem(branchName) != null) "Branch name '$branchName' is invalid"
            else "Short code '$shortCode' is invalid"
            ConfirmationDialog.showMessageDialog(title, problem)
        } else {
            var created: graph.Branch? = null
            ActionLog.record(activeGraph, "git checkout -b $branchName", { "short code ${created?.shortCode}" }) {
                created = activeGraph.addBranch(branchName, shortCode)
            }
            updateBranchSelects(activeGraph.getBranches(), activeGraph.getRemoteBranches(), activeGraph.defaultBranch)
        }
    }

    doWhenGuardedButtonClicked("checkoutBranchButton", "git checkout") {
        activeGraph.checkoutLogged(
            getSelectedOption("checkoutBranchInput"),
            isCheckboxChecked("showLostCommitsCheckbox")
        )
        updateBranchSelects(activeGraph.getBranches(), activeGraph.getRemoteBranches(), activeGraph.defaultBranch)
    }

    doWhenGuardedButtonClicked("deleteBranchButton", "git branch -d") {
        val branchName = getSelectedOption("deleteBranchInput")
        val command = "git branch -d $branchName"
        val defaultProblem = activeGraph.deleteBranchProblem(branchName)
        if (defaultProblem != null) {
            ActionLog.refused(activeGraph.repoName, command, defaultProblem)
            ConfirmationDialog.showMessageDialog("Cannot delete default branch", defaultProblem)
        } else if (activeGraph.isBranchCheckedOut(branchName)) {
            ActionLog.refused(activeGraph.repoName, command, "cannot delete the branch which is currently checked out")
            ConfirmationDialog.showMessageDialog(
                "Cannot delete checked out branch",
                "Cannot delete branch which is currently checked out."
            )
        } else {
            ActionLog.record(activeGraph, command) { activeGraph.deleteBranch(branchName) }
            updateBranchSelects(activeGraph.getBranches(), activeGraph.getRemoteBranches(), activeGraph.defaultBranch)
        }
    }

    doWhenGuardedButtonClicked("defaultBranchButton", "set default branch") {
        val branchName = getSelectedOption("defaultBranchInput")
        if (activeGraph.setDefaultBranch(branchName)) {
            ActionLog.ok(activeGraph.repoName, "set default branch", branchName)
        } else {
            ActionLog.refused(activeGraph.repoName, "set default branch", "branch does not exist")
        }
        updateBranchSelects(activeGraph.getBranches(), activeGraph.getRemoteBranches(), activeGraph.defaultBranch)
    }

    doWhenGuardedButtonClicked("resetBranchButton", "git reset --hard") {
        val commitId = getUserInput("resetBranchInput")
        val command = "git reset --hard $commitId"
        if (!activeGraph.doesCommitExist(commitId)) {
            ActionLog.refused(activeGraph.repoName, command, "commit does not exist")
        } else {
            ActionLog.record(activeGraph, command) { activeGraph.resetBranch(commitId) }
        }
    }

    doWhenGuardedButtonClicked("addTagButton", "git tag") {
        val tagName = graph.normalizeRefNameInput(getUserInput("addTagInput"))
        if (activeGraph.doesTagExist(tagName)) {
            ActionLog.refused(activeGraph.repoName, "git tag $tagName", "tag already exists")
            ConfirmationDialog.showMessageDialog(
                "Tag already exists",
                "Cannot create tag $tagName: tag already exists."
            )
        } else {
            ActionLog.record(activeGraph, "git tag $tagName") { activeGraph.addTag(tagName) }
            updateTagSelects(activeGraph.getTags())
        }
    }

    doWhenGuardedButtonClicked("checkoutTagButton", "git checkout") {
        activeGraph.checkoutLogged(
            getSelectedOption("checkoutTagInput"),
            isCheckboxChecked("showLostCommitsCheckbox")
        )
    }

    doWhenGuardedButtonClicked("deleteTagButton", "git tag -d") {
        val tagName = getSelectedOption("deleteTagInput")
        ActionLog.record(activeGraph, "git tag -d $tagName") { activeGraph.deleteTag(tagName) }
        updateTagSelects(activeGraph.getTags())
    }

    doWhenCheckboxClicked("noFFCheckbox") { if (it) setCheckbox("squashCheckbox", false) }
    doWhenCheckboxClicked("squashCheckbox") { if (it) setCheckbox("noFFCheckbox", false) }
    doWhenGuardedButtonClicked("mergeBranchButton", "git merge") {
        val noFF = isCheckboxChecked("noFFCheckbox")
        val squash = isCheckboxChecked("squashCheckbox")
        val source = getSelectedOption("mergeBranchInput")
        val command = "git merge${if (squash) " --squash" else if (noFF) " --no-ff" else ""} $source"
        if (!ActionLog.recordOrRefuse(activeGraph, command, "already up to date") { activeGraph.merge(noFF, source, squash) }) {
            ConfirmationDialog.showMessageDialog("Already up-to-date.", "Branch does not need to be merged.")
        }
        updatePendingControls(activeGraph)
    }

    doWhenButtonClicked("pendingContinueButton") {
        val kind = activeGraph.pending?.kind
        val command = "git ${kind?.name?.lowercase() ?: "merge"} --continue"
        tracked(command) { ActionLog.record(activeGraph, command) { activeGraph.continuePending() } }
        updatePendingControls(activeGraph)
    }

    doWhenButtonClicked("pendingAbortButton") {
        val kind = activeGraph.pending?.kind
        val command = "git ${kind?.name?.lowercase() ?: "merge"} --abort"
        tracked(command) { ActionLog.record(activeGraph, command, { "pending operation dropped" }) { activeGraph.abortPending() } }
        updatePendingControls(activeGraph)
    }

    doWhenGuardedButtonClicked("rebaseBranchButton", "git rebase") {
        val target = getSelectedOption("rebaseBranchInput")
        if (!ActionLog.recordOrRefuse(activeGraph, "git rebase $target", "already up to date, nothing to rebase") { activeGraph.rebase(target) }) {
            ConfirmationDialog.showMessageDialog("Already up-to-date.", "Branch cannot be rebased.")
        }
    }

    doWhenGuardedButtonClicked("interactiveRebaseButton", "git rebase -i") {
        val g = activeGraph
        val n = getUserInput("interactiveRebaseCount").trim().toIntOrNull() ?: 0
        val problem = g.interactiveRebaseProblem(n)
        if (problem != null) {
            ActionLog.refused(g.repoName, "git rebase -i HEAD~$n", problem)
            ConfirmationDialog.showMessageDialog("Unable to rebase", problem)
        } else {
            ui.RebasePlanDialog.show(n, g.interactiveRebaseRange(n).map { it.id }) { plan ->
                val command = "git rebase -i HEAD~$n (${plan.joinToString(", ") { "${it.action.label} ${it.commitId}" }})"
                val done = tracked("git rebase -i HEAD~$n") {
                    ActionLog.recordOrRefuse(g, command, "already up to date, nothing to rebase") { g.interactiveRebase(plan) }
                }
                if (!done) {
                    ConfirmationDialog.showMessageDialog("Already up-to-date.", "The plan does not change the history.")
                }
                updatePendingControls(g)
            }
        }
    }

    doWhenCheckboxClicked("showLostCommitsCheckbox") { activeGraph.showLostCommits(it) }
    doWhenCheckboxClicked("highContrastCheckbox") { on ->
        ui.ViewSettingStore.highContrast = on
        switchCanvasStyle(if (on) components.CanvasStyle.HighContrastStyle else components.CanvasStyle.Standard)
    }
}

fun updateBranchSelects(branches: List<AbstractBranch>, remoteBranches: List<AbstractBranch> = emptyList(), defaultBranch: String? = null) {
    val branchNames = branches
        .map { it.id }
        .filter { it != "HEAD" }

    // Like `git checkout <TAB>`: local branches, remote-only names (DWIM), then origin/<name> (detached)
    val remoteOnly = remoteBranches
        .map { (it as RemoteBranch).name }
        .filter { it !in branchNames }
    UiControl.setSelectOptions("checkoutBranchInput", branchNames + remoteOnly + remoteBranches.map { it.id })
    UiControl.setSelectOptions("deleteBranchInput", branchNames)
    UiControl.setSelectOptions("defaultBranchInput", branchNames)
    document.getElementById("defaultBranchLabel")?.textContent = "Default branch: ${defaultBranch ?: "-"}"
    UiControl.setSelectOptions("mergeBranchInput", branchNames)
    UiControl.setSelectOptions("rebaseBranchInput", branchNames)
}

fun updateTagSelects(tags: List<AbstractBranch>) {
    val tagNames = tags.map { it.id }
    UiControl.setSelectOptions("deleteTagInput", tagNames)
    UiControl.setSelectOptions("checkoutTagInput", tagNames)
}
