package io.github.rodferro.nowplaying.setup

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.rodferro.nowplaying.settings.CardInset
import io.github.rodferro.nowplaying.settings.CardInsetSettings
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rodferro.nowplaying.NowPlayingRepository
import io.github.rodferro.nowplaying.media.NowPlaying
import io.github.rodferro.nowplaying.media.hasNotificationAccess
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SetupActivity : ComponentActivity() {

    private val hasAccess = mutableStateOf(false)
    private val unrestricted = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val scheme = if (isSystemInDarkTheme()) dynamicDarkColorScheme(context)
            else dynamicLightColorScheme(context)
            MaterialTheme(colorScheme = scheme) {
                val access by hasAccess
                val battery by unrestricted
                val nowPlaying by NowPlayingRepository.state.collectAsStateWithLifecycle()
                SetupScreen(
                    hasAccess = access,
                    unrestricted = battery,
                    nowPlaying = nowPlaying,
                    onOpenSettings = {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                    onOpenBattery = ::openBatterySettings,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hasAccess.value = hasNotificationAccess(this)
        unrestricted.value = getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)
    }

    /** The app's own battery page where the system has one (One UI does), else App info. */
    private fun openBatterySettings() {
        val pkg = Uri.fromParts("package", packageName, null)
        try {
            startActivity(Intent(ACTION_APP_BATTERY).setData(pkg))
        } catch (e: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg))
        }
    }

    private companion object {
        /** Not in the public SDK, but handled by AOSP Settings and One UI. */
        const val ACTION_APP_BATTERY = "android.settings.VIEW_ADVANCED_POWER_USAGE_DETAIL"
    }
}

@Composable
private fun SetupScreen(
    hasAccess: Boolean,
    unrestricted: Boolean,
    nowPlaying: NowPlaying,
    onOpenSettings: () -> Unit,
    onOpenBattery: () -> Unit,
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Now Playing widget", style = MaterialTheme.typography.headlineSmall)

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (hasAccess) "Notification access: on" else "Notification access: off",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        if (hasAccess) "The widget can read what Deezer is playing."
                        else "The widget needs Notification access to read what Deezer is playing.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(onClick = onOpenSettings) {
                        Text(if (hasAccess) "Change in settings" else "Open settings")
                    }
                    if (!hasAccess) {
                        Text(
                            "Toggle greyed out? Open App info → ⋮ → Allow restricted settings, then try again.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            BatteryCard(unrestricted, onOpenBattery)

            InsetCard()

            DebugCard(nowPlaying)
        }
    }
}

/**
 * Battery: Unrestricted keeps Samsung's app freezer from pausing the app in the background, which
 * can otherwise leave the widget showing an old track until the app next wakes up.
 */
@Composable
private fun BatteryCard(unrestricted: Boolean, onOpenBattery: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (unrestricted) "Battery: Unrestricted" else "Battery: Optimized",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                if (unrestricted) "The widget updates right away, even while you're in another app."
                else "Set battery use to Unrestricted. Otherwise the phone can pause the app in the " +
                    "background and the widget may lag behind the music.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = onOpenBattery) {
                Text(if (unrestricted) "Battery settings" else "Open battery settings")
            }
            Text(
                "On Samsung, also add Now Playing to Battery → Background usage limits → " +
                    "Never auto sleeping apps, if it's listed there.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Per-device card inset, so the card's edges can be lined up with the stock widgets beside it.
 * Writes are debounced (~100 ms) so dragging doesn't redraw the widget on every step.
 */
@Composable
private fun InsetCard() {
    val context = LocalContext.current
    val stored by remember { CardInsetSettings.flow(context) }.collectAsStateWithLifecycle(null)
    var edited by remember { mutableStateOf<CardInset?>(null) }
    val shown = edited ?: stored ?: return

    LaunchedEffect(edited) {
        val value = edited ?: return@LaunchedEffect
        delay(INSET_DEBOUNCE_MS)
        if (value != stored) CardInsetSettings.set(context, value)
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Widget inset", style = MaterialTheme.typography.titleMedium)
            Text(
                "Space around the card, to line its edges up with the widgets next to it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            InsetSlider("Left and right", shown.h, CardInsetSettings.H_RANGE) { edited = shown.copy(h = it) }
            InsetSlider("Top and bottom", shown.v, CardInsetSettings.V_RANGE) { edited = shown.copy(v = it) }
            TextButton(
                onClick = { edited = CardInset.Default },
                enabled = shown != CardInset.Default,
            ) { Text("Reset to ${CardInset.Default.h} × ${CardInset.Default.v} dp") }
        }
    }
}

@Composable
private fun InsetSlider(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Text("$label: $value dp", style = MaterialTheme.typography.bodyMedium)
    Slider(
        value = value.toFloat(),
        onValueChange = { onChange(it.roundToInt()) },
        valueRange = range.first.toFloat()..range.last.toFloat(),
        steps = range.last - range.first - 1,
        modifier = Modifier.semantics { contentDescription = "$label inset" },
    )
}

private const val INSET_DEBOUNCE_MS = 100L

/** M1 debug output: the live NowPlaying. */
@Composable
private fun DebugCard(np: NowPlaying) {
    val time = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.ROOT) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Debug: live NowPlaying", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                np.art?.let {
                    Image(it.asImageBitmap(), contentDescription = null, Modifier.size(72.dp))
                }
                Text(
                    buildString {
                        appendLine("received  ${time.format(Date())}")
                        appendLine("status    ${np.status}")
                        appendLine("package   ${np.packageName}")
                        appendLine("title     ${np.title}")
                        appendLine("artist    ${np.artist}")
                        appendLine("album     ${np.album}")
                        appendLine("state     ${np.playState}")
                        appendLine("position  ${np.positionMs / 1000}s / ${np.durationMs / 1000}s")
                        appendLine("actions   0x${java.lang.Long.toHexString(np.actions)}")
                        append("art       ${np.art?.let { "${it.width}x${it.height}" }}")
                    },
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
