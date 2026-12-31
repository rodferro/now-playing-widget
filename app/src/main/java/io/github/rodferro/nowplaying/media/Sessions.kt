package io.github.rodferro.nowplaying.media

import android.content.ComponentName
import android.content.Context
import android.app.NotificationManager
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import io.github.rodferro.nowplaying.NowPlayingRepository

/** Asks NotificationManagerService directly; the settings string can lag behind it. */
fun hasNotificationAccess(context: Context): Boolean =
    context.getSystemService(NotificationManager::class.java)
        .isNotificationListenerAccessGranted(ComponentName(context, SessionListenerService::class.java))

/** NONE, STOPPED or ERROR (or no state), e.g. Audible after it's swiped away in Recents. */
fun MediaController.isStopped(): Boolean = mapPlayState(playbackState?.state) == PlayState.STOPPED

/**
 * The session the widget is showing, looked up fresh (same rule as the listener), so control
 * taps work even if the listener hasn't reconnected yet. null without access or sessions.
 */
fun currentController(context: Context): MediaController? = try {
    val manager = context.getSystemService(MediaSessionManager::class.java)
    val sessions = manager.getActiveSessions(ComponentName(context, SessionListenerService::class.java))
    selectSession(
        sessions,
        packageOf = { it.packageName },
        isPlaying = { mapPlayState(it.playbackState?.state) == PlayState.PLAYING },
        shownPackage = NowPlayingRepository.state.value.packageName,
        isStopped = MediaController::isStopped,
    )
} catch (e: SecurityException) {
    null
}
