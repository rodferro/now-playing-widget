package io.github.rodferro.nowplaying.media

const val DEEZER_PACKAGE = "deezer.android.app"

/**
 * The spec's selection rule. [sessions] is in getActiveSessions order (system priority).
 *  1. Deezer's session always wins.
 *  2. Else the first session that is playing.
 *  3. Else the first session.
 *  4. null (Idle) only when there is no session at all.
 */
fun <T> selectSession(
    sessions: List<T>,
    packageOf: (T) -> String,
    isPlaying: (T) -> Boolean,
): T? =
    sessions.firstOrNull { packageOf(it) == DEEZER_PACKAGE }
        ?: sessions.firstOrNull(isPlaying)
        ?: sessions.firstOrNull()
