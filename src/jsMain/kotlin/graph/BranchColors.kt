package graph

import components.CanvasStyle

class BranchColors {

    // Stored colours are always Standard ones; the active style only maps them at draw time (ADR-0012)
    companion object {
        private var colorIndex = 0

        val HEAD_COLOR: String get() = CanvasStyle.Standard.headColor

        fun nextColor(): String {
            val palette = CanvasStyle.Standard.branchPalette
            return palette[colorIndex++ % palette.size]
        }
    }
}
