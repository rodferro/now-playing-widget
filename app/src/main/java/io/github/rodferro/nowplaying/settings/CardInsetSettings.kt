package io.github.rodferro.nowplaying.settings

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.glance.appwidget.updateAll
import io.github.rodferro.nowplaying.widget.NowPlayingWidget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Transparent space around the widget's card, in dp: [h] left and right, [v] top and bottom. */
data class CardInset(val h: Int, val v: Int) {
    /** Within the slider ranges. */
    fun clamped() = CardInset(h.coerceIn(CardInsetSettings.H_RANGE), v.coerceIn(CardInsetSettings.V_RANGE))

    companion object {
        /**
         * Tuned on the S25+ against the calendar and weather widgets: 14dp puts the side edges
         * on theirs; 27dp makes the card as tall as their 2-row cards with the same gap between
         * rows as between columns. The only place these defaults live.
         */
        val Default = CardInset(h = 14, v = 27)
    }
}

private val Context.settings by preferencesDataStore(name = "settings")

/** The per-device card inset: set from the setup screen's sliders, or over adb in debug builds. */
object CardInsetSettings {
    val H_RANGE = 0..40
    val V_RANGE = 0..60

    private val KEY_H = intPreferencesKey("inset_h_dp")
    private val KEY_V = intPreferencesKey("inset_v_dp")

    fun flow(context: Context): Flow<CardInset> = context.applicationContext.settings.data
        .map { CardInset(it[KEY_H] ?: CardInset.Default.h, it[KEY_V] ?: CardInset.Default.v).clamped() }
        .distinctUntilChanged()

    /** Saves [inset] (clamped to the ranges) and redraws every placed widget. Returns what was saved. */
    suspend fun set(context: Context, inset: CardInset): CardInset {
        val value = inset.clamped()
        context.applicationContext.settings.edit {
            it[KEY_H] = value.h
            it[KEY_V] = value.v
        }
        Log.i("NowPlaying", "Card inset set to h=${value.h} v=${value.v} dp")
        NowPlayingWidget().updateAll(context.applicationContext)
        return value
    }
}
