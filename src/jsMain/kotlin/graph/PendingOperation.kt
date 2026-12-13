package graph

enum class PendingKind { MERGE, REBASE }

/**
 * An operation stopped on a conflict until Continue or Abort (ADR 0006); a repo holds at most one.
 * Refers to commits by id so it survives a graph rebuild (snapshot/restore).
 */
data class PendingOperation(
    val kind: PendingKind,
    /** Region header badge text, e.g. `MERGING - CONFLICT`. */
    val badge: String,
    /** Status message shown next to Continue/Abort. */
    val message: String,
    /** Marked commits on both sides that are highlighted while pending. */
    val highlightIds: List<String>,
    /** MERGE: id of the commit being merged in (second parent of the merge commit). */
    val mergeSourceCommitId: String? = null,
    /** MERGE: id of the branch (or detached HEAD) that was checked out when the merge stopped. */
    val mergeOntoBranchId: String? = null,
    /** MERGE: id suffix `(f1..f3)` when this is a squash merge (Continue then makes a single-parent commit); null = real merge. */
    val squashSuffix: String? = null,
    /** REBASE: id of the branch being rebased (its label stays on the original tip until the end); null = detached HEAD. */
    val rebaseBranchId: String? = null,
    /** REBASE: id of the commit HEAD was on when the rebase started (Abort returns a detached HEAD there). */
    val rebaseOriginalHeadId: String? = null,
    /** REBASE: ids of the original commits to replay, oldest first. */
    val rebaseOriginalIds: List<String> = emptyList(),
    /** REBASE: index in [rebaseOriginalIds] of the commit that stopped on the conflict. */
    val rebaseNext: Int = 0,
    /** REBASE: swimlane the replayed copies are placed in. */
    val rebaseLane: Int = 0,
    /** REBASE: marked commits on the upstream side since the merge base. */
    val rebaseUpstreamIds: List<String> = emptyList(),
    /** Interactive REBASE: original ids per resulting commit (plan order); each group is replayed as one commit. */
    val rebaseGroups: List<List<String>> = emptyList(),
    /** Interactive REBASE: original ids of HEAD~n..HEAD, oldest first (for reorder detection and the squash range). */
    val rebaseOrder: List<String> = emptyList(),
    /** Reflog wording of the command that stopped: `merge`/`pull` (MERGE), `rebase`/`rebase -i`/`pull --rebase` (REBASE). */
    val reflogPrefix: String = "merge",
    /** MERGE: name of the branch merged in, for the reflog message of Continue. */
    val mergeSourceName: String? = null
)
