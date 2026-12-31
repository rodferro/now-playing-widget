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

    // Mr. Big, "Big, Bigger, Biggest!": sepia covers most of the image, the logo is green.
    private val sepia = 0xFF8A6A3C.toInt()
    private val logoGreen = 0xFF7FA02A.toInt()

    @Test fun `dominant colour leads the background, not the saturated muted swatch`() {
        val c = cardColorsFrom(Swatches(vibrant = logoGreen, muted = 0xFF6E8A3A.toInt(), dominant = sepia))!!
        assertEquals(darkenForWhiteText(sepia), c.background)
        assertTrue("background stays warm", huesMatch(c.background, sepia))
        assertReadable(c)
    }

    @Test fun `vibrant far from the dominant hue gives way to the lightened dominant`() {
        val c = cardColorsFrom(Swatches(vibrant = logoGreen, dominant = sepia))!!
        assertTrue("accent stays warm (beige), not green", huesMatch(c.accent, sepia))
        assertTrue(!huesMatch(c.accent, logoGreen))
        assertReadable(c)
    }

    @Test fun `vibrant near the dominant hue is the accent`() {
        val navy = 0xFF1A2A5A.toInt()
        val brightBlue = 0xFF8AB4FF.toInt() // already 4.5:1 on the dark navy card
        val c = cardColorsFrom(Swatches(vibrant = brightBlue, dominant = navy))!!
        assertEquals(brightBlue, c.accent)
        assertReadable(c)
    }

    @Test fun `without a dominant colour the old muted fallback stays`() {
        val muted = 0xFF2E3A4A.toInt()
        val vibrant = 0xFFFFB300.toInt()
        val c = cardColorsFrom(Swatches(vibrant = vibrant, muted = muted))!!
        assertEquals(muted, c.background)
        assertEquals(vibrant, c.accent)
        val darkMuted = 0xFF201810.toInt()
        assertEquals(darkMuted, cardColorsFrom(Swatches(darkMuted = darkMuted))!!.background)
    }

    @Test fun `without a dominant colour accent falls back to light vibrant then light muted`() {
        val bg = 0xFF101010.toInt()
        val lightVibrant = 0xFF80D8FF.toInt()
        assertEquals(lightVibrant, cardColorsFrom(Swatches(lightVibrant = lightVibrant, darkMuted = bg))!!.accent)
        val lightMuted = 0xFFD0C0B0.toInt()
        assertEquals(lightMuted, cardColorsFrom(Swatches(lightMuted = lightMuted, darkMuted = bg))!!.accent)
    }

    @Test fun `grey dominant never matches a hue, so the accent is the lightened grey`() {
        val grey = 0xFF606060.toInt()
        val c = cardColorsFrom(Swatches(vibrant = logoGreen, dominant = grey))!!
        assertEquals(null, hue(c.accent))
        assertReadable(c)
    }

    @Test fun `hue basics`() {
        assertEquals(0f, hue(0xFFFF0000.toInt())!!, 0.5f)
        assertEquals(120f, hue(0xFF00FF00.toInt())!!, 0.5f)
        assertEquals(240f, hue(0xFF0000FF.toInt())!!, 0.5f)
        assertNull(hue(0xFF808080.toInt()))
    }

    @Test fun `hue distance wraps around the wheel`() {
        assertEquals(20f, hueDistance(350f, 10f), 0.01f)
        assertEquals(180f, hueDistance(0f, 180f), 0.01f)
        assertTrue(huesMatch(0xFFFF2000.toInt(), 0xFFFF0020.toInt())) // ~8° and ~352°
    }

    @Test fun `dark accent is lightened against the background`() {
        val c = cardColorsFrom(Swatches(vibrant = 0xFF301000.toInt(), dominant = 0xFF201008.toInt()))!!
        assertReadable(c)
    }

    @Test fun `no swatches means dynamic colour`() = assertNull(cardColorsFrom(Swatches()))
}
