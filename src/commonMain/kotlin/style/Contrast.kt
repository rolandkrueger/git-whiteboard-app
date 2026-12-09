package style

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** WCAG 2.x contrast maths on `#RRGGBB` colours; pure so commonTest can check the palettes. */
object Contrast {
    private fun channel(hex: String, index: Int): Double {
        val v = hex.trimStart('#').substring(index * 2, index * 2 + 2).toInt(16) / 255.0
        return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }

    fun relativeLuminance(hex: String): Double =
        0.2126 * channel(hex, 0) + 0.7152 * channel(hex, 1) + 0.0722 * channel(hex, 2)

    fun ratio(a: String, b: String): Double {
        val la = relativeLuminance(a)
        val lb = relativeLuminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    /** Whichever of black and white reads better on [fill]. */
    fun bestTextOn(fill: String, dark: String = "#000000", light: String = "#FFFFFF"): String =
        if (ratio(fill, dark) >= ratio(fill, light)) dark else light
}
