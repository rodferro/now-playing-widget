package io.github.rodferro.nowplaying.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionSelectorTest {
    private data class S(val pkg: String, val playing: Boolean)

    private fun pick(vararg s: S) = selectSession(s.toList(), { it.pkg }, { it.playing })

    @Test fun `no sessions is idle`() = assertNull(pick())

    @Test fun `playing deezer wins over another playing player`() =
        assertEquals(S(DEEZER_PACKAGE, true), pick(S("com.audible.application", true), S(DEEZER_PACKAGE, true)))

    // The bug: Deezer pauses when Audible starts, and the widget kept showing Deezer.
    @Test fun `a playing player wins over paused deezer`() =
        assertEquals(S("com.audible.application", true), pick(S(DEEZER_PACKAGE, false), S("com.audible.application", true)))

    @Test fun `paused deezer wins when nothing is playing`() =
        assertEquals(S(DEEZER_PACKAGE, false), pick(S("com.audible.application", false), S(DEEZER_PACKAGE, false)))

    @Test fun `without deezer a playing session beats a paused one`() =
        assertEquals(S("b", true), pick(S("a", false), S("b", true)))

    @Test fun `without deezer and nothing playing take the first by system order`() =
        assertEquals(S("a", false), pick(S("a", false), S("b", false)))
}
