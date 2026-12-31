package io.github.rodferro.nowplaying.colors

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Card colours taken from the cover. ARGB ints; plain Kotlin so it's unit-testable. */
data class CardColors(
    /** Muted swatch, darkened until white and secondary text reach [MIN_TEXT_CONTRAST]. */
    val background: Int,
    /** Vibrant or light swatch, lightened until it reaches [MIN_TEXT_CONTRAST] on [background]. */
    val accent: Int,
    /** Icon colour on the accent (play button): black or white, whichever contrasts more. */
    val onAccent: Int,
) {
    val secondaryText: Int get() = blend(WHITE, background, SECONDARY_ALPHA)
}

/** Palette's swatches for one cover; any can be missing. */
data class Swatches(
    val vibrant: Int? = null,
    val lightVibrant: Int? = null,
    val darkVibrant: Int? = null,
    val muted: Int? = null,
    val lightMuted: Int? = null,
    val darkMuted: Int? = null,
    val dominant: Int? = null,
)

const val WHITE = 0xFFFFFFFF.toInt()
const val BLACK = 0xFF000000.toInt()
const val MIN_TEXT_CONTRAST = 4.5
/** Album line and other secondary text: white at this opacity over the card. */
const val SECONDARY_ALPHA = 0.78f

/**
 * Background: a muted swatch (muted, dark muted, light muted, then dominant).
 * Accent: a vibrant or light swatch (vibrant, light vibrant, light muted), else the background,
 * which the contrast step then lightens. null when the cover gave no swatch at all, so the
 * widget falls back to dynamic colour.
 */
fun cardColorsFrom(s: Swatches): CardColors? {
    val base = s.muted ?: s.darkMuted ?: s.lightMuted ?: s.dominant ?: return null
    val background = darkenForWhiteText(base)
    val accent = lightenUntilContrast(s.vibrant ?: s.lightVibrant ?: s.lightMuted ?: base, background)
    val onAccent = if (contrast(WHITE, accent) >= contrast(BLACK, accent)) WHITE else BLACK
    return CardColors(background, accent, onAccent)
}

/** Blends towards black in small steps until white and secondary text both reach 4.5:1. */
fun darkenForWhiteText(color: Int): Int {
    var c = opaque(color)
    repeat(60) {
        if (contrast(WHITE, c) >= MIN_TEXT_CONTRAST &&
            contrast(blend(WHITE, c, SECONDARY_ALPHA), c) >= MIN_TEXT_CONTRAST
        ) return c
        c = blend(BLACK, c, 0.08f)
    }
    return BLACK
}

/** Blends [color] towards white until it reaches 4.5:1 against [background]. */
fun lightenUntilContrast(color: Int, background: Int): Int {
    var c = opaque(color)
    repeat(60) {
        if (contrast(c, background) >= MIN_TEXT_CONTRAST) return c
        c = blend(WHITE, c, 0.08f)
    }
    return WHITE
}

/** WCAG 2 contrast ratio, 1..21. */
fun contrast(a: Int, b: Int): Double {
    val la = luminance(a)
    val lb = luminance(b)
    return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
}

/** WCAG relative luminance of an sRGB colour. */
fun luminance(color: Int): Double {
    fun channel(v: Int): Double {
        val s = v / 255.0
        return if (s <= 0.04045) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(red(color)) + 0.7152 * channel(green(color)) + 0.0722 * channel(blue(color))
}

/** [fg] over [bg] at [alpha] (0..1), opaque result. */
fun blend(fg: Int, bg: Int, alpha: Float): Int {
    fun mix(f: Int, b: Int) = (f * alpha + b * (1 - alpha)).toInt().coerceIn(0, 255)
    return argb(mix(red(fg), red(bg)), mix(green(fg), green(bg)), mix(blue(fg), blue(bg)))
}

private fun red(c: Int) = (c shr 16) and 0xFF
private fun green(c: Int) = (c shr 8) and 0xFF
private fun blue(c: Int) = c and 0xFF
private fun argb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
private fun opaque(c: Int) = c or (0xFF shl 24)
