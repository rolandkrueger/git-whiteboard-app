package graph

/** Todo-list actions of an interactive rebase. `fixup` equals `squash` here (commits carry no messages). */
enum class RebaseAction {
    PICK, SQUASH, FIXUP, DROP;

    val label: String get() = name.lowercase()
    val folds: Boolean get() = this == SQUASH || this == FIXUP
}

class RebasePlanEntry(val commitId: String, val action: RebaseAction)

/** Pure helpers for `rebase -i HEAD~n`: validation, kept prefix, grouping and the squash id format. */
object RebasePlan {
    /** Git's "cannot squash without a previous commit": the first non-dropped entry must be a pick. */
    fun problem(plan: List<RebasePlanEntry>): String? {
        val first = plan.firstOrNull { it.action != RebaseAction.DROP } ?: return null
        if (first.action == RebaseAction.PICK) return null
        return "Cannot '${first.action.label}' without a previous commit: the first commit that is not dropped must be 'pick'."
    }

    /** Number of leading entries that stay untouched (unchanged picks in original order that nothing folds into). */
    fun keptPrefix(plan: List<RebasePlanEntry>, order: List<String>): Int {
        var k = 0
        while (k < plan.size && plan[k].action == RebaseAction.PICK && plan[k].commitId == order[k]) k++
        val next = plan.drop(k).firstOrNull { it.action != RebaseAction.DROP }
        if (k > 0 && k < plan.size && next != null && next.action.folds) k--
        return k
    }

    /** Commits (original ids, plan order) that each become one new commit; dropped entries vanish. */
    fun groups(plan: List<RebasePlanEntry>, from: Int): List<List<String>> {
        val groups = mutableListOf<MutableList<String>>()
        for (e in plan.drop(from)) {
            when {
                e.action == RebaseAction.DROP -> {}
                e.action == RebaseAction.PICK -> groups.add(mutableListOf(e.commitId))
                else -> groups.lastOrNull()?.add(e.commitId)
            }
        }
        return groups
    }

    /** `(f1..f3)` for consecutive folded commits in original order, otherwise `(f1,f3)` in plan order. */
    private fun rangeSuffix(group: List<String>, order: List<String>): String {
        val idx = group.map { order.indexOf(it) }
        val consecutive = idx.zipWithNext().all { (a, b) -> b == a + 1 }
        return "(" + (if (consecutive) "${group.first()}..${group.last()}" else group.joinToString(",")) + ")"
    }

    fun copyId(group: List<String>, order: List<String>): String =
        if (group.size == 1) "${group[0]}*" else "${group[0]}*${rangeSuffix(group, order)}"

    /** (stopped commit, other marked commit) when [groupIndex] holds a marked commit replayed before a marked commit that was originally earlier. */
    fun conflictAt(groups: List<List<String>>, groupIndex: Int, order: List<String>, marked: Set<String>): Pair<String, String>? {
        val flat = groups.flatten()
        var p = groups.take(groupIndex).sumOf { it.size }
        for (c in groups[groupIndex]) {
            if (c in marked) {
                val other = flat.take(p).firstOrNull { it in marked && order.indexOf(it) > order.indexOf(c) }
                if (other != null) return c to other
            }
            p++
        }
        return null
    }
}
