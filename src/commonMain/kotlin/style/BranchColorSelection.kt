package style

/** Pure rule for picking the colour of a newly created branch (git-canvas-nyxqb). */
object BranchColorSelection {
    /**
     * The first palette colour no live branch uses; when every colour is taken, cycles the palette
     * by [fallbackIndex]. [palette] must not be empty.
     */
    fun pick(palette: List<String>, used: Set<String>, fallbackIndex: Int): String =
        palette.firstOrNull { it !in used } ?: palette[fallbackIndex % palette.size]
}
