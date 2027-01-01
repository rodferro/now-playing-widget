package io.github.rodferro.nowplaying.media

import android.content.ComponentCallbacks
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.util.Log
import androidx.glance.appwidget.updateAll
import androidx.palette.graphics.Palette
import io.github.rodferro.nowplaying.NowPlayingRepository
import io.github.rodferro.nowplaying.colors.CardColors
import io.github.rodferro.nowplaying.colors.Swatches
import io.github.rodferro.nowplaying.colors.cardColorsFrom
import io.github.rodferro.nowplaying.widget.DisplayConfig
import io.github.rodferro.nowplaying.widget.DisplayKey
import io.github.rodferro.nowplaying.widget.NowPlayingWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The app's long-lived anchor. Notification access lets it read every active media session;
 * it watches all of them (so a non-Deezer player starting to play can win the selection) and
 * publishes the chosen one to [NowPlayingRepository].
 */
class SessionListenerService : NotificationListenerService() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var sessionManager: MediaSessionManager
    private val component by lazy { ComponentName(this, SessionListenerService::class.java) }

    /** Callbacks currently registered, one per watched session (matched by sessionToken). */
    private val watched = mutableMapOf<MediaController, MediaController.Callback>()
    private var lastLoggedKey: String? = null

    /**
     * Last cover from metadata and its downscaled copy, so the art keeps its identity between
     * updates. Each metadata read returns a new Bitmap, so covers are compared by pixels: an
     * identity check made every colour pass republish a "new" cover, in an endless loop.
     */
    private var artSource: Bitmap? = null
    private var artScaled: Bitmap? = null
    /** Colours for [artScaled]; until a new cover's are ready, the previous track's stay. */
    private var artColors: CardColors? = NowPlayingRepository.state.value.colors
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        logSessions("Session list changed", controllers.orEmpty())
        watch(controllers.orEmpty())
    }

    /** Font size, dark mode or language changed: redraw once. The layout depends on all three. */
    private var displayKey: DisplayKey? = null
    private val configCallbacks = object : ComponentCallbacks {
        override fun onConfigurationChanged(newConfig: Configuration) {
            val key = DisplayKey.of(newConfig)
            if (key == displayKey) return
            Log.i(TAG, "Display changed ($displayKey -> $key): redrawing")
            displayKey = key
            DisplayConfig.changed()
            scope.launch { NowPlayingWidget().updateAll(applicationContext) }
        }

        @Deprecated("Deprecated in Java")
        override fun onLowMemory() = Unit
    }

    override fun onCreate() {
        super.onCreate()
        displayKey = DisplayKey.of(applicationContext.resources.configuration)
        applicationContext.registerComponentCallbacks(configCallbacks)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        connected = true
        Log.i(TAG, "Listener connected")
        sessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        try {
            sessionManager.addOnActiveSessionsChangedListener(sessionsChanged, component, handler)
            val sessions = sessionManager.getActiveSessions(component)
            logSessions("Sessions at connect", sessions)
            watch(sessions)
        } catch (e: SecurityException) {
            Log.w(TAG, "No notification access: ${e.message}")
            NowPlayingRepository.update(NowPlaying.NoAccess)
        }
    }

    override fun onListenerDisconnected() {
        Log.i(TAG, "Listener disconnected, requesting rebind")
        connected = false
        teardown()
        requestRebind(component)
        // With access still on the rebind lands almost at once. If it hasn't after a second,
        // access is gone: the system's own access check lags the unbind by ~10 s, so don't wait for it.
        val app = applicationContext
        handler.postDelayed({
            if (!connected) {
                Log.i(TAG, "Still disconnected after rebind request: showing No access")
                NowPlayingRepository.update(NowPlaying.NoAccess)
                // A slow or dropped rebind with access still on: keep asking for a while.
                startRetries(app)
            }
        }, REBIND_GRACE_MS)
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        applicationContext.unregisterComponentCallbacks(configCallbacks)
        scope.cancel()
        teardown()
        super.onDestroy()
    }

    private fun teardown() {
        if (::sessionManager.isInitialized) {
            sessionManager.removeOnActiveSessionsChangedListener(sessionsChanged)
        }
        watched.forEach { (controller, callback) -> controller.unregisterCallback(callback) }
        watched.clear()
    }

    /** Re-syncs callbacks with the current session list, then re-selects. */
    private fun watch(controllers: List<MediaController>) {
        val current = controllers.associateBy { it.sessionToken }
        // Drop sessions that went away.
        watched.keys.filter { it.sessionToken !in current }.forEach { gone ->
            watched.remove(gone)?.let { gone.unregisterCallback(it) }
        }
        // Add new ones.
        val known = watched.keys.map { it.sessionToken }.toSet()
        controllers.filter { it.sessionToken !in known }.forEach { controller ->
            val callback = object : MediaController.Callback() {
                override fun onMetadataChanged(metadata: MediaMetadata?) = refresh()
                override fun onPlaybackStateChanged(state: PlaybackState?) = refresh()
                override fun onSessionDestroyed() = sessionDestroyed(controller)
            }
            controller.registerCallback(callback, handler)
            watched[controller] = callback
        }
        refresh(controllers)
    }

    /**
     * The session can still be listed by getActiveSessions for a moment after it's destroyed, so
     * drop it explicitly: otherwise the widget could keep the closed player's last track if the
     * session-list change came late or not at all.
     */
    private fun sessionDestroyed(gone: MediaController) {
        watched.remove(gone)?.let { gone.unregisterCallback(it) }
        try {
            val sessions = sessionManager.getActiveSessions(component)
                .filter { it.sessionToken != gone.sessionToken }
            logSessions("Session destroyed: ${gone.packageName}; remaining", sessions)
            refresh(sessions)
        } catch (e: SecurityException) {
            Log.w(TAG, "Access revoked: ${e.message}")
            teardown()
            NowPlayingRepository.update(NowPlaying.NoAccess)
        }
    }

    private fun refresh() {
        try {
            refresh(sessionManager.getActiveSessions(component))
        } catch (e: SecurityException) {
            Log.w(TAG, "Access revoked: ${e.message}")
            teardown()
            NowPlayingRepository.update(NowPlaying.NoAccess)
        }
    }

    private fun refresh(controllers: List<MediaController>) {
        val chosen = selectSession(
            controllers,
            packageOf = { it.packageName },
            isPlaying = { mapPlayState(it.playbackState?.state) == PlayState.PLAYING },
            shownPackage = NowPlayingRepository.state.value.packageName,
            isStopped = MediaController::isStopped,
        )
        if (chosen == null) {
            if (lastLoggedKey != IDLE_KEY) {
                lastLoggedKey = IDLE_KEY
                Log.i(TAG, "Now showing Idle (${controllers.size} sessions, none playing or paused)")
            }
            NowPlayingRepository.update(NowPlaying.Idle)
            return
        }
        logTrack(chosen)
        NowPlayingRepository.update(chosen.toNowPlaying())
    }

    private fun MediaController.toNowPlaying(): NowPlaying {
        val md = metadata
        val ps = playbackState
        return NowPlaying(
            status = NowPlaying.Status.ACTIVE,
            packageName = packageName,
            title = md?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE),
            artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST),
            album = md?.getString(MediaMetadata.METADATA_KEY_ALBUM),
            art = md?.art(),
            playState = mapPlayState(ps?.state),
            positionMs = ps?.position ?: 0,
            positionUpdatedAt = ps?.lastPositionUpdateTime ?: 0,
            durationMs = md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0,
            actions = ps?.actions ?: 0,
            colors = artColors,
        )
    }

    /** Cover downscaled to what the widget draws, so the RemoteViews bitmap limit is never hit. */
    private fun MediaMetadata.art(): Bitmap? {
        val source = getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: getBitmap(MediaMetadata.METADATA_KEY_ART)
        if (!sameCover(source, artSource)) {
            artSource = source
            val scaled = source?.trimmed()?.downscaled(MAX_ART_PX)
            artScaled = scaled
            if (scaled == null) artColors = null else computeColors(scaled)
        }
        return artScaled
    }

    /** Once per cover, off the main thread; republishes when done if the cover is still current. */
    private fun computeColors(art: Bitmap) {
        scope.launch {
            val colors = withContext(Dispatchers.Default) {
                val p = Palette.from(art).maximumColorCount(16).generate()
                cardColorsFrom(
                    Swatches(
                        vibrant = p.vibrantSwatch?.rgb,
                        lightVibrant = p.lightVibrantSwatch?.rgb,
                        darkVibrant = p.darkVibrantSwatch?.rgb,
                        muted = p.mutedSwatch?.rgb,
                        lightMuted = p.lightMutedSwatch?.rgb,
                        darkMuted = p.darkMutedSwatch?.rgb,
                        dominant = p.dominantSwatch?.rgb,
                    )
                )
            }
            if (artScaled === art) {
                artColors = colors
                refresh()
            }
        }
    }

    private fun sameCover(a: Bitmap?, b: Bitmap?): Boolean =
        a === b || (a != null && b != null && a.sameAs(b))

    /** Without fully transparent edge rows and columns (see [visibleBounds]). */
    private fun Bitmap.trimmed(): Bitmap {
        if (!hasAlpha()) return this
        val px = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }
        val b = visibleBounds(px, width, height) ?: return this
        if (b.left == 0 && b.top == 0 && b.right == width && b.bottom == height) return this
        return Bitmap.createBitmap(this, b.left, b.top, b.right - b.left, b.bottom - b.top)
    }

    private fun Bitmap.downscaled(maxPx: Int): Bitmap {
        val longest = maxOf(width, height)
        if (longest <= maxPx) return this
        val scale = maxPx.toFloat() / longest
        return Bitmap.createScaledBitmap(this, (width * scale).toInt(), (height * scale).toInt(), true)
    }

    /** Debug: every session list change, with each package and its playback state. */
    private fun logSessions(reason: String, sessions: List<MediaController>) {
        val time = java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.ROOT).format(java.util.Date())
        val list = sessions.joinToString { "${it.packageName}=${stateName(it.playbackState?.state)}" }
        Log.i(TAG, "$time $reason (${sessions.size}): ${list.ifEmpty { "none" }}")
    }

    private fun stateName(state: Int?): String = when (state) {
        null -> "null"
        PlaybackState.STATE_NONE -> "NONE"
        PlaybackState.STATE_STOPPED -> "STOPPED"
        PlaybackState.STATE_PAUSED -> "PAUSED"
        PlaybackState.STATE_PLAYING -> "PLAYING"
        PlaybackState.STATE_BUFFERING -> "BUFFERING"
        PlaybackState.STATE_ERROR -> "ERROR"
        PlaybackState.STATE_CONNECTING -> "CONNECTING"
        else -> "STATE_$state"
    }

    /** One line per player, track or state change. Filter with: adb logcat -s NowPlaying */
    private fun logTrack(c: MediaController) {
        val title = c.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
        val key = "${c.packageName}|$title|${c.playbackState?.state}"
        if (key == lastLoggedKey) return
        lastLoggedKey = key
        Log.i(TAG, "Now showing package=${c.packageName} title=$title state=${c.playbackState?.state} " +
            "actions=0x${java.lang.Long.toHexString(c.playbackState?.actions ?: 0)}")
    }

    companion object {
        private const val TAG = "NowPlaying"
        private const val MAX_ART_PX = 512
        private const val REBIND_GRACE_MS = 1_000L
        private const val IDLE_KEY = "idle"

        private val mainHandler = Handler(Looper.getMainLooper())
        private var retry: RebindRetry? = null

        /** Shared across service instances: a rebind creates a new one. */
        @Volatile var connected = false
            private set

        /**
         * Asks the system to bind the listener if access is on but it isn't connected, for
         * example after the process was killed and restarted by a widget update.
         */
        fun ensureBound(context: Context, reason: String) {
            if (connected || !hasNotificationAccess(context)) return
            Log.i(TAG, "Listener not connected ($reason): requesting rebind")
            NotificationListenerService.requestRebind(ComponentName(context, SessionListenerService::class.java))
        }

        private fun startRetries(context: Context) {
            val r = retry ?: RebindRetry(
                schedule = { delay, block -> mainHandler.postDelayed(block, delay) },
                shouldRetry = { !connected && hasNotificationAccess(context) },
                rebind = { attempt ->
                    Log.i(TAG, "Rebind retry $attempt")
                    NotificationListenerService.requestRebind(
                        ComponentName(context, SessionListenerService::class.java))
                },
            ).also { retry = it }
            r.start()
        }
    }
}
