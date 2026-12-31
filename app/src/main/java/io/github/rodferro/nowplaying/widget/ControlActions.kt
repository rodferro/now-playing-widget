package io.github.rodferro.nowplaying.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import io.github.rodferro.nowplaying.media.PlayState
import io.github.rodferro.nowplaying.media.currentController
import io.github.rodferro.nowplaying.media.mapPlayState

class PlayPauseAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val controller = currentController(context) ?: return
        // Decide from the player's live state, not the possibly stale widget.
        if (mapPlayState(controller.playbackState?.state) == PlayState.PLAYING) {
            controller.transportControls.pause()
        } else {
            controller.transportControls.play()
        }
    }
}

class NextAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        currentController(context)?.transportControls?.skipToNext()
    }
}

class PreviousAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        currentController(context)?.transportControls?.skipToPrevious()
    }
}
