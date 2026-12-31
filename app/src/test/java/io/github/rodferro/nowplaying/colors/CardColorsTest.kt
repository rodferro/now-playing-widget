package io.github.rodferro.nowplaying.colors

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardColorsTest {
    private fun assertReadable(c: CardColors) {
        assertTrue("white on bg ${contrast(WHITE, c.background)}", contrast(WHITE, c.background) >= 4.5)
        assertTrue("secondary on bg", contrast(c.secondaryText, c.background) >= 4.5)
        assertTrue("accent on bg ${contrast(c.accent, c.background)}", contrast(c.accent, c.background) >= 4.5)
        assertTrue("icon on accent", contrast(c.onAccent, c.accent) >= 4.5)
    }

    @Test fun `contrast endpoints`() {
        assertEquals(21.0, contrast(WHITE, BLACK), 0.01)
        assertEquals(1.0, contrast(WHITE, WHITE), 0.01)
    }

    @Test fun `white is darkened until text reaches 4_5 to 1`() {
        val c = darkenForWhiteText(WHITE)
        assertTrue(contrast(WHITE, c) >= 4.5)
        assertTrue(contrast(blend(WHITE, c, SECONDARY_ALPHA), c) >= 4.5)
    }

    @Test fun `already dark colour is left alone`() =
        assertEquals(0xFF102030.toInt(), darkenForWhiteText(0xFF102030.toInt()))

    @Test fun `white cover stays readable`() {
        val c = cardColorsFrom(Swatches(lightMuted = WHITE, dominant = WHITE))!!
        assertReadable(c)
    }

    @Test fun `black cover stays readable`() {
        val c = cardColorsFrom(Swatches(darkMuted = BLACK, dominant = BLACK))!!
        assertEquals(BLACK, c.background)
        assertReadable(c)
    }

    @Test fun `muted is preferred for the background, vibrant for the accent`() {
        val muted = 0xFF2E3A4A.toInt()
        val vibrant = 0xFFFFB300.toInt()
        val c = cardColorsFrom(Swatches(vibrant = vibrant, muted = muted, dominant = WHITE))!!
        assertEquals(muted, c.background)
        assertEquals(vibrant, c.accent)
        assertReadable(c)
    }

    @Test fun `falls back to dark muted then dominant for the background`() {
        val darkMuted = 0xFF201810.toInt()
        assertEquals(darkMuted, cardColorsFrom(Swatches(darkMuted = darkMuted, dominant = WHITE))!!.background)
        val dominant = 0xFF0A2A0A.toInt()
        assertEquals(dominant, cardColorsFrom(Swatches(dominant = dominant))!!.background)
    }

    @Test fun `accent falls back to light vibrant then light muted`() {
        val bg = 0xFF101010.toInt()
        val lightVibrant = 0xFF80D8FF.toInt()
        assertEquals(lightVibrant, cardColorsFrom(Swatches(lightVibrant = lightVibrant, darkMuted = bg))!!.accent)
        val lightMuted = 0xFFD0C0B0.toInt()
        assertEquals(lightMuted, cardColorsFrom(Swatches(lightMuted = lightMuted, darkMuted = bg))!!.accent)
    }

    @Test fun `dark accent is lightened against the background`() {
        val c = cardColorsFrom(Swatches(vibrant = 0xFF301000.toInt(), darkMuted = 0xFF101010.toInt()))!!
        assertReadable(c)
    }

    @Test fun `no swatches means dynamic colour`() = assertNull(cardColorsFrom(Swatches()))
}
