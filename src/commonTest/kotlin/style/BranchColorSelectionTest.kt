package style

import kotlin.test.Test
import kotlin.test.assertEquals

class BranchColorSelectionTest {
    private val palette = listOf("#a", "#b", "#c")

    @Test
    fun picksFirstUnusedColourInPaletteOrder() {
        assertEquals("#a", BranchColorSelection.pick(palette, emptySet(), 0))
        assertEquals("#c", BranchColorSelection.pick(palette, setOf("#a", "#b"), 0))
    }

    @Test
    fun reusesGapInTheMiddle() {
        assertEquals("#b", BranchColorSelection.pick(palette, setOf("#a", "#c"), 0))
    }

    @Test
    fun ignoresUsedColoursOutsideThePalette() {
        assertEquals("#a", BranchColorSelection.pick(palette, setOf("#zzz"), 0))
    }

    @Test
    fun cyclesWhenPaletteIsExhausted() {
        val all = palette.toSet()
        assertEquals("#a", BranchColorSelection.pick(palette, all, 0))
        assertEquals("#b", BranchColorSelection.pick(palette, all, 1))
        assertEquals("#b", BranchColorSelection.pick(palette, all, 4))
    }
}
