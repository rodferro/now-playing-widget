package io.github.rodferro.nowplaying.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionSelectorTest {
    private data class S(val pkg: String, val playing: Boolean, val stopped: Boolean = false)

    private fun pick(vararg s: S, shown: String? = null) =
        selectSession(s.toList(), { it.pkg }, { it.playing }, shown, { it.stopped })

    private val audible = "com.audible.application"

    @Test fun `no sessions is idle`() = assertNull(pick())

    @Test fun `playing deezer wins over another playing player`() =
        assertEquals(S(DEEZER_PACKAGE, true), pick(S("com.audible.application", true), S(DEEZER_PACKAGE, true)))

    // The bug: Deezer pauses when Audible starts, and the widget kept showing Deezer.
    @Test fun `a playing player wins over paused deezer`() =
        assertEquals(S("com.audible.application", true), pick(S(DEEZER_PACKAGE, false), S("com.audible.application", true)))

    @Test fun `paused deezer wins when nothing is playing and nothing was shown`() =
        assertEquals(S(DEEZER_PACKAGE, false), pick(S(audible, false), S(DEEZER_PACKAGE, false)))

    @Test fun `when everything pauses the shown player stays`() =
        assertEquals(S(audible, false), pick(S(DEEZER_PACKAGE, false), S(audible, false), shown = audible))

    @Test fun `shown player whose session is gone falls back to deezer`() =
        assertEquals(S(DEEZER_PACKAGE, false), pick(S(DEEZER_PACKAGE, false), shown = audible))

    // Seen on the S25+: swiped away in Recents, Audible keeps its session and title, state NONE.
    @Test fun `shown player swiped away falls back to paused deezer`() =
        assertEquals(
            S(DEEZER_PACKAGE, false),
            pick(S(audible, false, stopped = true), S(DEEZER_PACKAGE, false), shown = audible),
        )

    @Test fun `only stopped sessions left means idle`() =
        assertNull(pick(S(audible, false, stopped = true), shown = audible))

    @Test fun `a playing player still beats the shown paused one`() =
        assertEquals(S(DEEZER_PACKAGE, true), pick(S(audible, false), S(DEEZER_PACKAGE, true), shown = audible))

    @Test fun `without deezer a playing session beats a paused one`() =
        assertEquals(S("b", true), pick(S("a", false), S("b", true)))

    @Test fun `without deezer and nothing playing take the first by system order`() =
        assertEquals(S("a", false), pick(S("a", false), S("b", false)))
}
