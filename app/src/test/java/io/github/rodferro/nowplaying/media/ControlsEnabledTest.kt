package io.github.rodferro.nowplaying.media

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Uses Deezer's real actions values from the M1 log. */
class ControlsEnabledTest {
    private fun np(actions: Long, state: PlayState) =
        NowPlaying(NowPlaying.Status.ACTIVE, actions = actions, playState = state)

    @Test fun `deezer normal track allows all three`() {
        val n = np(0x3ed32, PlayState.PLAYING)
        assertTrue(n.canPrevious); assertTrue(n.canNext); assertTrue(n.canPlayPause)
    }

    @Test fun `deezer 0x3ed22 disables previous only`() {
        val n = np(0x3ed22, PlayState.PLAYING)
        assertFalse(n.canPrevious); assertTrue(n.canNext); assertTrue(n.canPlayPause)
    }

    @Test fun `buffering disables play pause`() =
        assertFalse(np(0x3ed32, PlayState.BUFFERING).canPlayPause)

    @Test fun `empty session with no actions disables everything`() {
        val n = np(0, PlayState.STOPPED)
        assertFalse(n.canPrevious); assertFalse(n.canNext); assertFalse(n.canPlayPause)
    }
}
