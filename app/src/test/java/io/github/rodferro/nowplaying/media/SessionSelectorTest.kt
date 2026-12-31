package io.github.rodferro.nowplaying.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionSelectorTest {
    private data class S(val pkg: String, val playing: Boolean)

    private fun pick(vararg s: S) = selectSession(s.toList(), { it.pkg }, { it.playing })

    @Test fun `no sessions is idle`() = assertNull(pick())

    @Test fun `deezer wins even when paused and another player is playing`() =
        assertEquals(S(DEEZER_PACKAGE, false), pick(S("com.spotify.music", true), S(DEEZER_PACKAGE, false)))

    @Test fun `without deezer a playing session beats a paused one`() =
        assertEquals(S("b", true), pick(S("a", false), S("b", true)))

    @Test fun `without deezer and nothing playing take the first by system order`() =
        assertEquals(S("a", false), pick(S("a", false), S("b", false)))
}
