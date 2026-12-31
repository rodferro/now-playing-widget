package io.github.rodferro.nowplaying.media

import android.graphics.Bitmap
import android.media.session.PlaybackState
import io.github.rodferro.nowplaying.colors.CardColors

/** What the widget shows. Built from the chosen media session, or one of the empty states. */
data class NowPlaying(
    val status: Status,
    val packageName: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val art: Bitmap? = null,
    val playState: PlayState = PlayState.STOPPED,
    /** Position in ms as of [positionUpdatedAt] (elapsedRealtime). Not ticked: see spec. */
    val positionMs: Long = 0,
    val positionUpdatedAt: Long = 0,
    val durationMs: Long = 0,
    /** PlaybackState.actions bitmask, so disabled controls can be drawn disabled. */
    val actions: Long = 0,
    /** Colours from the cover; null means dynamic (wallpaper) colour. */
    val colors: CardColors? = null,
) {
    enum class Status { NO_ACCESS, IDLE, ACTIVE }

    /** True when the player currently allows [action] (a PlaybackState.ACTION_* flag). */
    fun can(action: Long): Boolean = actions and action != 0L

    val canPrevious get() = can(PlaybackState.ACTION_SKIP_TO_PREVIOUS)
    val canNext get() = can(PlaybackState.ACTION_SKIP_TO_NEXT)

    /** Play/pause is disabled while buffering, or when the player allows neither. */
    val canPlayPause: Boolean
        get() = playState != PlayState.BUFFERING &&
            (can(PlaybackState.ACTION_PLAY_PAUSE) ||
                can(if (playState == PlayState.PLAYING) PlaybackState.ACTION_PAUSE else PlaybackState.ACTION_PLAY))

    companion object {
        val NoAccess = NowPlaying(Status.NO_ACCESS)
        val Idle = NowPlaying(Status.IDLE)
    }
}

enum class PlayState { PLAYING, PAUSED, BUFFERING, STOPPED }

/** Maps PlaybackState.state to the widget's four play states. */
fun mapPlayState(state: Int?): PlayState = when (state) {
    PlaybackState.STATE_PLAYING,
    PlaybackState.STATE_FAST_FORWARDING,
    PlaybackState.STATE_REWINDING -> PlayState.PLAYING

    PlaybackState.STATE_BUFFERING,
    PlaybackState.STATE_CONNECTING,
    PlaybackState.STATE_SKIPPING_TO_NEXT,
    PlaybackState.STATE_SKIPPING_TO_PREVIOUS,
    PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM -> PlayState.BUFFERING

    PlaybackState.STATE_PAUSED -> PlayState.PAUSED

    else -> PlayState.STOPPED // NONE, STOPPED, ERROR, null
}
