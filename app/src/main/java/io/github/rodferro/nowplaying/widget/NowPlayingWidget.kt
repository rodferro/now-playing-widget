package io.github.rodferro.nowplaying.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.glance.GlanceId
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import io.github.rodferro.nowplaying.NowPlayingRepository

class NowPlayingWidget : GlanceAppWidget() {

    /**
     * Exact size: One UI's 4x2 is far taller than the 110dp minimum (430x272dp on the S25+),
     * so the layout sizes the cover from the real widget size.
     */
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            // No access check here: the system's lags a grant or revoke by seconds, and a
            // redraw during that window would stick. The listener keeps the state right.
            val nowPlaying by NowPlayingRepository.state.collectAsState()
            GlanceTheme {
                NowPlayingContent(nowPlaying)
            }
        }
    }
}
