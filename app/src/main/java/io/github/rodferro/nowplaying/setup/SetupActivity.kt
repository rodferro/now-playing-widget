package io.github.rodferro.nowplaying.setup

import android.content.Intent
import android.os.Bundle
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
import androidx.compose.runtime.getValue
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val scheme = if (isSystemInDarkTheme()) dynamicDarkColorScheme(context)
            else dynamicLightColorScheme(context)
            MaterialTheme(colorScheme = scheme) {
                val access by hasAccess
                val nowPlaying by NowPlayingRepository.state.collectAsStateWithLifecycle()
                SetupScreen(
                    hasAccess = access,
                    nowPlaying = nowPlaying,
                    onOpenSettings = {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hasAccess.value = hasNotificationAccess(this)
    }
}

@Composable
private fun SetupScreen(hasAccess: Boolean, nowPlaying: NowPlaying, onOpenSettings: () -> Unit) {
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

            DebugCard(nowPlaying)
        }
    }
}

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
