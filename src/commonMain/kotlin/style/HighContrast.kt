package style

enum class LabelKind { BRANCH, REMOTE_TRACKING, TAG, HEAD }

/** How one kind of label is drawn. Colours are `#RRGGBB`; [cornerRadius] 0 is square, 12 is a full pill. */
data class LabelLook(
    val fill: String,
    val text: String,
    val border: String,
    val borderWidth: Int,
    val dashed: Boolean,
    val cornerRadius: Int,
    val bold: Boolean = false
) {
    /** Properties that do not depend on hue: a colour-blind viewer can still tell the kinds apart. */
    data class NonHueSignature(val darkFill: Boolean, val dashed: Boolean, val borderWidth: Int, val cornerRadius: Int)

    fun nonHueSignature() = NonHueSignature(Contrast.relativeLuminance(fill) < 0.2, dashed, borderWidth, cornerRadius)
}

/** Data of the high-contrast canvas style (colour-blind-safe, Okabe-Ito based, all fills strong on white). */
object HighContrast {
    const val BACKGROUND = "#FFFFFF"
    const val INK = "#000000"

    /** Fill of the opaque plate behind a commit ID; ink on it reads at AAA contrast whatever the circle colour. */
    const val ID_PLATE = "#FFFFFF"

    /** Every entry has a contrast of at least 3:1 against [BACKGROUND]. The commit ID sits on a white [ID_PLATE] in [INK], so the fill needs no text contrast. */
    val commitPalette = listOf(
        "#0072B2", // blue
        "#D55E00", // vermillion
        "#009E73", // bluish green
        "#CC79A7", // reddish purple
        "#7A3B8F", // purple
        "#8A6D00", // dark yellow
        "#C2185B", // crimson
        "#1B5E20"  // dark green
    )

    /** BLACK RIGHT-POINTING TRIANGLE + text presentation selector, so it is never drawn as a coloured emoji. */
    const val ACTIVE_MARKER = "\u25B6\uFE0E"

    val labelLooks: Map<LabelKind, LabelLook> = mapOf(
        LabelKind.BRANCH to LabelLook("#14213D", "#FFFFFF", INK, 2, dashed = false, cornerRadius = 5, bold = true),
        LabelKind.REMOTE_TRACKING to LabelLook("#FFFFFF", INK, INK, 3, dashed = true, cornerRadius = 5, bold = true),
        LabelKind.TAG to LabelLook("#FFFFFF", INK, INK, 3, dashed = false, cornerRadius = 0, bold = true),
        LabelKind.HEAD to LabelLook("#FFD400", INK, INK, 4, dashed = false, cornerRadius = 12, bold = true)
    )
}

/** Display text of the checked-out branch label: `*name*` without a [marker], `<marker> name` with one. */
fun activeLabelText(name: String, marker: String?): String = if (marker == null) "*$name*" else "$marker $name"
