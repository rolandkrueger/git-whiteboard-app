package graph

import components.CanvasStyle
import style.BranchColorSelection

class BranchColors {

    // Stored colours are always Standard ones; the active style only maps them at draw time (ADR-0012)
    companion object {
        private var colorIndex = 0

        val HEAD_COLOR: String get() = CanvasStyle.Standard.headColor

        /** Supplies the colours of all live branches on the canvas (all repos); set once by the app. */
        var usedColorsProvider: () -> Set<String> = { emptySet() }

        /** First palette colour no live branch uses; cycles the palette once all are taken. */
        fun nextColor(): String =
            BranchColorSelection.pick(CanvasStyle.Standard.branchPalette, usedColorsProvider(), colorIndex++)
    }
}
