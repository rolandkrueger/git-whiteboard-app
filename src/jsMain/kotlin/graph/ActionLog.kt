package graph

/**
 * Console action log: one line per user action, `[<repo>] <command> -> <result>`.
 * Successes use console.log, refusals console.warn. Call it from the command layer only, never from graph primitives.
 */
object ActionLog {
    /** Comparable picture of a repo, used to describe what an action changed. */
    class State(
        val commitIds: List<String>,
        val lostIds: Set<String>,
        val conflictingIds: Set<String>,
        val branches: Map<String, String>,
        val tags: Map<String, String>,
        val remoteBranches: Map<String, String>,
        val headBranch: String?,
        val headCommit: String,
        val pendingKind: PendingKind?
    )

    private fun line(repo: String?, command: String, result: String): String =
        (if (repo != null) "[$repo] " else "") + "$command -> $result"

    fun ok(repo: String?, command: String, result: String) {
        console.log(line(repo, command, result))
    }

    fun refused(repo: String?, command: String, reason: String) {
        console.warn(line(repo, command, reason))
    }

    /** Runs [action] on [g] and logs [command] with a description of the graph change (plus an optional [note]). */
    fun <T> record(g: GitGraph, command: String, note: () -> String? = { null }, action: () -> T): T {
        val repo = g.repoName
        val before = g.logState()
        val value = action()
        val parts = listOfNotNull(diff(before, g.logState()).ifEmpty { null }, note())
        ok(repo, command, if (parts.isEmpty()) "no change" else parts.joinToString("; "))
        return value
    }

    /** Like [record] for actions that return false when there was nothing to do: that is logged as a refusal. */
    fun recordOrRefuse(g: GitGraph, command: String, refusal: String, action: () -> Boolean): Boolean {
        val before = g.logState()
        val done = action()
        if (done) ok(g.repoName, command, diff(before, g.logState()).ifEmpty { "no change" }) else refused(g.repoName, command, refusal)
        return done
    }

    /** What changed between two states; empty when nothing did. */
    fun diff(before: State, after: State): String {
        val parts = mutableListOf<String>()
        val newIds = after.commitIds.filter { it !in before.commitIds }
        if (newIds.isNotEmpty()) parts.add("new commit${if (newIds.size > 1) "s" else ""} ${newIds.joinToString(", ")}")
        val removed = before.commitIds.filter { it !in after.commitIds }
        if (removed.isNotEmpty()) parts.add("removed ${removed.joinToString(", ")}")
        refChanges("branch", before.branches, after.branches, parts, "")
        refChanges("tag", before.tags, after.tags, parts, "")
        refChanges("tracking ref", before.remoteBranches, after.remoteBranches, parts, "origin/")
        val headMoved = before.headBranch != after.headBranch ||
            (after.headBranch == null && before.headCommit != after.headCommit)
        if (headMoved) {
            parts.add(if (after.headBranch != null) "HEAD on ${after.headBranch}" else "HEAD detached at ${after.headCommit}")
        }
        val nowLost = after.lostIds.filter { it !in before.lostIds }
        if (nowLost.isNotEmpty()) parts.add("lost: ${nowLost.joinToString(", ")}")
        val marked = after.conflictingIds - before.conflictingIds
        if (marked.isNotEmpty()) parts.add("marked conflicting: ${marked.joinToString(", ")}")
        val unmarked = (before.conflictingIds - after.conflictingIds).filter { it in after.commitIds }
        if (unmarked.isNotEmpty()) parts.add("marker removed: ${unmarked.joinToString(", ")}")
        if (before.pendingKind == null && after.pendingKind != null) {
            parts.add("CONFLICT, ${after.pendingKind.name.lowercase()} pending (Continue / Abort)")
        }
        return parts.joinToString("; ")
    }

    private fun refChanges(kind: String, before: Map<String, String>, after: Map<String, String>, parts: MutableList<String>, prefix: String) {
        for ((name, tip) in after) {
            when {
                name !in before -> parts.add("$kind $prefix$name created at $tip")
                before[name] != tip -> parts.add("$prefix$name at $tip")
            }
        }
        for (name in before.keys) if (name !in after) parts.add("$kind $prefix$name deleted")
    }
}
