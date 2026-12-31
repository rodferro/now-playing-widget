package io.github.rodferro.nowplaying

import android.app.Application
import android.content.res.Configuration
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import androidx.glance.appwidget.updateAll
import io.github.rodferro.nowplaying.media.NowPlaying
import io.github.rodferro.nowplaying.media.SessionListenerService
import io.github.rodferro.nowplaying.media.hasNotificationAccess
import io.github.rodferro.nowplaying.widget.NowPlayingWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

class NowPlayingApp : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        val store = NowPlayingStore(this)
        // A saved track can outlive access revoked while the process was dead.
        store.load()?.let { saved ->
            NowPlayingRepository.update(if (hasNotificationAccess(this)) saved else NowPlaying.NoAccess)
        }

        watchAccess()
        // The system normally binds the listener on its own; if it hasn't shortly after the
        // process starts, ask for it.
        Handler(Looper.getMainLooper()).postDelayed({
            SessionListenerService.ensureBound(this, "app start")
        }, START_BIND_CHECK_MS)

        // Every change: save it, then redraw every placed widget.
        scope.launch {
            NowPlayingRepository.state.drop(1).conflate().collect { np ->
                store.save(np)
                NowPlayingWidget().updateAll(this@NowPlayingApp)
            }
        }
    }

    /** The layout reads the font scale, so a font size change needs a redraw. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        scope.launch { NowPlayingWidget().updateAll(this@NowPlayingApp) }
    }

    /**
     * Revoking access unbinds the listener before the setting is written, so the listener
     * can't tell. Watching the setting itself catches the change whatever the order.
     */
    private fun watchAccess() {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val granted = hasNotificationAccess(this@NowPlayingApp)
                Log.i("NowPlaying", "Listener setting changed, access=$granted")
                // Ignore a late "revoked" that lands after the listener already reconnected.
                if (!granted && !SessionListenerService.connected) {
                    Log.i("NowPlaying", "Notification access revoked")
                    NowPlayingRepository.update(NowPlaying.NoAccess)
                }
            }
        }
        contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(ENABLED_LISTENERS), false, observer,
        )
    }

    private companion object {
        /** Settings.Secure.ENABLED_NOTIFICATION_LISTENERS, which is hidden from the SDK. */
        const val ENABLED_LISTENERS = "enabled_notification_listeners"
        const val START_BIND_CHECK_MS = 3_000L
    }
}
