package io.github.rodferro.nowplaying.widget

import android.content.res.Configuration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The parts of the configuration the layout depends on. The layout reads them from resources,
 * which Compose can't observe, so a change bumps [generation] and the widget recomposes in full.
 */
data class DisplayKey(val fontScale: Float, val night: Int, val locales: String) {
    companion object {
        fun of(config: Configuration) = DisplayKey(
            fontScale = config.fontScale,
            night = config.uiMode and Configuration.UI_MODE_NIGHT_MASK,
            locales = config.locales.toLanguageTags(),
        )
    }
}

object DisplayConfig {
    private val _generation = MutableStateFlow(0)
    val generation: StateFlow<Int> = _generation.asStateFlow()

    fun changed() {
        _generation.value++
    }
}
