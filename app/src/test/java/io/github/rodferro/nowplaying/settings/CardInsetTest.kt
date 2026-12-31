package io.github.rodferro.nowplaying.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class CardInsetTest {
    @Test
    fun `defaults are 14 by 27`() = assertEquals(CardInset(14, 27), CardInset.Default)

    @Test
    fun `values inside the ranges are kept`() = assertEquals(CardInset(20, 30), CardInset(20, 30).clamped())

    @Test
    fun `values are clamped to the slider ranges`() {
        assertEquals(CardInset(0, 0), CardInset(-5, -1).clamped())
        assertEquals(
            CardInset(CardInsetSettings.H_RANGE.last, CardInsetSettings.V_RANGE.last),
            CardInset(999, 999).clamped(),
        )
    }
}
