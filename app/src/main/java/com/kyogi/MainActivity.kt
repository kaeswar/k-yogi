package com.kyogi

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
        DebugHooks.read(this, intent)
        if (SessionBus.status.value.phase == Phase.Idle) DndController(this).restore()
        setContent {
            MaterialTheme(colorScheme = Palette.scheme) {
                Surface(Modifier.fillMaxSize(), color = Palette.night, contentColor = Palette.scheme.onSurface) {
                    App()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        DebugHooks.read(this, intent)
    }
}

private object Palette {
    val night = Color(0xFF0F1517)
    val scheme = darkColorScheme(
        primary = Color(0xFFE8C487),
        onPrimary = Color(0xFF2A1F0B),
        surface = Color(0xFF172124),
        surfaceVariant = Color(0xFF1C2A2D),
        onSurface = Color(0xFFE6ECEB),
        onSurfaceVariant = Color(0xFF9DB0AE),
    )
}

private sealed interface Screen {
    data object Home : Screen
    data object History : Screen
    data class Editor(val plan: SessionPlan) : Screen
    data class TrackEditor(val plan: SessionPlan) : Screen
}

@Composable
private fun App() {
    val status by SessionBus.status.collectAsStateWithLifecycle()
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var tabKey by rememberSaveable { mutableStateOf(Practice.Breath.key) }
    val goHome = { screen = Screen.Home }
    Column(Modifier.fillMaxSize().systemBarsPadding().padding(24.dp)) {
        if (status.phase != Phase.Idle) {
            RunningScreen(status)
        } else when (val current = screen) {
            Screen.Home -> HomeScreen(
                tab = Practice.of(tabKey),
                onTab = { tabKey = it.key },
                onEdit = { screen = Screen.Editor(it) },
                onEditTrack = { screen = Screen.TrackEditor(it) },
                onHistory = { screen = Screen.History },
            )
            Screen.History -> HistoryScreen(onBack = goHome)
            is Screen.Editor -> EditorScreen(current.plan, onClose = goHome)
            is Screen.TrackEditor -> TrackEditorScreen(current.plan, onClose = goHome)
        }
    }
}

@Composable
private fun RunningScreen(status: SessionStatus) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val counting = status.phase == Phase.Countdown
        Text(status.plan?.title.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Text(
            when (status.phase) {
                Phase.Countdown -> ((status.remainingMs + 999) / 1000).toString()
                Phase.Ending -> "Ending"
                else -> formatClock(status.remainingMs)
            },
            fontSize = if (counting) 96.sp else 64.sp,
            fontWeight = FontWeight.Light,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            when {
                counting -> "Sit comfortably and close your eyes"
                status.paused -> "Paused"
                else -> status.plan?.practice?.runningHint.orEmpty()
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(48.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            if (status.phase == Phase.Meditating) {
                Button(onClick = {
                    if (status.paused) MeditationService.resume(context) else MeditationService.pause(context)
                }) { Text(if (status.paused) "Resume" else "Pause") }
            }
            OutlinedButton(onClick = { MeditationService.stop(context) }) { Text(if (counting) "Cancel" else "Stop") }
        }
    }
}

private fun formatClock(ms: Long): String {
    val totalSeconds = (ms + 999) / 1000
    return "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
