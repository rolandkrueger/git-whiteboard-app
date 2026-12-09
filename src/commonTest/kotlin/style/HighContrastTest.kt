package style

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HighContrastTest {
    @Test
    fun contrastRatioMatchesWcagReferenceValues() {
        assertEquals(21.0, Contrast.ratio("#000000", "#FFFFFF"), 0.001)
        assertEquals(1.0, Contrast.ratio("#777777", "#777777"), 0.001)
    }

    @Test
    fun commitFillsReadWithTheirIdTextAndStandOutFromTheBackground() {
        for (fill in HighContrast.commitPalette) {
            val text = HighContrast.idTextFor(fill)
            assertTrue(Contrast.ratio(fill, text) >= 4.5, "$fill vs text $text: ${Contrast.ratio(fill, text)}")
            assertTrue(
                Contrast.ratio(fill, HighContrast.BACKGROUND) >= 3.0,
                "$fill vs background: ${Contrast.ratio(fill, HighContrast.BACKGROUND)}"
            )
        }
    }

    @Test
    fun commitPaletteHasNoDuplicates() {
        assertEquals(HighContrast.commitPalette.size, HighContrast.commitPalette.toSet().size)
    }

    @Test
    fun labelKindsDifferInANonHueProperty() {
        val signatures = LabelKind.entries.associateWith { HighContrast.labelLooks.getValue(it).nonHueSignature() }
        assertEquals(LabelKind.entries.size, signatures.values.toSet().size, "signatures: $signatures")
    }

    @Test
    fun labelTextReadsOnItsFill() {
        for ((kind, look) in HighContrast.labelLooks) {
            assertTrue(Contrast.ratio(look.fill, look.text) >= 7.0, "$kind text contrast")
        }
    }

    @Test
    fun activeLabelTextUsesAsterisksWithoutMarkerAndLeadingMarkerWith() {
        assertEquals("*main*", activeLabelText("main", null))
        assertEquals("\u25B6\uFE0E main", activeLabelText("main", HighContrast.ACTIVE_MARKER))
    }
}
