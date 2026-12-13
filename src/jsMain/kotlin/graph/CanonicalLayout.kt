package graph

import scenario.BranchSnapshot
import scenario.CommitSnapshot
import scenario.RepoSnapshot

/**
 * Canonical commit layout (ADR 0009): a pure function of a repo's graph state (commits, parents,
 * local and remote-tracking branches, tags, HEAD, lost flags). No Konva, no previous positions.
 * Rows (`linePosition`) are a unique topological order; lanes (`swimlane`) follow the owner order of the ADR.
 */
object CanonicalLayout {
    private val firstInt = Regex("\\d+")

    /** Returns [snapshot] with every commit and branch position and both counters recomputed. */
    fun apply(snapshot: RepoSnapshot): RepoSnapshot {
        val commits = snapshot.commits
        if (commits.isEmpty()) return snapshot
        val rows = computeRows(commits)
        val lanes = computeLanes(snapshot, rows)
        val laneOf = commits.associate { it.id to (lanes[it.id] ?: 0) }
        return snapshot.copy(
            globalCommitNumber = (rows.values.maxOrNull() ?: -1) + 1,
            globalSwimlaneCounter = (laneOf.values.maxOrNull() ?: -1) + 1,
            commits = commits.map { it.copy(linePosition = rows.getValue(it.id), swimlane = laneOf.getValue(it.id)) },
            branches = snapshot.branches.map { b: BranchSnapshot -> b.copy(swimlane = laneOf[b.targetCommitId] ?: b.swimlane) }
        )
    }

    private fun sortKey(id: String): Triple<Int, Int, String> {
        val number = firstInt.find(id)?.value?.toIntOrNull() ?: Int.MAX_VALUE
        return Triple(number, id.count { it == '*' }, id)
    }

    private val keyComparator = Comparator<String> { a, b ->
        val ka = sortKey(a)
        val kb = sortKey(b)
        compareValuesBy(ka, kb, { it.first }, { it.second }, { it.third })
    }

    private fun parentsOf(c: CommitSnapshot, known: Set<String>): List<String> =
        listOfNotNull(c.parentId, c.mergedParentId).filter { it in known }

    /** Unique row per commit, every parent below all its children, ties broken by [keyComparator]. */
    private fun computeRows(commits: List<CommitSnapshot>): Map<String, Int> {
        val known = commits.map { it.id }.toSet()
        val waiting = commits.associate { it.id to parentsOf(it, known).toMutableSet() }.toMutableMap()
        val rows = LinkedHashMap<String, Int>()
        while (waiting.isNotEmpty()) {
            val next = waiting.filterValues { it.isEmpty() }.keys.minWithOrNull(keyComparator)
                ?: waiting.keys.minWithOrNull(keyComparator)!! // defensive: a cycle cannot occur in a valid graph
            waiting.remove(next)
            rows[next] = rows.size
            waiting.values.forEach { it.remove(next) }
        }
        return rows
    }

    private fun computeLanes(snapshot: RepoSnapshot, rows: Map<String, Int>): Map<String, Int> {
        val byId = snapshot.commits.associateBy { it.id }
        val claimed = HashMap<String, Int>() // commit id -> owner index
        var owners = 0

        /** Commits the first-parent chain from [tip] would claim, given [taken]. */
        fun chain(tip: String?, taken: Set<String>): List<String> {
            val out = mutableListOf<String>()
            var current = tip?.let { byId[it] }
            while (current != null && current.id !in taken && current.id !in claimed) {
                out.add(current.id)
                current = current.parentId?.let { byId[it] }
            }
            return out
        }

        fun claim(tips: List<String>): Boolean {
            val taken = mutableSetOf<String>()
            for (tip in tips) taken.addAll(chain(tip, taken))
            if (taken.isEmpty()) return false
            taken.forEach { claimed[it] = owners }
            owners++
            return true
        }

        fun forkRow(tips: List<String>): Int? {
            val taken = mutableSetOf<String>()
            for (tip in tips) taken.addAll(chain(tip, taken))
            return taken.minOfOrNull { rows.getValue(it) }
        }

        // 1. Named refs, grouped by name with origin/ stripped; local before remote-tracking within a group.
        val groups = mutableMapOf<String, MutableList<String>>()
        snapshot.branches.forEach { groups.getOrPut(it.id) { mutableListOf() }.add(it.targetCommitId) }
        snapshot.remoteBranches.forEach { groups.getOrPut(it.name.removePrefix("origin/")) { mutableListOf() }.add(it.targetCommitId) }
        val remaining = groups.toMutableMap()
        val first = listOf("main", "master").firstOrNull { it in remaining }
        if (first != null) claim(remaining.remove(first)!!)
        while (remaining.isNotEmpty()) {
            val best = remaining.entries
                .mapNotNull { e -> forkRow(e.value)?.let { Triple(it, e.key, e.value) } }
                .minWithOrNull(compareBy({ it.first }, { it.second }))
            if (best == null) break
            claim(best.third)
            remaining.remove(best.second)
        }

        // 2./3. Anonymous reachable chains, then lost commits; each pass orders chains by fork row.
        fun anonymous(lost: Boolean) {
            val chains = mutableListOf<List<String>>()
            while (true) {
                val tip = snapshot.commits
                    .filter { it.isLostInReflog == lost && it.id !in claimed }
                    .maxByOrNull { rows.getValue(it.id) } ?: break
                val ids = chain(tip.id, emptySet())
                ids.forEach { claimed[it] = -1 } // provisional, so the next chain stops here
                chains.add(ids)
            }
            chains.sortedBy { c -> c.minOf { rows.getValue(it) } }.forEach { ids ->
                ids.forEach { claimed[it] = owners }
                owners++
            }
        }
        anonymous(lost = false)
        anonymous(lost = true)
        return claimed
    }
}
