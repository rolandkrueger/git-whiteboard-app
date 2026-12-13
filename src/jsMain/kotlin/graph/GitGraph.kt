package graph

import components.RepoRegion
import config.GitGraphConfiguration
import kotlinx.browser.window
import konvajs.Circle
import konvajs.CircleConfig
import konvajs.Layer
import reflog.Reflog
import refs.DefaultBranch
import reflog.ReflogEntry
import reflog.ReflogMessages
import components.jso
import scenario.BranchSnapshot
import scenario.CommitSnapshot
import scenario.HeadSnapshot
import scenario.RemoteBranchSnapshot
import scenario.RepoSnapshot
import scenario.TagSnapshot

class GitGraph(
    private val layer: Layer,
    private val idAllocator: CommitIdAllocator,
    repoName: String = "my-repo",
    private val config: GitGraphConfiguration = GitGraphConfiguration()
) {
    private val checkoutHandler: (Commit) -> (() -> Unit)
    private val commits = mutableListOf<Commit>()
    private val branches = mutableListOf<AbstractBranch>()
    private val tags = mutableListOf<AbstractBranch>()
    private val remoteBranches = mutableListOf<RemoteBranch>()
    private var globalCommitNumber = 0
    private var globalSwimlaneCounter = 0
    private var isRemoteRepo = false
    private lateinit var headRef: Head
    private var head: Head
        get() = headRef
        set(value) {
            headRef = value
            value.isBare = isRemoteRepo
        }
    private var showLostCommits = true

    // HEAD reflog, newest first (ADR 0011). Only commands on this repo write to it, never push/fetch into it.
    private var reflog: List<ReflogEntry> = emptyList()
    private var reflogMuted = false

    /** Explicit default branch (ADR 0005 amendment): independent of HEAD; clones check it out. */
    var defaultBranch: String = DefaultBranch.INITIAL
        private set

    /** Makes [name] the default branch; false if no such local branch. HEAD and the reflog are untouched. */
    fun setDefaultBranch(name: String): Boolean {
        if (localBranches().none { it.id == name }) return false
        defaultBranch = name
        return true
    }
    private var highlightRing: Circle? = null

    /** The HEAD reflog, newest first: index n is `HEAD@{n}`. */
    fun getReflog(): List<ReflogEntry> = reflog

    private fun logHead(message: String) {
        if (!reflogMuted) reflog = Reflog.record(reflog, head.commit.id, message)
    }

    private fun <T> withoutReflog(block: () -> T): T {
        val old = reflogMuted
        reflogMuted = true
        try { return block() } finally { reflogMuted = old }
    }

    private fun headName(): String = if (head.isDetached) head.commit.id else head.targetBranch!!.id

    /** Logs a finished rebase: HEAD returns to the rebased branch, or stays on the new tip when detached. */
    private fun logRebaseFinish(prefix: String) {
        if (head.isDetached) logHead("$prefix (finish): ${head.commit.id}")
        else logHead(ReflogMessages.rebaseFinish(prefix, head.targetBranch!!.id))
    }

    private var highlightedId: String? = null

    /** Rings the commit [id] in the graph (reflog entry hover/selection); null removes the ring. */
    fun highlightCommit(id: String?) {
        highlightedId = id
        highlightRing?.destroy()
        highlightRing = null
        val commit = id?.let { findCommitFor(it) }
        if (commit != null && !(commit.isLostInReflog && !showLostCommits)) {
            val c = commit.commitCircle.center()
            val ring = Circle(jso<CircleConfig> {
                x = c.x
                y = c.y
                radius = config.commitRadius + 8
                stroke = components.CanvasStyle.active.selectionRingColor
                strokeWidth = components.CanvasStyle.active.selectionRingWidth
                listening = false
            })
            layer.add(ring.asDynamic())
            highlightRing = ring
        }
        layer.batchDraw()
    }

    private val regionLeft = config.leftOffset - 60
    private val regionInitialTop = config.bottomOffset - 320
    private val regionInitialWidth = 700
    private val regionInitialHeight = 480
    /** Fixed bottom anchor: the region never shrinks below its initial bottom edge. */
    private val regionBottom = regionInitialTop + regionInitialHeight

    var repoName: String = repoName
        private set

    private val repoRegion = RepoRegion(this.repoName, regionLeft, regionInitialTop, regionInitialWidth, regionInitialHeight)

    /** The horizontal canvas offset for this repo's region, used to position new repos to the right. */
    val xOffset: Int get() = config.xOffset

    val yOffset: Int get() = config.yOffset

    /** Initial height of the repo region; a clone below this repo is offset by this plus the clone gap. */
    val initialRegionHeight: Int get() = regionInitialHeight

    /** Current region height: it grows upward from the fixed bottom edge as commits climb. */
    val currentRegionHeight: Int get() {
        val minCommitY = commits.minOfOrNull { config.bottomOffset - it.linePosition * config.commitDistance }
            ?: return regionInitialHeight
        val neededTop = minCommitY - config.commitRadius - 90
        return maxOf(regionBottom - minOf(neededTop, regionInitialTop), regionInitialHeight)
    }

    /** Removes this repo's Konva layer (used when the graph is rebuilt at a new position). */
    fun destroy() {
        layer.destroy()
    }

    /** Stable identity of this repo for remote links (ADR 0005); unlike repoName it never changes on rename. */
    var repoId: Int = 0

    /** Repo id of this repo's "origin" remote, or null when it was not created by a clone. */
    var remoteRepoId: Int? = null

    /** True once this repo was wiped by clearGraph(); clones treat such a remote as not available (ADR 0005). Not persisted. */
    var wasCleared: Boolean = false

    var isActive: Boolean = false
        set(value) {
            field = value
            repoRegion.setActive(value)
            layer.batchDraw()
        }

    init {
        head = Head(Commit("", 0, 0, config = config))
        checkoutHandler = { commit -> { checkoutByClick(commit.id) } }
    }

    /** Double-click handler for branch/tag labels; refused while a conflict is pending, like [checkoutHandler]. */
    private fun labelCheckoutHandler(target: () -> String): () -> Unit = { checkoutByClick(target()) }

    private fun checkoutByClick(target: String) {
        if (pending != null) {
            GitGraph.onPendingRefused?.invoke()
            ActionLog.refused(repoName, "git checkout $target", RemoteOps.RESOLVE_FIRST)
        } else {
            undoableAction("git checkout $target") { checkoutLogged(target, showLostCommits) }
        }
    }

    /** Checkout as one user action: logs one action log line, a refusal as a warning. */
    fun checkoutLogged(id: String, doShowLostCommits: Boolean) {
        val command = "git checkout $id"
        val before = logState()
        val refusal = checkout(id, doShowLostCommits)
        if (refusal != null) ActionLog.refused(repoName, command, refusal)
        else ActionLog.ok(repoName, command, ActionLog.diff(before, logState()).ifEmpty { "no change" })
    }

    /** Picture of the graph for the action log. */
    fun logState(): ActionLog.State = ActionLog.State(
        commitIds = commits.map { it.id },
        lostIds = commits.filter { it.isLostInReflog }.map { it.id }.toSet(),
        conflictingIds = commits.filter { it.conflicting }.map { it.id }.toSet(),
        branches = localBranches().associate { it.id to it.commit.id },
        tags = tags.associate { it.id to it.commit.id },
        remoteBranches = remoteBranches.associate { it.name to it.commit.id },
        headBranch = head.targetBranch?.id,
        headCommit = head.commit.id,
        pendingKind = pending?.kind
    )

    /** Returns true if the given canvas-absolute coordinates fall within this repo's region. */
    fun containsPoint(x: Double, y: Double): Boolean = repoRegion.containsPoint(x, y)

    /** Region rectangle (left, top, width, height) in canvas coordinates; used to draw remote connection lines. */
    val regionBounds: List<Int> get() = listOf(repoRegion.left, repoRegion.top, repoRegion.width, repoRegion.height)

    /** Called after the region bounds were recalculated, so connection lines can follow region growth. */
    var onRegionBoundsChanged: (() -> Unit)? = null

    /** Updates the remote cues of this repo's region: remote styling/badge and `origin -> <name>` on a clone. */
    fun setRemoteLinks(isRemote: Boolean, originName: String?) {
        repoRegion.setRemoteLinks(isRemote, originName)
        isRemoteRepo = isRemote
        head.isBare = isRemote
        layer.batchDraw()
    }

    fun renameRepository(newName: String) {
        repoName = newName
        repoRegion.setName(newName)
        layer.batchDraw()
    }

    /**
     * Recalculates the region bounding box from actual commit positions and updates the
     * RepoRegion. The region can only grow — it never shrinks below its initial size.
     * Must be called before every layer.batchDraw() in graph-mutating operations.
     */
    private fun updateRegionBounds() {
        if (commits.isEmpty()) return

        val PADDING_RIGHT = 80
        val PADDING_TOP = 90

        // Compute maximum x (rightward growth as swimlanes increase)
        val maxCommitX = commits.maxOf { config.leftOffset + it.swimlane * config.swimlaneDistance }
        val neededRight = maxCommitX + config.commitRadius + PADDING_RIGHT
        val newWidth = maxOf(neededRight - regionLeft, regionInitialWidth)

        // Compute minimum y (upward growth as linePositions increase)
        val minCommitY = commits.minOf { config.bottomOffset - it.linePosition * config.commitDistance }
        val neededTop = minCommitY - config.commitRadius - PADDING_TOP
        val newTop = minOf(neededTop, regionInitialTop)
        val newHeight = maxOf(regionBottom - newTop, regionInitialHeight)

        repoRegion.updateBounds(newTop, newWidth, newHeight)
        onRegionBoundsChanged?.invoke()
    }

    private var initialized = false

    fun initGraph() {
        if (globalCommitNumber > 0) {
            throw IllegalStateException("Git graph may only be initialized once.")
        }

        if (!initialized) {
            repoRegion.render(layer)
            initialized = true
        }
        val branchColor = BranchColors.nextColor()
        val initialCommit = Commit("m${idAllocator.next()}", globalCommitNumber++, 0, commitColor = branchColor, config = config)
        initialCommit.commitCircle.onDoubleClick(checkoutHandler(initialCommit))
        commits.add(initialCommit)
        head = Head(initialCommit)
        branches.add(head)

        initialCommit.render(layer)
        addBranch("main", 2, branchColor, "m")
        reflog = Reflog.record(emptyList(), initialCommit.id, ReflogMessages.initialCommit(initialCommit.id))
        head.render(layer)
        updateRegionBounds()
        layer.batchDraw()
    }

    fun addCommit(
        mergedParentCommit: Commit? = null,
        newCommitId: String? = null,
        commitIdSuffix: String = "",
        commitColor: String? = null,
        conflicting: Boolean = false,
        reflogMessage: String? = null
    ) {
        addCommit(
            mergedParentCommit,
            newCommitId,
            commitIdSuffix,
            commitColor,
            conflicting,
            head.commit,
            head.targetBranch?.swimlane
                ?: if (head.isDetached && head.swimlane == -1) globalSwimlaneCounter++ else head.swimlane,
            globalCommitNumber++,
            reflogMessage
        )
    }

    private fun addCommit(
        mergedParentCommit: Commit? = null,
        newCommitId: String? = null,
        commitIdSuffix: String = "",
        commitColor: String? = null,
        conflicting: Boolean = false,
        parentCommit: Commit?,
        swimlane: Int,
        linePosition: Int,
        reflogMessage: String? = null
    ) {
        fun moveHeadTo(commit: Commit) {
            head.commit.removeBranch(head)
            head.commit = commit
            commit.addBranch(head)
        }

        var newSwimlane = swimlane

        if (isHeadOnOccupiedSwimlane()) {
            shiftCommitsToTheRight(head.commit.swimlane + 1)
            newSwimlane++
            currentBranch().swimlane = newSwimlane
        }

        val oldHeadCommit = head.commit
        if (head.isDetached && head.swimlane == -1) {
            head.swimlane = newSwimlane
        }
        val currentBranch = currentBranch()
        val id = (newCommitId ?: calcCommitId(currentBranch)) + commitIdSuffix
        val newCommitColor =
            commitColor ?: if (head.isDetached) head.commitColor else head.targetBranch?.commitColor ?: ""
        val commit = Commit(
            id, linePosition, newSwimlane, parentCommit,
            newCommitColor, config, conflicting
        )
        parentCommit?.childCommit = commit
        mergedParentCommit?.childCommit = commit
        commit.mergedCommit = mergedParentCommit
        commit.render(layer)
        commit.commitCircle.onDoubleClick(checkoutHandler(commit))
        commits.add(commit)
        if (head.isDetached) {
            moveHeadTo(commit)
            head.attachToCommit(head.commit, layer)
        } else {
            moveBranch(currentBranch, head.commit, commit)
            head.attachToBranch(currentBranch, layer)
            currentBranch.attachToCommit(head.commit, layer)
        }

        logHead(reflogMessage ?: ReflogMessages.commit(id))
        oldHeadCommit.repositionBranches(layer)
        calculateLostCommits()
        updateRegionBounds()
        layer.batchDraw()
    }

    private fun isHeadOnOccupiedSwimlane(): Boolean {
        val currentSwimlane = head.targetBranch?.swimlane ?: head.swimlane
        val currentLinePosition = head.commit.linePosition
        commits.filter { it.swimlane == currentSwimlane && it.linePosition > currentLinePosition }
            .ifEmpty {
                branches
                    .filterNot { it == head.targetBranch || it == head }
                    .filter {
                        it.swimlane == currentSwimlane && head.commit != it.commit
                    }
                    .ifEmpty {
                        return false
                    }
            }

        return true
    }

    fun amendCommit(conflicting: Boolean = false) {
        val amendedCommitSwimlane = head.commit.swimlane + 1
        shiftCommitsToTheRight(amendedCommitSwimlane)
        addCommit(
            newCommitId = "${head.commit.id}*",
            commitColor = head.commit.commitColor,
            conflicting = conflicting,
            parentCommit = head.commit.parent,
            swimlane = amendedCommitSwimlane,
            linePosition = head.commit.linePosition,
            reflogMessage = ReflogMessages.amend("${head.commit.id}*")
        )
        calculateLostCommits()
        layer.batchDraw()
    }

    /** Toggles the conflict marker of an existing commit; false when the id is unknown. */
    fun toggleConflictMarker(id: String): Boolean {
        val commit = findCommitFor(id) ?: return false
        commit.setConflicting(!commit.conflicting, layer)
        // Rerendering the commit and its descendants rebuilds their circles; restore lost/hidden state.
        calculateLostCommits()
        showLostCommits(showLostCommits)
        return true
    }

    private fun shiftCommitsToTheRight(swimlaneStart: Int) {
        commits.forEach {
            if (it.swimlane >= swimlaneStart) {
                it.shiftRight(layer)
            }
            if (globalSwimlaneCounter <= it.swimlane) {
                globalSwimlaneCounter = it.swimlane + 1
            }
        }
        branches.forEach {
            if (it.swimlane >= swimlaneStart) {
                it.shiftToNextSwimlane()
            }
        }
        commits.forEach {
            if (it.isLostInReflog) {
                it.rerender(layer)
            }
        }
    }

    fun doesCommitExist(id: String) = commits.any { it.id == id }
    fun findCommitFor(id: String) = commits.find { it.id == id }

    /** Upstream state of the current branch, as shown in the Remote tab. */
    class UpstreamStatus(
        val detached: Boolean,
        val branchName: String?,
        val upstream: String?,
        val ahead: Int,
        val behind: Int
    )

    /** Describes the current branch's upstream and its ahead/behind counts (commit-id set difference). */
    fun upstreamStatus(): UpstreamStatus {
        if (head.isDetached) return UpstreamStatus(true, null, null, 0, 0)
        val branch = head.targetBranch as? Branch ?: return UpstreamStatus(false, null, null, 0, 0)
        val remote = branch.upstream?.let { up -> remoteBranches.find { it.id == up } }
            ?: return UpstreamStatus(false, branch.id, null, 0, 0)
        val local = ancestorIds(branch.commit)
        val upstreamIds = ancestorIds(remote.commit)
        return UpstreamStatus(false, branch.id, remote.id, (local - upstreamIds).size, (upstreamIds - local).size)
    }

    /** IDs of [start] and everything reachable through parent and merged-parent links. */
    fun ancestorIds(start: Commit): Set<String> {
        val ids = mutableSetOf<String>()
        val stack = mutableListOf(start)
        while (stack.isNotEmpty()) {
            val c = stack.removeAt(stack.size - 1)
            if (!ids.add(c.id)) continue
            c.parent?.let { stack.add(it) }
            c.mergedCommit?.let { stack.add(it) }
        }
        return ids
    }

    /** Why [id] cannot be reverted (null if it can): unknown, merge commit, or outside HEAD's history. */
    fun revertProblem(id: String): String? {
        val commit = findCommitFor(id) ?: return "Unable to revert '$id': commit does not exist."
        if (commit.mergedCommit != null) return "Unable to revert '$id': merge commits cannot be reverted here (real Git needs -m <parent>)."
        if (id !in ancestorIds(head.commit)) return "Unable to revert '$id': only commits in the current history (HEAD and its ancestors) can be reverted."
        return null
    }

    /** What a receiver needs to recreate a commit: identity, colour and parent links (ADR 0004/0005). */
    class CommitDescription(
        val id: String,
        val commitColor: String,
        val parentId: String?,
        val mergedParentId: String?,
        val conflicting: Boolean = false
    )

    /**
     * Describes the commits reachable from [tip] that the receiver lacks ([receiverHas] is false), parents first.
     * Traversal stops at commits the receiver already has.
     */
    fun describeMissingCommits(tip: Commit, receiverHas: (String) -> Boolean): List<CommitDescription> {
        val result = mutableListOf<CommitDescription>()
        val seen = mutableSetOf<String>()
        // iterative post-order DFS: (commit, parentsExpanded)
        val stack = mutableListOf(tip to false)
        while (stack.isNotEmpty()) {
            val (c, expanded) = stack.removeAt(stack.size - 1)
            if (expanded) {
                result.add(CommitDescription(c.id, c.commitColor, c.parent?.id, c.mergedCommit?.id, c.conflicting))
                continue
            }
            if (receiverHas(c.id) || !seen.add(c.id)) continue
            stack.add(c to true)
            c.mergedCommit?.let { stack.add(it to false) }
            c.parent?.let { stack.add(it to false) }
        }
        return result
    }

    /**
     * Generic commit-receiving primitive for push and fetch (ADR 0005 decision 5). Creates the commits of
     * [descriptions] (parents first) that do not exist here yet, keeping ID, colour and parents; the layout is
     * decided here: new linePositions and one lane. With [preferredSwimlane] the lane of the receiving ref is used,
     * shifting to the right when it holds commits that are not ancestors of the new ones; null allocates a new lane.
     * Moves no refs. Returns the created commits.
     */
    fun receiveCommits(descriptions: List<CommitDescription>, preferredSwimlane: Int?): List<Commit> {
        val missing = descriptions.filter { !doesCommitExist(it.id) }
        if (missing.isEmpty()) return emptyList()
        var lane = preferredSwimlane
        if (lane == null) {
            lane = globalSwimlaneCounter++
        } else {
            val base = missing.first().parentId?.let { findCommitFor(it) }
            val occupied = commits.any { it.swimlane == lane && it != base && (base == null || !it.isAncestorOf(base)) }
            if (occupied) {
                shiftCommitsToTheRight(lane + 1)
                lane++
            }
        }
        if (globalSwimlaneCounter <= lane) globalSwimlaneCounter = lane + 1
        val created = mutableListOf<Commit>()
        for (d in missing) {
            val parent = d.parentId?.let { findCommitFor(it) }
            val merged = d.mergedParentId?.let { findCommitFor(it) }
            val commit = Commit(d.id, globalCommitNumber++, lane, parent, d.commitColor, config, d.conflicting)
            parent?.childCommit = commit
            merged?.childCommit = commit
            commit.mergedCommit = merged
            commit.render(layer)
            commit.commitCircle.onDoubleClick(checkoutHandler(commit))
            commits.add(commit)
            created.add(commit)
        }
        calculateLostCommits()
        updateRegionBounds()
        layer.batchDraw()
        return created
    }

    fun branchTip(name: String): Commit? = (findBranch(name) as? Branch)?.commit

    fun branchUpstream(name: String): String? = (findBranch(name) as? Branch)?.upstream

    fun setBranchUpstream(name: String, upstream: String?) {
        (findBranch(name) as? Branch)?.upstream = upstream
    }

    /** Moves an existing local branch (and HEAD, if it is checked out) onto [commit]; a plain ref move. */
    fun moveBranchTo(name: String, commit: Commit) {
        val branch = findBranch(name) ?: return
        val old = branch.commit
        old.removeBranch(branch)
        if (branch.isCheckedOut()) old.removeBranch(head)
        branch.swimlane = commit.swimlane
        branch.commit = commit
        branch.attachToCommit(commit, layer)
        old.repositionBranches(layer)
        calculateLostCommits()
        layer.batchDraw()
    }

    /** Creates a local branch label at [commit] without checking it out (used by push into this repo). */
    fun createBranchAt(name: String, commit: Commit, color: String, shortCode: String = "") {
        val branch = Branch(name, commit.swimlane, commit = commit, commitColor = color, shortCode = shortCode.ifEmpty { deriveShortCode(name) })
        branches.add(branch)
        branches.sortBy { it.id }
        branch.onDoubleClick(labelCheckoutHandler { name })
        branch.render(layer)
        branch.attachToCommit(commit, layer)
        calculateLostCommits()
        layer.batchDraw()
    }

    fun branchColor(name: String): String = findBranch(name)?.commitColor ?: ""

    /** Flags this repo's region red for ~1.5 s (rejected push). */
    fun flashAlert() {
        repoRegion.setAlert()
        layer.batchDraw()
        window.setTimeout({
            repoRegion.setActive(isActive)
            layer.batchDraw()
        }, 1500)
    }

    /**
     * Calculates the current branch based on the HEAD pointer. If the HEAD is detached, return the HEAD as a result.
     * Otherwise return the currently checked out branch.
     */
    private fun currentBranch(): AbstractBranch {
        return if (head.isDetached) {
            head
        } else {
            head.targetBranch!!
        }
    }

    private fun moveBranch(branch: AbstractBranch, from: Commit, to: Commit) {
        from.removeBranch(branch)
        to.addBranch(branch)
        branch.commit = to
        branch.getLabel().attachToCommit(to, layer)
        if (!head.isDetached) {
            head.attachToBranch(branch, layer)
            head.commit = to
        }
    }

    /** Adds a branch; an empty [shortCode] is derived from the name (ADR 0007). */
    fun addBranch(id: String, shortCode: String = ""): Branch {
        return addBranch(id, 1, BranchColors.nextColor(), shortCode.ifEmpty { deriveShortCode(id) })
    }

    private fun addBranch(id: String, counter: Int, commitColor: String, shortCode: String): Branch {
        val branch = Branch(
            id, globalSwimlaneCounter++, commit = head.commit, counter = counter, commitColor = commitColor,
            shortCode = shortCode
        )
        branches.add(branch)
        branches.sortBy { it.id }
        head.commit.removeBranch(head)
        branch.onDoubleClick(labelCheckoutHandler { id })
        branch.attachToCommit(head.commit, layer)
        branch.render(layer)
        checkout(id, showLostCommits)
        return branch
    }

    fun getBranches(): List<AbstractBranch> = branches

    fun addTag(id: String) {
        val tag = Tag(id, head.commit)

        tag.render(layer)
        tag.onDoubleClick(labelCheckoutHandler { tag.commit.id })
        tags.add(tag)
        tags.sortBy { it.id }
    }

    fun getTags(): List<AbstractBranch> = tags

    fun getRemoteBranches(): List<RemoteBranch> = remoteBranches

    /** Colours of this repo's local and remote-tracking branches (not HEAD). */
    fun branchColors(): Set<String> =
        (branches.filter { it !is Head } + remoteBranches).map { it.commitColor }.toSet()

    /** Creates or moves the remote-tracking label `origin/<name>` onto [commit]. */
    fun setRemoteBranch(name: String, commit: Commit) {
        val existing = remoteBranches.find { it.name == name }
        if (existing != null) {
            existing.commit.removeBranch(existing)
            val oldCommit = existing.commit
            existing.commit = commit
            existing.attachToCommit(commit, layer)
            oldCommit.repositionBranches(layer)
        } else {
            val remote = RemoteBranch(name, commit.swimlane, commit, commit.commitColor)
            remoteBranches.add(remote)
            remoteBranches.sortBy { it.name }
            remote.onDoubleClick(labelCheckoutHandler { remote.id })
            remote.render(layer)
            remote.attachToCommit(commit, layer)
        }
        calculateLostCommits()
        layer.batchDraw()
    }

    /** Removes the remote-tracking label `origin/<name>`; commits stay. */
    fun removeRemoteBranch(name: String) {
        val existing = remoteBranches.find { it.name == name } ?: return
        existing.commit.removeBranch(existing)
        existing.removeFrom(layer)
        remoteBranches.remove(existing)
        existing.commit.repositionBranches(layer)
        calculateLostCommits()
        layer.batchDraw()
    }

    /** Returns the refusal reason when nothing was checked out, else null. */
    fun checkout(id: String, doShowLostCommits: Boolean, asCommit: Boolean = false): String? {
        val oldHeadCommit = head.commit
        val oldHeadName = headName()
        val oldHeadBranch = head.targetBranch

        // asCommit: the id is a commit id (reflog entry) and must not be read as a same-named branch or tag
        var targetBranch = if (asCommit) null else findBranch(id)
        var targetCommit = if (asCommit) commits.find { it.id == id } else if (targetBranch == null) findTag(id)?.commit ?: commits.find { it.id == id } else null
        if (targetBranch == null && targetCommit == null) {
            // origin/<name>: detached HEAD on the tracking label's commit
            targetCommit = remoteBranches.find { it.id == id }?.commit
        }
        if (targetBranch == null && targetCommit == null) {
            // DWIM: <name> without a local branch but with origin/<name> creates a local tracking branch
            val remote = remoteBranches.find { it.name == id }
            if (remote != null) {
                val problem = branchNameProblem(id)
                if (problem != null) {
                    val reason = "Cannot create branch '$id' to track origin/$id: $problem"
                    GitGraph.onCheckoutRefused?.invoke(reason)
                    return reason
                }
                createBranchAt(id, remote.commit, remote.commitColor)
                setBranchUpstream(id, remote.id)
                targetBranch = findBranch(id)
            }
        }
        if (targetBranch != null) {
            // checking out a branch
            head.targetBranch?.headRemoved()
            head.targetBranch = targetBranch
            targetBranch.checkedOut(head)
            head.commit.removeBranch(head)
            head.attachToBranch(targetBranch, layer)
        } else if (targetCommit != null) {
            // a commit id, tag or tracking ref was given to check out: create a detached HEAD
            if (!head.isDetached) {
                head.targetBranch?.headRemoved()
                head.targetBranch = null
            }
            head.swimlane = -1 // calculate new swimlane as soon as a new commit is added
            moveBranch(head, head.commit, targetCommit)
            head.attachToCommit(targetCommit, layer)
        } else {
            return "unknown branch, tag or commit '$id'"
        }
        if (head.commit != oldHeadCommit || head.targetBranch != oldHeadBranch) {
            logHead(ReflogMessages.checkout(oldHeadName, id))
        }
        oldHeadCommit.repositionBranches(layer)
        calculateLostCommits()
        showLostCommits(doShowLostCommits)
        layer.batchDraw()
        return null
    }

    /** The operation stopped on a conflict (ADR 0006), or null. While set, other graph operations are refused. */
    var pending: PendingOperation? = null
        private set
    private val pendingRings = mutableListOf<Circle>()

    /**
     * Merges [targetBranchId] into the current branch. Returns false when there is nothing to merge.
     * A non-fast-forward merge where both sides carry a marked commit since the merge base does not
     * create the merge commit but leaves a MERGE [pending] operation (check [pending] after the call).
     */
    fun merge(noFF: Boolean, targetBranchId: String, squash: Boolean = false, reflogPrefix: String = "merge"): Boolean {
        // Source may also be a tracking ref (origin/<name>), used by pull; those are not listed in dropdowns.
        val targetBranch = findBranch(targetBranchId) ?: remoteBranches.find { it.id == targetBranchId }
            ?: throw IllegalStateException("target branch is null")
        if (targetBranch == currentBranch() || targetBranch.commit.isAncestorOf(currentBranch().commit)) {
            return false
        }
        return if (squash || noFF || !currentBranch().commit.isAncestorOf(targetBranch.commit)) {
            val ours = ancestorIds(currentBranch().commit)
            val theirs = ancestorIds(targetBranch.commit)
            val squashed = if (squash) commits.filter { it.id in theirs && it.id !in ours } else emptyList()
            val squashSuffix = if (squash) squashRangeSuffix(squashed, targetBranch.commit) else null
            val markedOurs = commits.filter { it.conflicting && it.id in ours && it.id !in theirs }
            val markedTheirs = commits.filter { it.conflicting && it.id in theirs && it.id !in ours }
            if (markedOurs.isNotEmpty() && markedTheirs.isNotEmpty()) {
                startPending(
                    PendingOperation(
                        PendingKind.MERGE,
                        "MERGING - CONFLICT",
                        "CONFLICT: ${currentBranch().id} and $targetBranchId both changed the same spot. Continue or Abort.",
                        (markedOurs + markedTheirs).map { it.id },
                        targetBranch.commit.id,
                        currentBranch().id,
                        squashSuffix = squashSuffix,
                        reflogPrefix = reflogPrefix,
                        mergeSourceName = targetBranchId
                    )
                )
            } else if (squash) {
                addCommit(
                    commitIdSuffix = squashSuffix ?: "", conflicting = squashed.any { it.conflicting },
                    reflogMessage = ReflogMessages.mergeMade(reflogPrefix, targetBranchId, squash = true)
                )
            } else {
                addCommit(
                    targetBranch.commit, "${currentBranch().commit.id}${targetBranch.commit.id}",
                    reflogMessage = ReflogMessages.mergeMade(reflogPrefix, targetBranchId, squash = false)
                )
            }
            true
        } else {
            // fast-forward current branch to target branch's commit
            moveBranch(currentBranch(), currentBranch().commit, targetBranch.commit)
            logHead(ReflogMessages.mergeFastForward(reflogPrefix, targetBranchId))
            true
        }
    }

    /** `(oldest..newest)` of the squashed commits, or `(only)` for a single one; the tip is always the newest. */
    private fun squashRangeSuffix(squashed: List<Commit>, tip: Commit): String {
        val oldest = squashed.firstOrNull() ?: tip
        return if (oldest.id == tip.id) "(${tip.id})" else "(${oldest.id}..${tip.id})"
    }

    /** Enters the pending state: badge in the region header and a red ring around each highlighted commit. */
    private fun startPending(op: PendingOperation) {
        pending = op
        val r = config.commitRadius
        op.highlightIds.mapNotNull { findCommitFor(it) }.forEach {
            val c = it.commitCircle.center()
            val ring = Circle(jso<CircleConfig> {
                x = c.x
                y = c.y
                radius = r + 7
                stroke = components.CanvasStyle.active.conflictRingColor
                strokeWidth = components.CanvasStyle.active.conflictRingWidth
                components.CanvasStyle.active.conflictRingDash?.let { dash = it.toTypedArray<Number>() }
                listening = false
            })
            layer.add(ring.asDynamic())
            pendingRings.add(ring)
        }
        repoRegion.setPendingBadge(op.badge)
        layer.batchDraw()
    }

    /** Re-establishes a pending state on a rebuilt graph (the snapshot does not carry it). */
    fun restorePending(op: PendingOperation) = startPending(op)

    private fun clearPending() {
        pending = null
        pendingRings.forEach { it.destroy() }
        pendingRings.clear()
        repoRegion.setPendingBadge(null)
        layer.batchDraw()
    }

    /** Finishes the pending operation: a merge creates its (unmarked) merge commit. */
    fun continuePending() {
        val op = pending ?: return
        clearPending()
        when (op.kind) {
            PendingKind.MERGE -> {
                val source = findCommitFor(op.mergeSourceCommitId ?: return) ?: return
                // Build the merge commit on the branch that was checked out when the merge stopped.
                val ontoId = op.mergeOntoBranchId
                if (ontoId != null && ontoId != currentBranch().id && findBranch(ontoId) != null) {
                    withoutReflog { checkout(ontoId, showLostCommits) }
                }
                val sourceName = op.mergeSourceName ?: source.id
                if (op.squashSuffix != null) {
                    addCommit(
                        commitIdSuffix = op.squashSuffix,
                        reflogMessage = ReflogMessages.mergeMade(op.reflogPrefix, sourceName, squash = true)
                    )
                } else {
                    addCommit(
                        source, "${currentBranch().commit.id}${source.id}",
                        reflogMessage = ReflogMessages.mergeMade(op.reflogPrefix, sourceName, squash = false)
                    )
                }
            }
            PendingKind.REBASE -> if (op.rebaseGroups.isNotEmpty()) replayInteractive(
                op.rebaseBranchId, op.rebaseOriginalHeadId ?: return, op.rebaseGroups, op.rebaseNext, op.rebaseLane,
                op.rebaseOrder, resuming = true, prefix = op.reflogPrefix
            ) else replayRebase(
                op.rebaseBranchId, op.rebaseOriginalHeadId ?: return, op.rebaseOriginalIds, op.rebaseNext, op.rebaseLane,
                op.rebaseUpstreamIds, resuming = true, prefix = op.reflogPrefix
            )
        }
    }

    /**
     * Drops the pending operation. A merge leaves the graph as it was; a rebase restores branch and HEAD
     * (refs only: the replayed copies become lost commits, the layout is not rolled back).
     */
    fun abortPending() {
        val op = pending ?: return
        clearPending()
        if (op.kind != PendingKind.REBASE) return
        val copyCommit = head.commit
        if (op.rebaseBranchId == null) {
            // Detached HEAD: put it back on the commit it started from.
            val original = findCommitFor(op.rebaseOriginalHeadId ?: return) ?: return
            moveBranch(head, copyCommit, original)
            logHead(ReflogMessages.rebaseAbort(op.reflogPrefix, null, original.id))
            copyCommit.repositionBranches(layer)
            original.repositionBranches(layer)
            calculateLostCommits()
            showLostCommits(showLostCommits)
            return
        }
        val branch = findBranch(op.rebaseBranchId) ?: return
        copyCommit.removeBranch(head)
        head.targetBranch = branch
        branch.checkedOut(head)
        head.attachToBranch(branch, layer)
        logHead(ReflogMessages.rebaseAbort(op.reflogPrefix, branch.id))
        copyCommit.repositionBranches(layer)
        branch.commit.repositionBranches(layer)
        calculateLostCommits()
        showLostCommits(showLostCommits)
    }

    /**
     * Replays [originalIds] from [from] on the detached HEAD. Stops with a REBASE [pending] operation at a
     * marked commit while the upstream side has marked commits; [resuming] replays the stopped commit anyway.
     */
    private fun replayRebase(
        branchId: String?, originalHeadId: String, originalIds: List<String>, from: Int, lane: Int,
        upstreamIds: List<String>, resuming: Boolean, prefix: String
    ) {
        val originals = originalIds.mapNotNull { findCommitFor(it) }
        var i = from
        while (i < originals.size) {
            val orig = originals[i]
            if (orig.conflicting && upstreamIds.isNotEmpty() && !(resuming && i == from)) {
                startPending(
                    PendingOperation(
                        PendingKind.REBASE,
                        "REBASING ${i + 1}/${originals.size} - CONFLICT",
                        "CONFLICT while replaying ${orig.id}. Continue or Abort.",
                        listOf(orig.id) + upstreamIds,
                        rebaseBranchId = branchId,
                        rebaseOriginalHeadId = originalHeadId,
                        rebaseOriginalIds = originalIds,
                        rebaseNext = i,
                        rebaseLane = lane,
                        rebaseUpstreamIds = upstreamIds,
                        reflogPrefix = prefix
                    )
                )
                return
            }
            head.swimlane = lane
            addCommit(
                newCommitId = "${orig.id}*",
                commitColor = orig.commitColor,
                conflicting = orig.conflicting,
                parentCommit = head.commit,
                swimlane = lane,
                linePosition = globalCommitNumber++,
                reflogMessage = ReflogMessages.rebasePick(prefix, "${orig.id}*")
            )
            i++
        }
        finishRebase(branchId, originals.first(), lane, prefix)
    }

    /** Moves the rebased branch to the last replayed copy and re-attaches HEAD to it (detached HEAD just stays on the new tip). */
    private fun finishRebase(branchId: String?, firstOriginal: Commit, lane: Int, prefix: String) {
        if (branchId == null) {
            firstOriginal.rerender(layer)
            calculateLostCommits()
            showLostCommits(showLostCommits)
            return
        }
        val branch = findBranch(branchId) ?: return
        val newTip = head.commit
        val originalTip = branch.commit
        branch.swimlane = lane
        newTip.removeBranch(head)
        head.targetBranch = branch
        branch.checkedOut(head)
        moveBranch(branch, originalTip, newTip)
        logHead(ReflogMessages.rebaseFinish(prefix, branchId))
        originalTip.repositionBranches(layer)
        newTip.repositionBranches(layer)
        firstOriginal.rerender(layer)
        calculateLostCommits()
        showLostCommits(showLostCommits)
    }

    /** Why `rebase -i HEAD~n` cannot start (null if it can): too few commits, or a merge commit in the range. */
    fun interactiveRebaseProblem(n: Int): String? {
        if (n < 1) return "Unable to rebase: the number of commits must be at least 1."
        var c: Commit? = head.commit
        for (i in 0 until n) {
            val cur = c ?: return "Unable to rebase: HEAD~$n does not exist (only $i commits in the history)."
            if (cur.mergedCommit != null) return "Unable to rebase: ${cur.id} is a merge commit; interactive rebase cannot replay merge commits."
            c = cur.parent
        }
        if (c == null) return "Unable to rebase: HEAD~$n does not exist (there is no commit below the oldest of the $n commits)."
        return null
    }

    /** HEAD~n..HEAD, oldest first (Git's todo order). */
    fun interactiveRebaseRange(n: Int): List<Commit> {
        val range = mutableListOf<Commit>()
        var c: Commit? = head.commit
        for (i in 0 until n) {
            val cur = c ?: break
            range.add(cur)
            c = cur.parent
        }
        return range.reversed()
    }

    /**
     * `rebase -i HEAD~n` for the current branch or detached HEAD; [plan] lists all n commits of HEAD~n..HEAD
     * in the user's chosen order. Returns false when the plan is invalid or changes nothing. A reordering of two
     * marked commits leaves a REBASE [pending] operation (check [pending] after the call).
     */
    fun interactiveRebase(plan: List<RebasePlanEntry>): Boolean {
        if (interactiveRebaseProblem(plan.size) != null || RebasePlan.problem(plan) != null) return false
        val range = interactiveRebaseRange(plan.size)
        val order = range.map { it.id }
        if (plan.map { it.commitId }.sorted() != order.sorted()) return false
        val kept = RebasePlan.keptPrefix(plan, order)
        if (kept == plan.size) return false
        val originalTip = head.commit
        val base = if (kept > 0) range[kept - 1] else range[0].parent ?: return false
        val groups = RebasePlan.groups(plan, kept)
        if (groups.isEmpty()) {
            moveBranch(currentBranch(), originalTip, base)
            logRebaseFinish("rebase -i")
            originalTip.repositionBranches(layer)
            base.repositionBranches(layer)
            calculateLostCommits()
            showLostCommits(showLostCommits)
            layer.batchDraw()
            return true
        }
        // Copies get their own lane right of the original tip, so the originals stay visible next to them.
        val lane = originalTip.swimlane + 1
        shiftCommitsToTheRight(lane)
        val branchId = if (head.isDetached) null else currentBranch().id
        head.targetBranch?.headRemoved()
        head.targetBranch = null
        head.swimlane = -1
        moveBranch(head, head.commit, base)
        head.attachToCommit(base, layer)
        originalTip.repositionBranches(layer)
        replayInteractive(branchId, originalTip.id, groups, 0, lane, order, resuming = false, prefix = "rebase -i")
        layer.batchDraw()
        return true
    }

    /** Replays [groups] from [from] on the detached HEAD, stopping at a reordered marked commit unless [resuming] it. */
    private fun replayInteractive(
        branchId: String?, originalTipId: String, groups: List<List<String>>, from: Int, lane: Int,
        order: List<String>, resuming: Boolean, prefix: String
    ) {
        val marked = commits.filter { it.conflicting }.map { it.id }.toSet()
        var i = from
        while (i < groups.size) {
            val conflict = if (resuming && i == from) null else RebasePlan.conflictAt(groups, i, order, marked)
            if (conflict != null) {
                startPending(
                    PendingOperation(
                        PendingKind.REBASE,
                        "REBASING ${i + 1}/${groups.size} - CONFLICT",
                        "CONFLICT while replaying ${conflict.first}. Continue or Abort.",
                        listOf(conflict.first, conflict.second),
                        rebaseBranchId = branchId,
                        rebaseOriginalHeadId = originalTipId,
                        rebaseOriginalIds = groups.flatten(),
                        rebaseNext = i,
                        rebaseLane = lane,
                        rebaseGroups = groups,
                        rebaseOrder = order,
                        reflogPrefix = prefix
                    )
                )
                return
            }
            val members = groups[i].mapNotNull { findCommitFor(it) }
            head.swimlane = lane
            addCommit(
                newCommitId = RebasePlan.copyId(groups[i], order),
                commitColor = members.first().commitColor,
                conflicting = members.any { it.conflicting },
                parentCommit = head.commit,
                swimlane = lane,
                linePosition = globalCommitNumber++,
                reflogMessage = ReflogMessages.rebasePick(prefix, RebasePlan.copyId(groups[i], order))
            )
            i++
        }
        finishRebase(branchId, findCommitFor(groups.first().first()) ?: return, lane, prefix)
    }

    companion object {
        /** Called when an operation is attempted on a repo with a [pending] conflict; set once by the app. */
        var onPendingRefused: (() -> Unit)? = null

        /** Called with a message when a checkout is refused (e.g. DWIM branch name clash). */
        var onCheckoutRefused: ((String) -> Unit)? = null

        /** Wraps a user action that starts inside the graph (canvas double-click) so the app can record it for Undo (ADR 0010). */
        var undoableAction: (String, () -> Unit) -> Unit = { _, action -> action() }
    }

    fun rebase(targetBranchName: String, reflogPrefix: String = "rebase"): Boolean {
        // Target may also be a tracking ref (origin/<name>), used by pull --rebase; not listed in dropdowns.
        val targetBranch: AbstractBranch? = findBranch(targetBranchName) ?: remoteBranches.find { it.id == targetBranchName }
        return if (targetBranch != null) {
            val commonBaseCommit = calculateCommonBaseCommit(targetBranch)
            if (commonBaseCommit == targetBranch.commit) {
                return false
            }
            if (commonBaseCommit == currentBranch().commit) {
                moveBranch(currentBranch(), currentBranch().commit, targetBranch.commit)
                logRebaseFinish(reflogPrefix)
                return true
            }
            val newSwimlaneForRebasedBranch = targetBranch.swimlane
            val upstreamIds = ancestorIds(targetBranch.commit)
            val ownIds = ancestorIds(currentBranch().commit)
            val markedUpstream = commits.filter { it.conflicting && it.id in upstreamIds && it.id !in ownIds }.map { it.id }
            shiftCommitsToTheRight(targetBranch.swimlane)

            val commitsToBeRebased = ArrayList<Commit>()
            var commit: Commit? = currentBranch().commit
            do {
                if (commit != null) {
                    commitsToBeRebased.add(commit)
                    commit = commit.parent
                }
            } while (commit != commonBaseCommit)

            if (markedUpstream.isNotEmpty() && commitsToBeRebased.any { it.conflicting }) {
                // Step-wise replay on a detached HEAD: the branch label stays on the original tip until the end.
                commitsToBeRebased.reverse()
                val originalHeadCommit = head.commit
                val rebasedBranchId = if (head.isDetached) null else currentBranch().id
                head.targetBranch?.headRemoved()
                head.targetBranch = null
                head.swimlane = -1
                moveBranch(head, head.commit, targetBranch.commit)
                head.attachToCommit(targetBranch.commit, layer)
                originalHeadCommit.repositionBranches(layer)
                replayRebase(
                    rebasedBranchId, originalHeadCommit.id, commitsToBeRebased.map { it.id },
                    0, newSwimlaneForRebasedBranch, markedUpstream, resuming = false, prefix = reflogPrefix
                )
                layer.batchDraw()
                return true
            }
            currentBranch().swimlane = newSwimlaneForRebasedBranch

            moveBranch(currentBranch(), currentBranch().commit, targetBranch.commit)
            commitsToBeRebased.reverse()
            commitsToBeRebased.forEach {
                addCommit(
                    newCommitId = "${it.id}*",
                    commitColor = it.commitColor,
                    conflicting = it.conflicting,
                    parentCommit = head.commit,
                    swimlane = newSwimlaneForRebasedBranch,
                    linePosition = globalCommitNumber++,
                    reflogMessage = ReflogMessages.rebasePick(reflogPrefix, "${it.id}*")
                )
            }
            logRebaseFinish(reflogPrefix)
            commitsToBeRebased.first().rerender(layer)
            calculateLostCommits()
            layer.batchDraw()
            true
        } else {
            false
        }
    }

    private fun calculateCommonBaseCommit(targetBranch: AbstractBranch): Commit? {
        val targetBranchHistory = HashSet<Commit>()
        fun addParentToBranchHistory(commit: Commit) {
            if (commit.parent != null) {
                targetBranchHistory.add(commit.parent)
                addParentToBranchHistory(commit.parent)
            }
        }
        targetBranchHistory.add(targetBranch.commit)
        addParentToBranchHistory(targetBranch.commit)

        fun findCommonBaseCommitInCurrentBranchHistory(startCommit: Commit): Commit? {
            if (targetBranchHistory.contains(startCommit)) {
                return startCommit
            } else if (startCommit.parent != null) {
                return findCommonBaseCommitInCurrentBranchHistory(startCommit.parent)
            } else {
                return null
            }
        }

        return findCommonBaseCommitInCurrentBranchHistory(currentBranch().commit)
    }

    private fun calculateLostCommits() {
        val wasLost = commits.filter { it.isLostInReflog }
        recalculateLostCommits()
        // A hidden lost commit that became reachable again (e.g. rescued from the reflog) must reappear.
        if (!showLostCommits) wasLost.filter { !it.isLostInReflog }.forEach { it.show(true, layer) }
    }

    private fun recalculateLostCommits() {
        fun traverseHistory(commit: Commit?, callback: (Commit) -> Unit) {
            if (commit == null) {
                return
            }
            callback(commit)
            if (commit.parent != null) {
                traverseHistory(commit.parent, callback)
            }
            if (commit.mergedCommit != null) {
                traverseHistory(commit.mergedCommit, callback)
            }
        }

        commits.forEach {
            it.commitCircle.isLostInReflog = true
        }
        val resetLostInReflog: (Commit) -> Unit = { it.isLostInReflog = false }

        branches.forEach {
            traverseHistory(it.commit, resetLostInReflog)
        }
        tags.forEach {
            traverseHistory(it.commit, resetLostInReflog)
        }
        remoteBranches.forEach {
            traverseHistory(it.commit, resetLostInReflog)
        }
        traverseHistory(head.commit, resetLostInReflog)
    }

    // Detached HEAD commits get the uppercase prefix H; branch short codes are always lowercase (ADR 0007).
    private fun calcCommitId(branch: AbstractBranch) =
        "${(branch as? Branch)?.shortCode ?: "H"}${idAllocator.next()}"
    override fun toString(): String = commits.reversed().joinToString("\n")

    /**
     * Removes commits that are unreachable from every ref and HEAD and that no reflog entry reaches either.
     * Lost commits the reflog still refers to stay on the canvas (drawn as lost); their ids are returned.
     */
    fun runGarbageCollection(): List<String> {
        val parents = commits.associate { c -> c.id to listOfNotNull(c.parent?.id, c.mergedCommit?.id) }
        val keep = Reflog.reachableFrom(parents, Reflog.referencedCommitIds(reflog))
        val doomed = commits.filter { it.commitCircle.isLostInReflog && it.id !in keep }
        doomed.forEach {
            if (it.parent?.childCommit == it) {
                it.parent.childCommit = null
            }
            it.removeFrom(layer)
        }
        commits.removeAll(doomed.toSet())
        realignCommits()
        layer.batchDraw()
        return commits.filter { it.commitCircle.isLostInReflog }.map { it.id }
    }

    /** `git reflog expire --expire=now --all`: keeps one `HEAD@{0}` entry for the current HEAD commit, so a later gc can remove lost commits. */
    fun expireReflog() {
        reflog = Reflog.expire(reflog, head.commit.id)
    }

    private fun realignCommits() {
        commits.forEach {
            if (it.parent?.swimlane == it.childCommit?.swimlane) {
                it.swimlane = it.parent?.swimlane ?: it.childCommit?.swimlane ?: 0
                it.rerender(layer)
            }
        }
        // rerender() replaces the circles, so every ref label (branches, origin/*, tags, detached HEAD) must follow.
        commits.forEach { it.repositionBranches(layer) }
    }

    fun doesTagExist(tagName: String) = tags.map { it.id }.contains(tagName)
    fun deleteTag(tagName: String) = deleteRef(tagName, tags)
    fun deleteBranch(branchName: String) = deleteRef(branchName, branches)

    /** Refusal text for deleting [branchName] (the default branch cannot be deleted); null when allowed. */
    fun deleteBranchProblem(branchName: String): String? = DefaultBranch.deleteProblem(branchName, defaultBranch)

    fun isBranchCheckedOut(branchName: String): Boolean = findBranch(branchName)?.isCheckedOut() ?: false

    /** Returns why [branchName] cannot be used as a new branch name (Git ref-name rules, ADR 0007), or null if it is fine. */
    fun branchNameProblem(branchName: String): String? {
        if (branchName.isEmpty()) return "The branch name must not be empty."
        if (branchName == "HEAD") return "'HEAD' is reserved and cannot be used as a branch name."
        if (branches.any { it.id == branchName }) return "A branch named '$branchName' already exists."
        if (branchName.any { it.isWhitespace() || it.code < 32 || it.code == 127 }) {
            return "A branch name must not contain whitespace or control characters."
        }
        if (".." in branchName) return "A branch name must not contain '..'."
        branchName.firstOrNull { it in "~^:?*[\\" }?.let { return "A branch name must not contain '$it'." }
        if ("@{" in branchName) return "A branch name must not contain '@{'."
        if (branchName == "@") return "'@' cannot be used as a branch name."
        if (branchName.startsWith("-")) return "A branch name must not start with '-'."
        if (branchName.startsWith("/") || branchName.endsWith("/") || "//" in branchName) {
            return "A branch name must not start or end with '/' or contain '//'."
        }
        if (branchName.endsWith(".")) return "A branch name must not end with '.'."
        val segments = branchName.split('/')
        if (segments.any { it.startsWith(".") }) return "No part of a branch name may start with '.'."
        if (segments.any { it.endsWith(".lock") }) return "No part of a branch name may end with '.lock'."
        localBranches().forEach {
            if (branchName.startsWith(it.id + "/")) {
                return "Branch '${it.id}' already exists, so '$branchName' cannot be created (Git cannot store both)."
            }
            if (it.id.startsWith("$branchName/")) {
                return "Branch '${it.id}' already exists, so '$branchName' cannot be created (Git cannot store both)."
            }
        }
        return null
    }

    /** Returns why [code] cannot be used as a short code of a new branch (ADR 0007), or null if it is fine. */
    fun shortCodeProblem(code: String): String? {
        if (code.length !in 1..2) return "A short code must have 1 or 2 characters."
        if (!code.all { it in 'a'..'z' || it in '0'..'9' }) {
            return "A short code may only contain the characters a-z and 0-9."
        }
        localBranches().firstOrNull { it.shortCode == code }?.let {
            return "The short code '$code' is already used by branch '${it.id}'."
        }
        return null
    }

    private fun localBranches(): List<Branch> = branches.filterIsInstance<Branch>()

    /** Derives a repo-unique short code from a branch name (ADR 0007). */
    private fun deriveShortCode(name: String, taken: Set<String> = localBranches().map { it.shortCode }.toSet()): String {
        val segments = name.split('/')
        val last = segments.last().lowercase().filter { it in 'a'..'z' || it in '0'..'9' }.ifEmpty { "x" }
        val first = segments.first().lowercase().filter { it in 'a'..'z' || it in '0'..'9' }
        val candidates = buildList {
            add(last.take(1))
            if (segments.size > 1 && first.isNotEmpty()) add(first.take(1) + last.take(1))
            if (last.length >= 2) add(last.take(2))
            ('0'..'9').forEach { add(last.take(1) + it) }
            ('a'..'z').forEach { c -> add(last.take(1) + c) }
            ('a'..'z').forEach { a -> ('a'..'z').forEach { b -> add("$a$b") } }
        }
        return candidates.firstOrNull { it !in taken } ?: last.take(1)
    }

    private fun deleteRef(refName: String, refList: MutableList<AbstractBranch>) {
        val targetRef = refList.find { it.id == refName }
        if (targetRef != null) {
            refList.remove(targetRef)
            refList.sortBy { it.id }
            targetRef.commit.removeBranch(targetRef)
            targetRef.commit.repositionBranches(layer)
            targetRef.removeFrom(layer)
        }
        calculateLostCommits()
    }

    private fun findBranch(branchName: String): AbstractBranch? = branches.find { it.id == branchName }

    private fun findTag(tagName: String): AbstractBranch? = tags.find { it.id == tagName }

    /** Whether lost commits are currently shown; carried over when the graph is rebuilt at a new position. */
    val lostCommitsShown: Boolean get() = showLostCommits

    fun showLostCommits(doShowLostCommits: Boolean) {
        showLostCommits = doShowLostCommits
        commits.forEach {
            if (it.isLostInReflog) {
                it.show(doShowLostCommits, layer)
            }
        }
        // A ring on a lost commit must follow its visibility (no stale ring, no missing ring).
        if (highlightedId != null) highlightCommit(highlightedId)
        layer.batchDraw()
    }

    /** Commit behind `HEAD@{index}`, or null if the entry or its commit does not exist. */
    private fun reflogCommit(index: Int): Commit? = Reflog.commitIdOf(reflog, index)?.let { findCommitFor(it) }

    /** Whether `HEAD@{index}` resolves to a commit that exists in this repo. */
    fun reflogEntryExists(index: Int): Boolean = reflogCommit(index) != null

    /** `git branch <name> HEAD@{index}`: new branch label at the entry's commit; HEAD stays. Returns a refusal or null. */
    fun createBranchAtReflogEntry(index: Int, name: String, shortCode: String): String? {
        val commit = reflogCommit(index) ?: return "reflog entry ${Reflog.label(index)} does not exist"
        createBranchAt(name, commit, BranchColors.nextColor(), shortCode)
        return null
    }

    /** `git checkout HEAD@{index}`: detached HEAD on the entry's commit. Returns a refusal or null. */
    fun checkoutReflogEntry(index: Int, doShowLostCommits: Boolean): String? {
        val commit = reflogCommit(index) ?: return "reflog entry ${Reflog.label(index)} does not exist"
        return checkout(commit.id, doShowLostCommits, asCommit = true)
    }

    /** `git reset --hard HEAD@{index}`: moves the current branch (or detached HEAD) to the entry's commit. */
    fun resetToReflogEntry(index: Int): String? {
        val commit = reflogCommit(index) ?: return "reflog entry ${Reflog.label(index)} does not exist"
        resetBranch(commit.id, Reflog.label(index))
        return null
    }

    fun resetBranch(targetCommitId: String, reflogTarget: String = targetCommitId) {
        val targetCommit = findCommitFor(targetCommitId)
        if (targetCommit != null) {
            val moved = targetCommit != head.commit
            moveBranch(currentBranch(), currentBranch().commit, targetCommit)
            if (moved) logHead(ReflogMessages.reset(reflogTarget))
            calculateLostCommits()
            layer.batchDraw()
        }
    }

    /**
     * Clears all commits, branches, and tags from this repo and re-initializes
     * to the initial state. The region border is preserved.
     */
    fun clearGraph() {
        wasCleared = true
        commits.forEach { it.removeFrom(layer) }
        commits.clear()
        branches.forEach { it.removeFrom(layer) }
        branches.clear()
        tags.forEach { it.removeFrom(layer) }
        tags.clear()
        remoteBranches.forEach { it.removeFrom(layer) }
        remoteBranches.clear()
        globalCommitNumber = 0
        globalSwimlaneCounter = 0
        head = Head(Commit("", 0, 0, config = config))
        defaultBranch = DefaultBranch.INITIAL
        initGraph()
        layer.batchDraw()
    }

    /**
     * Builds the snapshot a clone of this repo starts from (ADR 0005): all non-lost commits 1:1,
     * tags, an origin/<name> label per local branch and one local branch (the current one, or
     * main/first branch when HEAD is detached) checked out and tracking its origin counterpart.
     */
    fun buildCloneSnapshot(cloneName: String, cloneXOffset: Int): RepoSnapshot {
        val source = getSnapshot()
        val keptCommits = source.commits.filter { !it.isLostInReflog }
        val keptIds = keptCommits.map { it.id }.toSet()
        val localBranches = source.branches.filter { it.targetCommitId in keptIds }
        val localBranch = localBranches.firstOrNull { it.id == defaultBranch }
            ?: localBranches.firstOrNull { it.id == DefaultBranch.INITIAL }
            ?: localBranches.firstOrNull()
        return RepoSnapshot(
            repoName = cloneName,
            xOffset = cloneXOffset,
            yOffset = source.yOffset,
            globalCommitNumber = source.globalCommitNumber,
            globalSwimlaneCounter = source.globalSwimlaneCounter,
            commits = keptCommits,
            branches = listOfNotNull(localBranch?.copy(upstream = "origin/${localBranch.id}")),
            tags = source.tags.filter { it.targetCommitId in keptIds },
            head = HeadSnapshot(targetBranchId = localBranch?.id, detachedCommitId = null),
            remoteBranches = localBranches.map { RemoteBranchSnapshot(it.id, it.targetCommitId) },
            defaultBranch = localBranch?.id,
            reflog = listOf(ReflogEntry(localBranch?.targetCommitId ?: keptCommits.firstOrNull()?.id ?: "", ReflogMessages.clone(repoName)))
        )
    }

    /** Returns a snapshot of the current state for URL encoding. */
    fun getSnapshot(): RepoSnapshot {
        val commitSnapshots = commits.map { commit ->
            CommitSnapshot(
                id = commit.id,
                linePosition = commit.linePosition,
                swimlane = commit.swimlane,
                parentId = commit.parent?.id,
                mergedParentId = commit.mergedCommit?.id,
                commitColor = commit.commitColor,
                isLostInReflog = commit.isLostInReflog,
                conflicting = commit.conflicting
            )
        }
        val branchSnapshots = branches
            .filter { it.id != "HEAD" }
            .map { branch ->
                BranchSnapshot(
                    id = branch.id,
                    swimlane = branch.swimlane,
                    targetCommitId = branch.commit.id,
                    commitColor = branch.commitColor,
                    upstream = (branch as? Branch)?.upstream,
                    shortCode = (branch as? Branch)?.shortCode
                )
            }
        val tagSnapshots = tags.map { tag ->
            TagSnapshot(id = tag.id, targetCommitId = tag.commit.id)
        }
        val remoteBranchSnapshots = remoteBranches.map { RemoteBranchSnapshot(it.name, it.commit.id) }
        val headSnapshot = HeadSnapshot(
            targetBranchId = if (head.isDetached) null else head.targetBranch?.id,
            detachedCommitId = if (head.isDetached) head.commit.id else null
        )
        return RepoSnapshot(
            repoName = repoName,
            xOffset = config.xOffset,
            yOffset = config.yOffset,
            globalCommitNumber = globalCommitNumber,
            globalSwimlaneCounter = globalSwimlaneCounter,
            commits = commitSnapshots,
            branches = branchSnapshots,
            tags = tagSnapshots,
            head = headSnapshot,
            remoteBranches = remoteBranchSnapshots,
            reflog = reflog,
            defaultBranch = defaultBranch
        )
    }

    /**
     * Restores the graph state from a snapshot. Must be called instead of initGraph().
     * Directly populates commits, branches, tags and head, then re-renders everything.
     */
    fun restoreFromSnapshot(snapshot: RepoSnapshot) {
        // Render the repo region border (same as initGraph() does)
        if (!initialized) {
            repoRegion.render(layer)
            initialized = true
        }

        // Restore counters (the shared commit ID allocator is re-seeded by the caller)
        globalCommitNumber = snapshot.globalCommitNumber
        globalSwimlaneCounter = snapshot.globalSwimlaneCounter
        reflog = snapshot.reflog

        // Rebuild commit objects in order (snapshot stores parents before children)
        val commitMap = mutableMapOf<String, Commit>()
        for (cs in snapshot.commits) {
            val parent = if (cs.parentId != null) commitMap[cs.parentId] else null
            val commit = Commit(
                id = cs.id,
                linePosition = cs.linePosition,
                swimlane = cs.swimlane,
                parent = parent,
                commitColor = cs.commitColor,
                config = config,
                conflicting = cs.conflicting
            )
            commit.isLostInReflog = cs.isLostInReflog
            // Wire childCommit on parent
            if (parent != null && parent.childCommit == null) {
                parent.childCommit = commit
            }
            commitMap[cs.id] = commit
            commits.add(commit)
        }
        // Second pass: wire mergedCommit references and parent lines
        for (cs in snapshot.commits) {
            if (cs.mergedParentId != null) {
                val commit = commitMap[cs.id]
                val mergedParent = commitMap[cs.mergedParentId]
                if (commit != null && mergedParent != null) {
                    commit.mergedCommit = mergedParent
                    if (mergedParent.childCommit == null) {
                        mergedParent.childCommit = commit
                    }
                }
            }
        }

        // Render commits (draws circles and parent lines)
        commits.forEach { commit ->
            commit.render(layer)
            commit.commitCircle.onDoubleClick(checkoutHandler(commit))
        }

        // Restore branches (non-HEAD)
        val usedShortCodes = snapshot.branches.mapNotNull { it.shortCode }.toMutableSet()
        for (bs in snapshot.branches) {
            val targetCommit = commitMap[bs.targetCommitId] ?: continue
            val shortCode = bs.shortCode ?: deriveShortCode(bs.id, usedShortCodes).also { usedShortCodes.add(it) }
            val branch = Branch(
                id = bs.id,
                swimlane = bs.swimlane,
                commit = targetCommit,
                commitColor = bs.commitColor,
                shortCode = shortCode
            )
            branch.upstream = bs.upstream
            branch.onDoubleClick(labelCheckoutHandler { bs.id })
            branches.add(branch)
            targetCommit.addBranch(branch)
            branch.render(layer)
            branch.getLabel().attachToCommit(targetCommit, layer)
        }
        branches.sortBy { it.id }

        // Restore tags
        for (ts in snapshot.tags) {
            val targetCommit = commitMap[ts.targetCommitId] ?: continue
            val tag = Tag(ts.id, targetCommit)
            tag.render(layer)
            tag.onDoubleClick(labelCheckoutHandler { ts.id })
            tags.add(tag)
        }
        tags.sortBy { it.id }

        // Restore remote-tracking labels
        for (rs in snapshot.remoteBranches) {
            val targetCommit = commitMap[rs.targetCommitId] ?: continue
            val remote = RemoteBranch(rs.name, targetCommit.swimlane, targetCommit, targetCommit.commitColor)
            remoteBranches.add(remote)
            remote.render(layer)
            remote.attachToCommit(targetCommit, layer)
            remote.onDoubleClick(labelCheckoutHandler { remote.id })
        }
        remoteBranches.sortBy { it.name }

        // Restore HEAD
        val headSnapshot = snapshot.head
        if (headSnapshot.targetBranchId != null) {
            // Attached HEAD
            val targetBranch = branches.find { it.id == headSnapshot.targetBranchId }
            if (targetBranch != null) {
                head = Head(targetBranch.commit, targetBranch)
                targetBranch.checkedOut(head)
                head.attachToBranch(targetBranch, layer)
            } else {
                // Fallback: detach to the first commit
                val fallbackCommit = commits.firstOrNull() ?: Commit("", 0, 0, config = config)
                head = Head(fallbackCommit)
                head.attachToCommit(fallbackCommit, layer)
            }
        } else if (headSnapshot.detachedCommitId != null) {
            // Detached HEAD
            val targetCommit = commitMap[headSnapshot.detachedCommitId]
            if (targetCommit != null) {
                head = Head(targetCommit)
                head.attachToCommit(targetCommit, layer)
            }
        }
        head.render(layer)
        branches.add(head)
        defaultBranch = DefaultBranch.resolve(
            snapshot.defaultBranch, localBranches().map { it.id }, head.targetBranch?.id
        ) ?: DefaultBranch.INITIAL

        updateRegionBounds()
        layer.batchDraw()
    }
}

/** Normalizes a user-typed branch or tag name: trims it and replaces each whitespace character with `_` (ADR 0007 amendment). */
fun normalizeRefNameInput(raw: String): String =
    raw.trim().map { if (it.isWhitespace()) '_' else it }.joinToString("")
