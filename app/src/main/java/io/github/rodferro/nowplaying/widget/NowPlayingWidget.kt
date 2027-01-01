package io.github.rodferro.nowplaying.widget

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.glance.GlanceId
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import io.github.rodferro.nowplaying.NowPlayingRepository
import io.github.rodferro.nowplaying.settings.CardInsetSettings
import kotlinx.coroutines.flow.first

class NowPlayingWidget : GlanceAppWidget() {

    /**
     * Exact size: One UI's 4x2 is far taller than the 110dp minimum (430x272dp on the S25+),
     * so the layout sizes the cover from the real widget size.
     */
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // Read the inset before the first layout, so it never draws once with the defaults.
        val insets = CardInsetSettings.flow(context)
        val initialInset = insets.first()
        provideContent {
            val inset by insets.collectAsState(initialInset)
            // No access check here: the system's lags a grant or revoke by seconds, and a
            // redraw during that window would stick. The listener keeps the state right.
            val nowPlaying by NowPlayingRepository.state.collectAsState()
            // A new generation (font size, dark mode, language) recomposes everything.
            val display by DisplayConfig.generation.collectAsState()
            key(display) {
                CompositionLocalProvider(LocalCardInset provides inset) {
                    GlanceTheme {
                        NowPlayingContent(nowPlaying)
                    }
                }
            }
        }
    }
}
