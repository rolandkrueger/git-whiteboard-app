package refs

/** Pure rules for a repo's explicit default branch (ADR 0005 amendment, git-canvas-dmnkj). */
object DefaultBranch {
    const val INITIAL = "main"

    /**
     * The default branch of a restored repo: [stored] if it still exists, otherwise (old share links)
     * `main` if it exists, otherwise the [checkedOut] branch, otherwise the first branch; null without branches.
     */
    fun resolve(stored: String?, branchNames: List<String>, checkedOut: String?): String? = when {
        stored != null && stored in branchNames -> stored
        INITIAL in branchNames -> INITIAL
        checkedOut != null && checkedOut in branchNames -> checkedOut
        else -> branchNames.firstOrNull()
    }

    /** Refusal text when deleting [branchName] would delete the default branch; null when allowed. */
    fun deleteProblem(branchName: String, defaultBranch: String?): String? =
        if (branchName == defaultBranch) "Cannot delete the default branch '$branchName'. Use \"Set as default branch\" on another branch first." else null
}
