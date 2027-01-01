package io.github.rodferro.nowplaying.widget

/** Which text lines fit beside the cover. Glance can't measure text, so this estimates it. */
data class TextPlan(val titleLines: Int, val showArtist: Boolean, val showAlbum: Boolean)

const val TITLE_SP = 17f
const val ARTIST_SP = 15f
const val ALBUM_SP = 13f
const val TITLE_LINES = 2

/**
 * Rendered text sizes in dp. One UI's launcher scales widget text about linearly with the font
 * scale (measured ~1.9x at 2.0 on the S25), not with Android 14's non-linear curve.
 */
data class TextSizes(val titleDp: Float, val artistDp: Float, val albumDp: Float) {
    companion object {
        /** Sizes at font scale 1.0, where 1sp = 1dp. */
        val Default = TextSizes(TITLE_SP, ARTIST_SP, ALBUM_SP)

        fun forFontScale(fontScale: Float) =
            TextSizes(TITLE_SP * fontScale, ARTIST_SP * fontScale, ALBUM_SP * fontScale)
    }
}

/** Line height per text size; measured ~1.32 on the S25+, a little generous so nothing clips. */
private const val LINE_HEIGHT_PER_SIZE = 1.35f

/** Average glyph width per text size (measured ~0.59), on the wide side, so a title is never assumed to fit when it won't. */
private const val CHAR_WIDTH_PER_SIZE = 0.62f

/**
 * Extra room allowed beyond [availableDp]. The line height above is a little generous, so the
 * estimate ran ~3 dp short at 2x: "Night Life" on the S25+ lost its artist line with room to spare.
 */
private const val FIT_SLACK_DP = 4f

/**
 * [availableDp] is the height above the controls, [titleWidthDp] the width the
 * title can use, [sizes] the rendered text sizes.
 * The title may always use 2 lines (with ellipsis); room is reserved for the lines it is likely
 * to need. Then drops, in order: the album line, the artist.
 */
fun planText(
    availableDp: Float,
    sizes: TextSizes = TextSizes.Default,
    title: String = "",
    titleWidthDp: Float = 0f,
): TextPlan {
    val titleTextWidth = title.length * CHAR_WIDTH_PER_SIZE * sizes.titleDp
    val titleLinesNeeded = if (titleWidthDp > 0f && titleTextWidth <= titleWidthDp) 1 else TITLE_LINES
    val titleHeight = titleLinesNeeded * sizes.titleDp * LINE_HEIGHT_PER_SIZE
    val artist = sizes.artistDp * LINE_HEIGHT_PER_SIZE
    val album = sizes.albumDp * LINE_HEIGHT_PER_SIZE
    val room = availableDp + FIT_SLACK_DP
    return when {
        titleHeight + artist + album <= room -> TextPlan(TITLE_LINES, showArtist = true, showAlbum = true)
        titleHeight + artist <= room -> TextPlan(TITLE_LINES, showArtist = true, showAlbum = false)
        else -> TextPlan(TITLE_LINES, showArtist = false, showAlbum = false)
    }
}
