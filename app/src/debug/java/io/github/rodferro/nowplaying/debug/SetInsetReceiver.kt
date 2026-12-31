package io.github.rodferro.nowplaying.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.rodferro.nowplaying.settings.CardInset
import io.github.rodferro.nowplaying.settings.CardInsetSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Debug only. Sets the card inset, clamped to the slider ranges; a missing extra keeps its value:
 *   adb shell am broadcast -a io.github.rodferro.nowplaying.SET_INSET \
 *       -p io.github.rodferro.nowplaying --ei h 14 --ei v 27
 */
class SetInsetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val current = CardInsetSettings.flow(context).first()
                val saved = CardInsetSettings.set(
                    context,
                    CardInset(intent.getIntExtra("h", current.h), intent.getIntExtra("v", current.v)),
                )
                pending.resultData = "h=${saved.h} v=${saved.v}"
            } finally {
                pending.finish()
            }
        }
    }
}
