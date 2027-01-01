package io.github.rodferro.nowplaying.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class TextPlanTest {
    // S25+ 4x2 (430x272dp): card content 370x186dp, cover min(186, 185, 220) = 185dp;
    // text room = 185 - 48 (controls) - 8 (gap).
    private val s25PlusText = 185f - 48f - 8f

    // S25 4x2 (438.7x233.3dp): content 378.7x147.3dp, cover 147dp, text room 147 - 48 - 8 = 91dp,
    // title width 378.7 - 147 - 12 - 32 = 187dp.
    private val s25Text = 147f - 48f - 8f

    private val twoX = TextSizes.forFontScale(2.0f)

    private fun lines(vararg size: Float) = size.sum() * 1.35f

    @Test fun `S25+ at default font shows everything`() =
        assertEquals(TextPlan(2, true, true), planText(s25PlusText))

    @Test fun `S25+ at 2x keeps both title lines and the artist, drops the album`() =
        assertEquals(TextPlan(2, true, false), planText(s25PlusText, twoX))

    // Seen on the S25 at 2x: "One Woman" wrapped to 2 lines, so there's no room for the artist.
    @Test fun `S25 at 2x, a title that wraps leaves no room for the artist`() =
        assertEquals(TextPlan(2, false, false), planText(s25Text, twoX, title = "One Woman", titleWidthDp = 187f))

    // S25+ title width: 369.7 - 184.9 - 12 - 32 = 141dp. The estimate takes "Night Life" as
    // 2 lines at 2x (132.3dp with the artist, 129dp of room); the slack keeps the artist.
    @Test fun `S25+ at 2x, Night Life keeps its artist`() =
        assertEquals(TextPlan(2, true, false), planText(s25PlusText, twoX, title = "Night Life", titleWidthDp = 141f))

    @Test fun `album goes first`() {
        val room = lines(TITLE_SP, TITLE_SP, ARTIST_SP) + 1f - 4f
        assertEquals(TextPlan(2, true, false), planText(room))
    }

    @Test fun `S25 at 2x, a one-line title leaves room for the artist`() =
        assertEquals(TextPlan(2, true, false), planText(s25Text, twoX, title = "Oceans", titleWidthDp = 187f))

    @Test fun `S25 short title leaves room for the album`() =
        assertEquals(TextPlan(2, true, true), planText(s25Text, title = "Oceans", titleWidthDp = 187f))

    @Test fun `S25 long title that wraps still leaves room for the album`() =
        assertEquals(
            TextPlan(2, true, true),
            planText(s25Text, title = "Green-Tinted Sixties Mind (2021 Remastered)", titleWidthDp = 187f),
        )

    @Test fun `more than the slack over drops the artist`() =
        assertEquals(TextPlan(2, false, false), planText(lines(TITLE_SP, TITLE_SP, ARTIST_SP) - 4.5f))

    @Test fun `title always keeps 2 lines`() =
        assertEquals(TextPlan(2, false, false), planText(10f))
}
