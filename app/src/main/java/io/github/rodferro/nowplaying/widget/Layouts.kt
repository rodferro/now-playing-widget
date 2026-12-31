package io.github.rodferro.nowplaying.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.glance.Button
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.github.rodferro.nowplaying.R
import io.github.rodferro.nowplaying.media.DEEZER_PACKAGE
import io.github.rodferro.nowplaying.media.NowPlaying
import io.github.rodferro.nowplaying.media.PlayState
import io.github.rodferro.nowplaying.setup.SetupActivity

private val PADDING = 7.dp
private val MIN_COVER = 96.dp
private val COVER_RADIUS = 12.dp

/**
 * Cover side: as tall as the widget allows, at least 96dp, at most 42% of the width so the
 * text keeps room. The text column takes the same height, so title and controls line up with it.
 */
@Composable
private fun coverSide(): Dp {
    val size = LocalSize.current
    return (size.height - PADDING * 2)
        .coerceAtMost(size.width * 0.42f)
        .coerceAtLeast(MIN_COVER)
}

@Composable
fun NowPlayingContent(np: NowPlaying) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(android.R.dimen.system_app_widget_background_radius)
            .padding(PADDING),
        contentAlignment = Alignment.CenterStart,
    ) {
        when (np.status) {
            NowPlaying.Status.ACTIVE -> ActiveLayout(np)
            NowPlaying.Status.IDLE -> IdleLayout()
            NowPlaying.Status.NO_ACCESS -> NoAccessLayout()
        }
    }
}

/** Playing, paused or buffering: cover at the start, text beside it, controls under the text. */
@Composable
private fun ActiveLayout(np: NowPlaying) {
    val context = LocalContext.current
    val open = np.packageName?.let { openAppAction(context, it) }
    val side = coverSide()

    // Cover top = title top, cover bottom = controls bottom; the row is centred in the widget.
    Row(GlanceModifier.fillMaxWidth().height(side), verticalAlignment = Alignment.Top) {
        Cover(np, side, GlanceModifier.clickableIf(open))
        Spacer(GlanceModifier.width(12.dp))
        Column(GlanceModifier.defaultWeight().fillMaxHeight()) {
            Column(GlanceModifier.fillMaxWidth().defaultWeight().clickableIf(open)) {
                Text(
                    text = np.title.orEmpty(),
                    maxLines = 2,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
                Text(
                    text = np.artist.orEmpty(),
                    maxLines = 1,
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 15.sp),
                )
            }
            Controls(np)
        }
    }
}

@Composable
private fun Cover(np: NowPlaying, side: Dp, modifier: GlanceModifier) {
    val base = modifier.size(side).cornerRadius(COVER_RADIUS)
    val art = np.art
    if (art != null) {
        Image(
            provider = ImageProvider(art),
            contentDescription = "Cover art",
            contentScale = ContentScale.Crop,
            modifier = base,
        )
    } else {
        Box(base.background(GlanceTheme.colors.secondaryContainer)) {}
    }
}

@Composable
private fun Controls(np: NowPlaying) {
    val playing = np.playState == PlayState.PLAYING
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ControlButton(R.drawable.ic_skip_previous, "Previous", np.canPrevious, actionRunCallback<PreviousAction>())
        Spacer(GlanceModifier.width(12.dp))
        ControlButton(
            icon = if (playing) R.drawable.ic_pause else R.drawable.ic_play,
            description = if (playing) "Pause" else "Play",
            enabled = np.canPlayPause,
            action = actionRunCallback<PlayPauseAction>(),
            size = 48.dp,
            prominent = true,
        )
        Spacer(GlanceModifier.width(12.dp))
        ControlButton(R.drawable.ic_skip_next, "Next", np.canNext, actionRunCallback<NextAction>())
    }
}

/** Disabled controls stay in place, drawn in the outline colour and not clickable. */
@Composable
private fun ControlButton(
    icon: Int,
    description: String,
    enabled: Boolean,
    action: Action,
    size: Dp = 40.dp,
    prominent: Boolean = false,
) {
    val colors = GlanceTheme.colors
    val tint: ColorProvider = when {
        !enabled -> colors.outline
        prominent -> colors.onPrimary
        else -> colors.onSurface
    }
    var modifier = GlanceModifier.size(size).cornerRadius(size / 2)
    if (prominent) modifier = modifier.background(if (enabled) colors.primary else colors.surfaceVariant)
    if (enabled) modifier = modifier.clickable(action)

    Box(modifier, contentAlignment = Alignment.Center) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = description,
            colorFilter = ColorFilter.tint(tint),
            modifier = GlanceModifier.size(if (prominent) 28.dp else 26.dp),
        )
    }
}

/** No media session at all: Deezer mark, "Not playing", one button that opens Deezer. */
@Composable
private fun IdleLayout() {
    val context = LocalContext.current
    val openDeezer = openAppAction(context, DEEZER_PACKAGE)
    val deezerIcon = appIcon(context, DEEZER_PACKAGE)
    val side = coverSide()

    Row(GlanceModifier.fillMaxWidth().height(side), verticalAlignment = Alignment.CenterVertically) {
        Box(
            GlanceModifier.size(side).cornerRadius(COVER_RADIUS)
                .background(GlanceTheme.colors.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            if (deezerIcon != null) {
                Image(ImageProvider(deezerIcon), "Deezer", GlanceModifier.size(48.dp))
            }
        }
        Spacer(GlanceModifier.width(12.dp))
        Column(GlanceModifier.defaultWeight()) {
            Text(
                "Not playing",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
            if (openDeezer != null) {
                Spacer(GlanceModifier.height(8.dp))
                Button(text = "Open Deezer", onClick = openDeezer)
            }
        }
    }
}

/** Notification access off: the whole widget opens the setup screen. */
@Composable
private fun NoAccessLayout() {
    Column(
        modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity<SetupActivity>()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Allow access",
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
            ),
        )
        Text(
            "Tap to turn on Notification access",
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp),
        )
    }
}

/** Opens [packageName]'s launcher activity (bringing its existing task forward). */
private fun openAppAction(context: Context, packageName: String): Action? =
    context.packageManager.getLaunchIntentForPackage(packageName)
        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        ?.let { actionStartActivity(it) }

private fun appIcon(context: Context, packageName: String) = try {
    context.packageManager.getApplicationIcon(packageName).toBitmap(144, 144)
} catch (e: Exception) {
    null
}

private fun GlanceModifier.clickableIf(action: Action?): GlanceModifier =
    if (action != null) clickable(action) else this
