package io.github.rodferro.nowplaying.media

import android.content.ComponentName
import android.content.Context
import android.app.NotificationManager
import android.media.session.MediaController
import android.media.session.MediaSessionManager

/** Asks NotificationManagerService directly; the settings string can lag behind it. */
fun hasNotificationAccess(context: Context): Boolean =
    context.getSystemService(NotificationManager::class.java)
        .isNotificationListenerAccessGranted(ComponentName(context, SessionListenerService::class.java))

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
    )
} catch (e: SecurityException) {
    null
}
