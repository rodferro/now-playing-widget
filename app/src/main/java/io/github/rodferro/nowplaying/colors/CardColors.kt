package io.github.rodferro.nowplaying.colors

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Card colours taken from the cover. ARGB ints; plain Kotlin so it's unit-testable. */
data class CardColors(
    /** Dominant colour, darkened until white and secondary text reach [MIN_TEXT_CONTRAST]. */
    val background: Int,
    /** Vibrant swatch near the dominant hue, else the dominant lightened; 4.5:1 on [background]. */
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
/** The vibrant swatch is used as the accent only within this many degrees of the dominant hue. */
const val MAX_ACCENT_HUE_DISTANCE = 30f
/** Below this chroma (0..1) a colour is treated as grey: it has no meaningful hue. */
private const val MIN_CHROMA_FOR_HUE = 0.08f
/** How far towards white the dominant colour goes when it becomes the accent. */
private const val ACCENT_LIGHTEN = 0.5f

/**
 * Palette picks muted and vibrant swatches by saturation, not by area, so on a mostly sepia
 * cover with a green logo the muted swatch is the logo. The dominant colour is what covers
 * most of the image, so it leads.
 *
 * Background: the dominant colour, darkened for white text. Without one: muted, dark muted,
 * light muted.
 * Accent: the vibrant swatch if its hue is within 30° of the dominant colour's, otherwise the
 * dominant colour lightened. Without a dominant colour: vibrant, light vibrant, light muted,
 * else the base. Then lightened until it reaches 4.5:1 on the background (above the 3:1 a
 * button needs, because it also colours the artist line).
 * null when the cover gave no swatch at all, so the widget falls back to dynamic colour.
 */
fun cardColorsFrom(s: Swatches): CardColors? {
    val dominant = s.dominant
    val base = dominant ?: s.muted ?: s.darkMuted ?: s.lightMuted ?: return null
    val background = darkenForWhiteText(base)
    val accentSource = if (dominant != null) {
        s.vibrant?.takeIf { huesMatch(it, dominant) } ?: blend(WHITE, dominant, ACCENT_LIGHTEN)
    } else {
        s.vibrant ?: s.lightVibrant ?: s.lightMuted ?: base
    }
    val accent = lightenUntilContrast(accentSource, background)
    val onAccent = if (contrast(WHITE, accent) >= contrast(BLACK, accent)) WHITE else BLACK
    return CardColors(background, accent, onAccent)
}

/** True when both colours have a hue and the hues are within [MAX_ACCENT_HUE_DISTANCE]. */
fun huesMatch(a: Int, b: Int): Boolean {
    val ha = hue(a) ?: return false
    val hb = hue(b) ?: return false
    return hueDistance(ha, hb) <= MAX_ACCENT_HUE_DISTANCE
}

/** HSV hue in degrees (0..360), or null for greys, whose hue means nothing. */
fun hue(color: Int): Float? {
    val r = red(color) / 255f
    val g = green(color) / 255f
    val b = blue(color) / 255f
    val max = maxOf(r, g, b)
    val chroma = max - minOf(r, g, b)
    if (chroma < MIN_CHROMA_FOR_HUE) return null
    val h = when (max) {
        r -> ((g - b) / chroma).mod(6f)
        g -> (b - r) / chroma + 2f
        else -> (r - g) / chroma + 4f
    }
    return h * 60f
}

/** Shortest distance between two hues on the colour wheel, 0..180. */
fun hueDistance(a: Float, b: Float): Float {
    val d = kotlin.math.abs(a - b).mod(360f)
    return if (d > 180f) 360f - d else d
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
