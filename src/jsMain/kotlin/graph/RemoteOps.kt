package graph

/** Cross-repo operations between two [GitGraph]s (ADR 0005). Ref movement stays in GitGraph; this only orchestrates. */
object RemoteOps {
    enum class Kind { SUCCESS, INFO, ERROR }

    class Result(val kind: Kind, val message: String)

    const val RESOLVE_FIRST = "Resolve the conflict first: Continue or Abort"

    /** Single availability check (reused by fetch): a remote is unavailable when missing or cleared. */
    fun isAvailable(remote: GitGraph?): Boolean = remote != null && !remote.wasCleared

    /** How a push treats a non-fast-forward update (ADR 0005, amended). The lease is checked only against the local tracking label. */
    enum class PushMode { NORMAL, FORCE, FORCE_WITH_LEASE }

    /**
     * Pushes [local]'s current branch to its upstream (or `origin/<same name>`) in [remote].
     * Non-fast-forward updates are rejected in NORMAL mode, overwrite the remote branch in FORCE mode,
     * and overwrite it in FORCE_WITH_LEASE mode only if the remote tip still equals the local `origin/<name>` label.
     */
    fun push(local: GitGraph, remote: GitGraph?, mode: PushMode = PushMode.NORMAL): Result {
        val command = "git push" + when (mode) {
            PushMode.NORMAL -> ""
            PushMode.FORCE -> " --force"
            PushMode.FORCE_WITH_LEASE -> " --force-with-lease"
        }
        return logged(command, local, remote) { doPush(local, remote, mode) }
    }

    /** Runs one remote action and writes its single action log line; ERROR results are refusals unless they stopped on a conflict. */
    private fun logged(command: String, local: GitGraph, remote: GitGraph?, action: () -> Result): Result {
        val before = local.logState()
        val remoteBefore = remote?.logState()
        val result = action()
        val changes = listOfNotNull(
            ActionLog.diff(before, local.logState()).ifEmpty { null },
            if (remote != null && remoteBefore != null) {
                ActionLog.diff(remoteBefore, remote.logState()).ifEmpty { null }?.let { "${remote.repoName}: $it" }
            } else null
        )
        // A stop on a conflict is already described by the diff's pending entry.
        val text = (if (local.pending != null) changes else listOf(result.message) + changes).joinToString("; ")
        if (result.kind == Kind.ERROR && local.pending == null) ActionLog.refused(local.repoName, command, text)
        else ActionLog.ok(local.repoName, command, text)
        return result
    }

    private fun doPush(local: GitGraph, remote: GitGraph?, mode: PushMode): Result {
        if (local.pending != null || remote?.pending != null) return Result(Kind.ERROR, RESOLVE_FIRST)
        if (remote == null || !isAvailable(remote)) return Result(Kind.ERROR, "remote not available")
        val status = local.upstreamStatus()
        if (status.detached) return Result(Kind.ERROR, "Cannot push: HEAD is detached")
        val branchName = status.branchName ?: return Result(Kind.ERROR, "Cannot push: no branch checked out")
        val targetName = local.branchUpstream(branchName)?.removePrefix("origin/") ?: branchName
        val localTip = local.branchTip(branchName) ?: return Result(Kind.ERROR, "Cannot push: no branch checked out")
        val remoteTip = remote.branchTip(targetName)

        val forced = remoteTip != null && remoteTip.id != localTip.id && remoteTip.id !in local.ancestorIds(localTip)
        if (forced) {
            val leaseTip = local.getRemoteBranches().find { it.name == targetName }?.commit?.id
            when {
                mode == PushMode.NORMAL -> {
                    remote.flashAlert()
                    return Result(Kind.ERROR, "rejected: non-fast-forward - fetch first")
                }
                mode == PushMode.FORCE_WITH_LEASE && leaseTip != remoteTip?.id -> {
                    remote.flashAlert()
                    return Result(Kind.ERROR, "rejected: stale info - origin/$targetName moved since your last fetch")
                }
            }
        }

        val upToDate = remoteTip != null && remoteTip.id == localTip.id
        if (!upToDate) {
            val missing = local.describeMissingCommits(localTip) { remote.doesCommitExist(it) }
            remote.receiveCommits(missing, remoteTip?.swimlane)
            val newTip = remote.findCommitFor(localTip.id) ?: return Result(Kind.ERROR, "push failed")
            if (remoteTip != null) {
                remote.moveBranchTo(targetName, newTip)
            } else {
                remote.createBranchAt(targetName, newTip, local.branchColor(branchName))
            }
        }
        // Local bookkeeping: tracking label and upstream (push -u behaviour for a branch without upstream).
        val label = local.getRemoteBranches().find { it.name == targetName }
        if (label == null || label.commit.id != localTip.id) local.setRemoteBranch(targetName, localTip)
        if (local.branchUpstream(branchName) == null) local.setBranchUpstream(branchName, "origin/$targetName")
        return if (upToDate) Result(Kind.INFO, "Everything up-to-date")
        else if (forced) Result(Kind.SUCCESS, "Force-pushed $branchName -> origin/$targetName (forced update)")
        else Result(Kind.SUCCESS, "Pushed $branchName -> origin/$targetName")
    }

    /** Updates all tracking labels (origin/...) of [local] from [remote]; local branches and HEAD are untouched. */
    fun fetch(local: GitGraph, remote: GitGraph?): Result =
        logged("git fetch", local, remote) { doFetch(local, remote) }

    private fun doFetch(local: GitGraph, remote: GitGraph?): Result {
        if (local.pending != null) return Result(Kind.ERROR, RESOLVE_FIRST)
        if (remote == null || !isAvailable(remote)) return Result(Kind.ERROR, "remote not available")
        val changes = mutableListOf<String>()
        val remoteBranches = remote.getBranches().filterIsInstance<Branch>()
        for (rb in remoteBranches) {
            val label = local.getRemoteBranches().find { it.name == rb.id }
            if (label != null && label.commit.id == rb.commit.id) continue
            val missing = remote.describeMissingCommits(rb.commit) { local.doesCommitExist(it) }
            local.receiveCommits(missing, label?.swimlane)
            val tip = local.findCommitFor(rb.commit.id) ?: return Result(Kind.ERROR, "fetch failed")
            local.setRemoteBranch(rb.id, tip)
            val forcedUpdate = label != null && label.commit.id !in remote.ancestorIds(rb.commit)
            changes.add(
                when {
                    label == null -> "new branch origin/${rb.id}"
                    forcedUpdate -> "forced update origin/${rb.id}"
                    else -> "updated origin/${rb.id}"
                }
            )
        }
        val names = remoteBranches.map { it.id }.toSet()
        for (label in local.getRemoteBranches().toList()) {
            if (label.name !in names) {
                local.removeRemoteBranch(label.name)
                changes.add("deleted origin/${label.name}")
            }
        }
        return if (changes.isEmpty()) Result(Kind.INFO, "Already up to date")
        else Result(Kind.SUCCESS, "Fetched: " + changes.joinToString(", "))
    }

    /** Pull = fetch, then merge the upstream tracking ref into the current branch (fast-forward when possible). */
    fun pull(local: GitGraph, remote: GitGraph?, rebase: Boolean = false): Result =
        logged(if (rebase) "git pull --rebase" else "git pull", local, remote) { doPull(local, remote, rebase) }

    private fun doPull(local: GitGraph, remote: GitGraph?, rebase: Boolean): Result {
        if (local.pending != null) return Result(Kind.ERROR, RESOLVE_FIRST)
        if (remote == null || !isAvailable(remote)) return Result(Kind.ERROR, "remote not available")
        val status = local.upstreamStatus()
        if (status.detached) return Result(Kind.ERROR, "Cannot pull: HEAD is detached")
        val branchName = status.branchName ?: return Result(Kind.ERROR, "Cannot pull: no branch checked out")
        if (local.branchUpstream(branchName) == null) {
            return Result(Kind.ERROR, "Cannot pull: $branchName has no upstream branch")
        }
        val fetched = doFetch(local, remote)
        if (fetched.kind == Kind.ERROR) return fetched
        val upstream = local.upstreamStatus().upstream
            ?: return Result(Kind.ERROR, "Cannot pull: upstream of $branchName no longer exists on the remote")
        val localTip = local.branchTip(branchName) ?: return Result(Kind.ERROR, "Cannot pull: no branch checked out")
        val upstreamTip = local.getRemoteBranches().first { it.id == upstream }.commit
        val prefix = if (fetched.kind == Kind.SUCCESS) fetched.message + "; " else ""
        if (upstreamTip.id in local.ancestorIds(localTip)) {
            return if (prefix.isEmpty()) Result(Kind.INFO, "Already up to date") else Result(Kind.SUCCESS, prefix + "Already up to date")
        }
        val fastForward = localTip.id in local.ancestorIds(upstreamTip)
        if (rebase) {
            local.rebase(upstream, "pull --rebase")
            if (local.pending != null) {
                return Result(Kind.ERROR, prefix + (local.pending?.message ?: "CONFLICT: Continue or Abort"))
            }
            return Result(Kind.SUCCESS, prefix + if (fastForward) "Fast-forward" else "Rebased")
        }
        local.merge(false, upstream, reflogPrefix = "pull")
        if (local.pending != null) {
            return Result(Kind.ERROR, prefix + (local.pending?.message ?: "CONFLICT: Continue or Abort"))
        }
        return Result(Kind.SUCCESS, prefix + if (fastForward) "Fast-forward" else "Merge made")
    }
}
