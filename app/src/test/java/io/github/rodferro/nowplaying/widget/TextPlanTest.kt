package io.github.rodferro.nowplaying.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class TextPlanTest {
    // S25+ 4x2 (430x272dp): card content 370x186dp, cover min(186, 185, 220) = 185dp;
    // text room = 185 - 48 (controls) - 4 (progress) - 2 x 8 (gaps).
    private val s25PlusText = 185f - 48f - 4f - 16f

    private val twoX = TextSizes.forFontScale(2.0f)

    private fun lines(vararg size: Float) = size.sum() * 1.35f

    @Test fun `S25+ at default font shows everything`() =
        assertEquals(TextPlan(2, true, true), planText(s25PlusText))

    @Test fun `S25+ at 2x keeps both title lines and drops the rest`() =
        assertEquals(TextPlan(2, false, false), planText(s25PlusText, twoX))

    // Seen on the S25 at 2x: "One Woman" wrapped to 2 lines, so there's no room for the artist.
    @Test fun `S25 at 2x, a title that wraps leaves no room for the artist`() =
        assertEquals(TextPlan(2, false, false), planText(79f, twoX, title = "One Woman", titleWidthDp = 187f))

    @Test fun `album goes first`() {
        val room = lines(TITLE_SP, TITLE_SP, ARTIST_SP) + 1f
        assertEquals(TextPlan(2, true, false), planText(room))
    }

    // S25 4x2 (438.7x233.3dp): content 378.7x147.3dp, cover 147dp, text room 79dp,
    // title width 378.7 - 147 - 12 - 32 = 187dp.
    @Test fun `S25 short title leaves room for the album`() =
        assertEquals(TextPlan(2, true, true), planText(79f, title = "Oceans", titleWidthDp = 187f))

    @Test fun `S25 long title that wraps drops the album`() =
        assertEquals(
            TextPlan(2, true, false),
            planText(79f, title = "Green-Tinted Sixties Mind (2021 Remastered)", titleWidthDp = 187f),
        )

    @Test fun `title always keeps 2 lines`() =
        assertEquals(TextPlan(2, false, false), planText(10f))
}
