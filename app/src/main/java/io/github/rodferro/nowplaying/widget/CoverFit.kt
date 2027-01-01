package io.github.rodferro.nowplaying.widget

/** Aspect ratios (width / height) beyond which art is drawn whole instead of cropped square. */
internal const val WIDE_ART = 1.2f
internal const val TALL_ART = 0.83f

/** Size to draw the art at inside a [side] x [side] slot, in the same unit as [side]. */
internal data class CoverSize(val width: Float, val height: Float)

/**
 * Wide art (video frames) fills the slot's width and tall art its height, both whole; near-square
 * art fills the slot and is cropped to a square as before.
 */
internal fun fitCover(artWidth: Int, artHeight: Int, side: Float): CoverSize {
    if (artWidth <= 0 || artHeight <= 0) return CoverSize(side, side)
    val ratio = artWidth.toFloat() / artHeight
    return when {
        ratio > WIDE_ART -> CoverSize(side, side / ratio)
        ratio < TALL_ART -> CoverSize(side * ratio, side)
        else -> CoverSize(side, side)
    }
}

