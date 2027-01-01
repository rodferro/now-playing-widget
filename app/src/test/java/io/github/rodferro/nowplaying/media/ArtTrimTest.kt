package io.github.rodferro.nowplaying.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArtTrimTest {
    private val clear = 0x00000000
    private val black = 0xFF000000.toInt()
    private val red = 0xFFFF0000.toInt()

    /** Image from rows of chars: '.' clear, 'k' opaque black, 'r' opaque red. */
    private fun image(vararg rows: String): Triple<IntArray, Int, Int> {
        val px = rows.flatMap { row -> row.map { when (it) { '.' -> clear; 'k' -> black; else -> red } } }
        return Triple(px.toIntArray(), rows[0].length, rows.size)
    }

    private fun bounds(vararg rows: String) = image(*rows).let { (px, w, h) -> visibleBounds(px, w, h) }

    @Test fun `opaque art is untouched`() =
        assertEquals(Bounds(0, 0, 3, 2), bounds("rrr", "rrr"))

    @Test fun `clear bars above and below are trimmed`() =
        assertEquals(Bounds(0, 1, 4, 3), bounds("....", "rrrr", "rrrr", "...."))

    @Test fun `clear bars at the sides are trimmed`() =
        assertEquals(Bounds(1, 0, 3, 2), bounds(".rr.", ".rr."))

    @Test fun `black bars are kept`() =
        assertEquals(Bounds(0, 0, 3, 3), bounds("kkk", "rrr", "kkk"))

    @Test fun `fully clear art has no bounds`() =
        assertNull(bounds("...", "..."))
}
