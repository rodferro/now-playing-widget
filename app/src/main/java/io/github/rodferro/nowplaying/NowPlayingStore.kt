package io.github.rodferro.nowplaying

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.content.edit
import io.github.rodferro.nowplaying.media.NowPlaying
import io.github.rodferro.nowplaying.media.PlayState
import java.io.File

/** Saves the last NowPlaying so a process restart redraws the last track, not an empty widget. */
class NowPlayingStore(context: Context) {
    private val prefs = context.getSharedPreferences("now_playing", Context.MODE_PRIVATE)
    private val artFile = File(context.filesDir, "art.png")
    private var savedArt: Bitmap? = null

    fun load(): NowPlaying? {
        val status = prefs.getString(K_STATUS, null)?.let { runCatching { NowPlaying.Status.valueOf(it) }.getOrNull() }
            ?: return null
        val art = if (artFile.exists()) BitmapFactory.decodeFile(artFile.path) else null
        savedArt = art
        return NowPlaying(
            status = status,
            packageName = prefs.getString(K_PACKAGE, null),
            title = prefs.getString(K_TITLE, null),
            artist = prefs.getString(K_ARTIST, null),
            album = prefs.getString(K_ALBUM, null),
            art = art,
            playState = prefs.getString(K_PLAY_STATE, null)
                ?.let { runCatching { PlayState.valueOf(it) }.getOrNull() } ?: PlayState.STOPPED,
            positionMs = prefs.getLong(K_POSITION, 0),
            positionUpdatedAt = prefs.getLong(K_POSITION_AT, 0),
            durationMs = prefs.getLong(K_DURATION, 0),
            actions = prefs.getLong(K_ACTIONS, 0),
        )
    }

    fun save(np: NowPlaying) {
        prefs.edit {
            putString(K_STATUS, np.status.name)
            putString(K_PACKAGE, np.packageName)
            putString(K_TITLE, np.title)
            putString(K_ARTIST, np.artist)
            putString(K_ALBUM, np.album)
            putString(K_PLAY_STATE, np.playState.name)
            putLong(K_POSITION, np.positionMs)
            putLong(K_POSITION_AT, np.positionUpdatedAt)
            putLong(K_DURATION, np.durationMs)
            putLong(K_ACTIONS, np.actions)
        }
        // Art only changes per track; skip the PNG write on pause/play updates.
        if (np.art !== savedArt) {
            savedArt = np.art
            if (np.art == null) artFile.delete()
            else artFile.outputStream().use { np.art.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private companion object {
        const val K_STATUS = "status"
        const val K_PACKAGE = "package"
        const val K_TITLE = "title"
        const val K_ARTIST = "artist"
        const val K_ALBUM = "album"
        const val K_PLAY_STATE = "play_state"
        const val K_POSITION = "position"
        const val K_POSITION_AT = "position_at"
        const val K_DURATION = "duration"
        const val K_ACTIONS = "actions"
    }
}
