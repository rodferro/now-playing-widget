package io.github.rodferro.nowplaying.media

const val DEEZER_PACKAGE = "deezer.android.app"

/**
 * Which session the widget shows. [sessions] is in getActiveSessions order (system priority).
 *  1. Deezer, if it is playing.
 *  2. Else the first session that is playing (e.g. Audible after Deezer paused for it).
 *  3. Else Deezer, even paused: it stays the default when nothing plays.
 *  4. Else the first session.
 *  5. null (Idle) only when there is no session at all.
 */
fun <T> selectSession(
    sessions: List<T>,
    packageOf: (T) -> String,
    isPlaying: (T) -> Boolean,
): T? {
    val deezer = sessions.firstOrNull { packageOf(it) == DEEZER_PACKAGE }
    return deezer?.takeIf(isPlaying)
        ?: sessions.firstOrNull(isPlaying)
        ?: deezer
        ?: sessions.firstOrNull()
}
