package io.github.rodferro.nowplaying

import io.github.rodferro.nowplaying.media.NowPlaying
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-process singleton: the listener service, widget callbacks and setup screen share the
 * default process. [NowPlayingApp] seeds it from [NowPlayingStore] and saves every change.
 */
object NowPlayingRepository {
    private val _state = MutableStateFlow(NowPlaying.Idle)
    val state: StateFlow<NowPlaying> = _state.asStateFlow()

    fun update(value: NowPlaying) {
        _state.value = value
    }
}
