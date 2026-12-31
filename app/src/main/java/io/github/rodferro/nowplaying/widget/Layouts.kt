package io.github.rodferro.nowplaying.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.Visibility
import androidx.glance.action.Action
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.LinearProgressIndicator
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
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.visibility
import io.github.rodferro.nowplaying.R
import io.github.rodferro.nowplaying.colors.CardColors
import io.github.rodferro.nowplaying.colors.WHITE
import io.github.rodferro.nowplaying.colors.blend
import io.github.rodferro.nowplaying.media.DEEZER_PACKAGE
import io.github.rodferro.nowplaying.media.NowPlaying
import io.github.rodferro.nowplaying.media.PlayState
import io.github.rodferro.nowplaying.setup.SetupActivity

/**
 * Transparent space around the card so its edges line up with stock One UI widgets.
 * Tuned on the S25+ against the calendar and weather widgets: 14dp puts the side edges on
 * theirs; 27dp makes the card as tall as their 2-row cards (482px) with the same gap between
 * rows as between columns. One UI then scales the whole widget by hsResizeRatio (0.833).
 */
private val CARD_INSET = Inset(horizontal = 14.dp, vertical = 27.dp)

private data class Inset(val horizontal: Dp, val vertical: Dp)

private val CARD_PADDING = 16.dp
private val MIN_COVER = 96.dp
private const val MAX_COVER_WIDTH_FRACTION = 0.5f
/** The text column (title + 24dp app icon) never gets narrower than this. */
private val MIN_TEXT_COLUMN = 150.dp
private val COVER_RADIUS = 12.dp
private val COVER_GAP = 12.dp
private val APP_ICON = 24.dp
/** End padding the title keeps so it never runs under the app icon. */
private val TITLE_ICON_ROOM = APP_ICON + 8.dp
private val PLAY_SIZE = 48.dp
private val PROGRESS_HEIGHT = 4.dp
private val PROGRESS_GAP = 8.dp
private val IDLE_APP_ICON = 64.dp

@Composable
fun NowPlayingContent(np: NowPlaying) {
    val context = LocalContext.current
    val colors = widgetColors(if (np.status == NowPlaying.Status.ACTIVE) np.colors else null)
    // Idle: the whole card, padding included, is one button that opens Deezer.
    val openDeezer = if (np.status == NowPlaying.Status.IDLE) openAppAction(context, DEEZER_PACKAGE) else null
    // Outer box: transparent inset. Inner box: the card.
    Box(
        GlanceModifier.fillMaxSize()
            .padding(horizontal = CARD_INSET.horizontal, vertical = CARD_INSET.vertical),
    ) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(colors.background)
                .cornerRadius(android.R.dimen.system_app_widget_background_radius)
                .let { card ->
                    if (openDeezer == null) card
                    else card.clickable(openDeezer).semantics { contentDescription = "Open Deezer" }
                }
                .padding(CARD_PADDING),
            contentAlignment = Alignment.CenterStart,
        ) {
            when (np.status) {
                NowPlaying.Status.ACTIVE -> ActiveLayout(np, colors)
                NowPlaying.Status.IDLE -> IdleLayout()
                NowPlaying.Status.NO_ACCESS -> NoAccessLayout(colors)
            }
        }
    }
}

@Composable
private fun contentWidth(): Dp = LocalSize.current.width - CARD_INSET.horizontal * 2 - CARD_PADDING * 2

/**
 * Cover side = min(content height, 50% of content width, content width - 150dp), at least 96dp.
 * Fills the card's height on the S25+; may land a bit short on narrower widgets.
 */
@Composable
private fun coverSide(): Dp {
    val contentWidth = contentWidth()
    val contentHeight = LocalSize.current.height - CARD_INSET.vertical * 2 - CARD_PADDING * 2
    return minOf(contentHeight, contentWidth * MAX_COVER_WIDTH_FRACTION, contentWidth - MIN_TEXT_COLUMN)
        .coerceAtLeast(MIN_COVER)
}

/**
 * Playing, paused or buffering. Cover at the start; beside it title (with the app icon at its
 * end), artist, album, then progress and controls. Title top = cover top, controls bottom =
 * cover bottom.
 */
@Composable
private fun ActiveLayout(np: NowPlaying, colors: WidgetColors) {
    val context = LocalContext.current
    val open = np.packageName?.let { openAppAction(context, it) }
    val side = coverSide()
    val plan = planText(
        availableDp = (side - PLAY_SIZE - PROGRESS_HEIGHT - PROGRESS_GAP * 2).value,
        sizes = TextSizes.forFontScale(context.resources.configuration.fontScale),
        title = np.title.orEmpty(),
        titleWidthDp = (contentWidth() - side - COVER_GAP - TITLE_ICON_ROOM).value,
    )

    Row(GlanceModifier.fillMaxWidth().height(side), verticalAlignment = Alignment.Top) {
        Cover(np, side, colors, GlanceModifier.clickableIf(open))
        Spacer(GlanceModifier.width(COVER_GAP))
        Column(GlanceModifier.defaultWeight().fillMaxHeight()) {
            TrackText(np, plan, colors, GlanceModifier.fillMaxWidth().defaultWeight().clickableIf(open))
            Spacer(GlanceModifier.height(PROGRESS_GAP))
            Progress(np, colors)
            Spacer(GlanceModifier.height(PROGRESS_GAP))
            Controls(np, colors)
        }
    }
}

@Composable
private fun TrackText(np: NowPlaying, plan: TextPlan, colors: WidgetColors, modifier: GlanceModifier) {
    val context = LocalContext.current
    val app = np.packageName?.let { AppIcons.get(context, it) }
    val icon = app?.icon
    Column(modifier) {
        // Title and app icon share the first line; the title keeps room so it never runs under it.
        Box(GlanceModifier.fillMaxWidth(), contentAlignment = Alignment.TopEnd) {
            PlainText(
                text = np.title.orEmpty(),
                sizeSp = TITLE_SP,
                color = colors.title,
                maxLines = plan.titleLines,
                medium = true,
                modifier = GlanceModifier.fillMaxWidth().padding(end = if (icon != null) TITLE_ICON_ROOM else 0.dp),
            )
            if (icon != null) {
                Image(ImageProvider(icon), contentDescription = app.label, modifier = GlanceModifier.size(APP_ICON))
            }
        }
        if (plan.showArtist && !np.artist.isNullOrEmpty()) {
            PlainText(np.artist, ARTIST_SP, colors.artist, maxLines = 1)
        }
        if (plan.showAlbum && !np.album.isNullOrEmpty()) {
            PlainText(np.album, ALBUM_SP, colors.album, maxLines = 1)
        }
    }
}

/**
 * A TextView from XML with hyphenation off, so long words never break mid-word with a hyphen.
 * Glance's Text has no hyphenation setting. Ellipsizes at the end of [maxLines].
 */
@Composable
private fun PlainText(
    text: String,
    sizeSp: Float,
    color: ColorProvider,
    maxLines: Int,
    medium: Boolean = false,
    modifier: GlanceModifier = GlanceModifier.fillMaxWidth(),
) {
    val context = LocalContext.current
    val views = RemoteViews(
        context.packageName,
        if (medium) R.layout.widget_text_title else R.layout.widget_text_body,
    ).apply {
        setTextViewText(R.id.text, text)
        setTextViewTextSize(R.id.text, TypedValue.COMPLEX_UNIT_SP, sizeSp)
        setTextColor(R.id.text, color.getColor(context).toArgb())
        setInt(R.id.text, "setMaxLines", maxLines)
    }
    AndroidRemoteViews(views, modifier)
}

@Composable
private fun Cover(np: NowPlaying, side: Dp, colors: WidgetColors, modifier: GlanceModifier) {
    val base = modifier.size(side).cornerRadius(COVER_RADIUS)
    val art = np.art
    if (art != null) {
        val description = np.album?.takeIf { it.isNotBlank() }?.let { "Cover art, $it" } ?: "Cover art"
        Image(ImageProvider(art), description, contentScale = ContentScale.Crop, modifier = base)
    } else {
        Box(base.background(colors.placeholder)) {}
    }
}

/**
 * Thin rounded bar as wide as the text column. It doesn't tick: it moves on each playback
 * state change. Invisible (space kept) when the player reports no duration.
 */
@Composable
private fun Progress(np: NowPlaying, colors: WidgetColors) {
    val progress = if (np.durationMs > 0) (np.positionMs.toFloat() / np.durationMs).coerceIn(0f, 1f) else 0f
    var modifier = GlanceModifier.fillMaxWidth().height(PROGRESS_HEIGHT).cornerRadius(PROGRESS_HEIGHT / 2)
    if (np.durationMs <= 0) modifier = modifier.visibility(Visibility.Invisible)
    LinearProgressIndicator(progress, modifier, color = colors.progress, backgroundColor = colors.progressTrack)
}

@Composable
private fun Controls(np: NowPlaying, colors: WidgetColors) {
    val playing = np.playState == PlayState.PLAYING
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ControlButton(R.drawable.ic_skip_previous, "Previous", np.canPrevious, actionRunCallback<PreviousAction>(), colors)
        Spacer(GlanceModifier.width(12.dp))
        ControlButton(
            icon = if (playing) R.drawable.ic_pause else R.drawable.ic_play,
            description = if (playing) "Pause" else "Play",
            enabled = np.canPlayPause,
            action = actionRunCallback<PlayPauseAction>(),
            colors = colors,
            size = PLAY_SIZE,
            prominent = true,
        )
        Spacer(GlanceModifier.width(12.dp))
        ControlButton(R.drawable.ic_skip_next, "Next", np.canNext, actionRunCallback<NextAction>(), colors)
    }
}

/** Disabled controls stay in place, dimmed and not clickable. */
@Composable
private fun ControlButton(
    icon: Int,
    description: String,
    enabled: Boolean,
    action: Action,
    colors: WidgetColors,
    size: Dp = 40.dp,
    prominent: Boolean = false,
) {
    val tint = when {
        prominent && enabled -> colors.playIcon
        enabled -> colors.control
        else -> colors.controlDisabled
    }
    // The description sits on the tappable box, so TalkBack reads each button once.
    var modifier = GlanceModifier.size(size).cornerRadius(size / 2)
        .semantics { contentDescription = description }
    if (prominent) modifier = modifier.background(if (enabled) colors.play else colors.playDisabled)
    if (enabled) modifier = modifier.clickable(action)

    Box(modifier, contentAlignment = Alignment.Center) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = null,
            colorFilter = ColorFilter.tint(tint),
            modifier = GlanceModifier.size(if (prominent) 28.dp else 26.dp),
        )
    }
}

/** No media session: Deezer's icon, centred, no text. The card itself is the button (see [NowPlayingContent]). */
@Composable
private fun IdleLayout() {
    val deezer = AppIcons.get(LocalContext.current, DEEZER_PACKAGE)
    Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (deezer != null) {
            Image(ImageProvider(deezer.icon), contentDescription = null, modifier = GlanceModifier.size(IDLE_APP_ICON))
        }
    }
}

/** Notification access off: the whole card opens the setup screen. */
@Composable
private fun NoAccessLayout(colors: WidgetColors) {
    Column(
        modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity<SetupActivity>()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Allow access",
            style = TextStyle(color = colors.title, fontSize = TITLE_SP.sp, fontWeight = FontWeight.Medium),
        )
        Text(
            "Tap to turn on Notification access",
            style = TextStyle(color = colors.album, fontSize = ALBUM_SP.sp),
        )
    }
}

/** Every colour the layouts use: from the cover, or Glance's dynamic (wallpaper) theme. */
private class WidgetColors(
    val background: ColorProvider,
    val title: ColorProvider,
    val artist: ColorProvider,
    val album: ColorProvider,
    val control: ColorProvider,
    val controlDisabled: ColorProvider,
    val play: ColorProvider,
    val playIcon: ColorProvider,
    val playDisabled: ColorProvider,
    val progress: ColorProvider,
    val progressTrack: ColorProvider,
    val placeholder: ColorProvider,
)

@Composable
private fun widgetColors(card: CardColors?): WidgetColors {
    if (card == null) {
        val t = GlanceTheme.colors
        return WidgetColors(
            background = t.widgetBackground,
            title = t.onSurface,
            artist = t.onSurfaceVariant,
            album = t.onSurfaceVariant,
            control = t.onSurface,
            controlDisabled = t.outline,
            play = t.primary,
            playIcon = t.onPrimary,
            playDisabled = t.surfaceVariant,
            progress = t.primary,
            progressTrack = t.surfaceVariant,
            placeholder = t.secondaryContainer,
        )
    }
    fun c(argb: Int) = ColorProvider(Color(argb))
    val bg = card.background
    return WidgetColors(
        background = c(bg),
        title = c(WHITE),
        artist = c(card.accent),
        album = c(card.secondaryText),
        control = c(WHITE),
        controlDisabled = c(blend(WHITE, bg, 0.38f)),
        play = c(card.accent),
        playIcon = c(card.onAccent),
        playDisabled = c(blend(WHITE, bg, 0.15f)),
        progress = c(card.accent),
        progressTrack = c(blend(WHITE, bg, 0.2f)),
        placeholder = c(blend(WHITE, bg, 0.12f)),
    )
}

private class AppInfo(val icon: Bitmap, val label: String)

/** Player icons and names, cached per package: decoding a Drawable on every redraw adds up. */
private object AppIcons {
    private const val PX = 96
    private val cache = mutableMapOf<String, AppInfo?>()

    @Synchronized
    fun get(context: Context, packageName: String): AppInfo? = cache.getOrPut(packageName) {
        try {
            val pm = context.packageManager
            AppInfo(
                icon = pm.getApplicationIcon(packageName).toBitmap(PX, PX),
                label = pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString(),
            )
        } catch (e: Exception) {
            null
        }
    }
}

/** Opens [packageName]'s launcher activity (bringing its existing task forward). */
private fun openAppAction(context: Context, packageName: String): Action? =
    context.packageManager.getLaunchIntentForPackage(packageName)
        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        ?.let { actionStartActivity(it) }

private fun GlanceModifier.clickableIf(action: Action?): GlanceModifier =
    if (action != null) clickable(action) else this
