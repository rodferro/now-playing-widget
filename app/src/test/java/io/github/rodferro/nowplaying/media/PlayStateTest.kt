package io.github.rodferro.nowplaying.media

import android.media.session.PlaybackState
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayStateTest {
    @Test fun playing() {
        assertEquals(PlayState.PLAYING, mapPlayState(PlaybackState.STATE_PLAYING))
        assertEquals(PlayState.PLAYING, mapPlayState(PlaybackState.STATE_FAST_FORWARDING))
    }

    @Test fun paused() = assertEquals(PlayState.PAUSED, mapPlayState(PlaybackState.STATE_PAUSED))

    @Test fun buffering() {
        assertEquals(PlayState.BUFFERING, mapPlayState(PlaybackState.STATE_BUFFERING))
        assertEquals(PlayState.BUFFERING, mapPlayState(PlaybackState.STATE_SKIPPING_TO_NEXT))
        assertEquals(PlayState.BUFFERING, mapPlayState(PlaybackState.STATE_CONNECTING))
    }

    @Test fun stopped() {
        assertEquals(PlayState.STOPPED, mapPlayState(null))
        assertEquals(PlayState.STOPPED, mapPlayState(PlaybackState.STATE_NONE))
        assertEquals(PlayState.STOPPED, mapPlayState(PlaybackState.STATE_ERROR))
    }
}
