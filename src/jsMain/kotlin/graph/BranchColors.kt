package graph

import components.CanvasStyle

class BranchColors {

    companion object {
        private var colorIndex = 0

        val HEAD_COLOR: String get() = CanvasStyle.active.headColor

        fun nextColor(): String {
            val palette = CanvasStyle.active.branchPalette
            return palette[colorIndex++ % palette.size]
        }
    }
}
