package reflog

/** One HEAD move: the commit HEAD pointed at afterwards and a short Git-style message. */
data class ReflogEntry(val commitId: String, val message: String)

/** Pure operations on a HEAD reflog; the list is ordered newest first, so index n is `HEAD@{n}`. */
object Reflog {
    fun record(entries: List<ReflogEntry>, commitId: String, message: String): List<ReflogEntry> =
        listOf(ReflogEntry(commitId, message)) + entries

    fun label(index: Int): String = "HEAD@{$index}"

    fun line(index: Int, entry: ReflogEntry): String = "${label(index)}  ${entry.commitId}  ${entry.message}"

    fun commitIdOf(entries: List<ReflogEntry>, index: Int): String? = entries.getOrNull(index)?.commitId

    /** Commits the reflog still refers to (basis for "reachable from the reflog"). */
    fun referencedCommitIds(entries: List<ReflogEntry>): Set<String> = entries.map { it.commitId }.toSet()

    /**
     * `git reflog expire --expire=now --all`: exactly one entry survives and it names [headCommitId].
     * HEAD@{0} is kept when it already does; otherwise (an unlogged HEAD move such as a push into a
     * checked-out branch, or an empty reflog from an old share link) a fresh entry is written.
     */
    fun expire(entries: List<ReflogEntry>, headCommitId: String): List<ReflogEntry> {
        val newest = entries.firstOrNull()
        return if (newest != null && newest.commitId == headCommitId) listOf(newest)
        else listOf(ReflogEntry(headCommitId, "reflog expire: HEAD at $headCommitId"))
    }

    /** Every commit id reachable from [roots] by following [parents] (first and merge parents). */
    fun reachableFrom(parents: Map<String, List<String>>, roots: Collection<String>): Set<String> {
        val seen = mutableSetOf<String>()
        val stack = ArrayDeque(roots)
        while (stack.isNotEmpty()) {
            val id = stack.removeLast()
            if (seen.add(id)) stack.addAll(parents[id].orEmpty())
        }
        return seen
    }
}

/** Hint shown after garbage collection when lost commits survived because the reflog still reaches them. */
object GcHint {
    private const val MAX_LISTED = 8

    /** Null when nothing was kept. */
    fun message(keptIds: List<String>): String? {
        if (keptIds.isEmpty()) return null
        val n = keptIds.size
        val listed = if (n <= MAX_LISTED) keptIds.joinToString(", ") else keptIds.take(MAX_LISTED).joinToString(", ") + ", ... (+${n - MAX_LISTED} more)"
        val subject = if (n == 1) "1 lost commit ($listed)" else "$n lost commits ($listed)"
        val it = if (n == 1) "it" else "them"
        return "Garbage collection kept $subject because the reflog still refers to $it. " +
            "Click \"Expire reflog\" first to let garbage collection remove $it."
    }
}

/** Git-style reflog messages; [prefix] is `rebase`, `rebase -i`, `pull --rebase`, `merge` or `pull`. */
object ReflogMessages {
    fun initialCommit(id: String) = "commit (initial): $id"
    fun commit(id: String) = "commit: $id"
    fun amend(id: String) = "commit (amend): $id"
    fun mergeCommit(id: String) = "commit (merge): $id"
    fun checkout(from: String, to: String) = "checkout: moving from $from to $to"
    fun reset(id: String) = "reset: moving to $id"
    fun mergeFastForward(prefix: String, source: String) = if (prefix == "pull") "pull: Fast-forward" else "$prefix $source: Fast-forward"
    fun mergeMade(prefix: String, source: String, squash: Boolean): String {
        val base = if (prefix == "pull") "pull: Merge made" else "$prefix $source: Merge made"
        return if (squash) "$base (squash)" else base
    }
    fun rebasePick(prefix: String, id: String) = "$prefix (pick): $id"
    fun rebaseFinish(prefix: String, branch: String) = "$prefix (finish): returning to refs/heads/$branch"
    fun rebaseAbort(prefix: String, branch: String?, commitId: String = ""): String =
        if (branch != null) "$prefix (abort): returning to refs/heads/$branch" else "$prefix (abort): returning to $commitId"
    fun cherryPick(id: String) = "cherry-pick: $id"
    fun revert(id: String) = "revert: $id"
    fun clone(originName: String) = "clone: from $originName"
}
