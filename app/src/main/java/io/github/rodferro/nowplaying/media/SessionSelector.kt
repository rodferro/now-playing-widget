package io.github.rodferro.nowplaying.media

const val DEEZER_PACKAGE = "deezer.android.app"

/**
 * Which session the widget shows. [sessions] is in getActiveSessions order (system priority);
 * [shownPackage] is the player the widget shows now (saved with the last state).
 * A session [isStopped] when its state is NONE, STOPPED or ERROR. Audible, swiped away in
 * Recents, keeps its session and title but goes to NONE, while a paused player reports PAUSED.
 * Stopped sessions are never picked.
 *  1. Deezer, if it is playing.
 *  2. Else the first session that is playing (e.g. Audible after Deezer paused for it).
 *  3. Else the player already shown, if its session still exists: when everything is
 *     paused, the widget keeps the last player that played.
 *  4. Else Deezer, even paused.
 *  5. Else the first session.
 *  6. null (Idle) when no session is left that isn't stopped.
 */
fun <T> selectSession(
    sessions: List<T>,
    packageOf: (T) -> String,
    isPlaying: (T) -> Boolean,
    shownPackage: String? = null,
    isStopped: (T) -> Boolean = { false },
): T? {
    val live = sessions.filterNot(isStopped)
    val deezer = live.firstOrNull { packageOf(it) == DEEZER_PACKAGE }
    return deezer?.takeIf(isPlaying)
        ?: live.firstOrNull(isPlaying)
        ?: shownPackage?.let { shown -> live.firstOrNull { packageOf(it) == shown } }
        ?: deezer
        ?: live.firstOrNull()
}
