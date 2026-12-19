package com.kyogi

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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

@Composable
fun HomeScreen(
    tab: Practice,
    onTab: (Practice) -> Unit,
    onEdit: (SessionPlan) -> Unit,
    onEditTrack: (SessionPlan) -> Unit,
    onHistory: () -> Unit,
) {
    val context = LocalContext.current
    val dnd = remember { DndController(context) }
    val store = remember { SessionStore.get(context) }
    val custom by store.customSessions.collectAsStateWithLifecycle()
    var hasDndAccess by remember { mutableStateOf(dnd.hasAccess) }
    var askEarphonesFor by remember { mutableStateOf<SessionPlan?>(null) }
    var showDonation by remember { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        hasDndAccess = dnd.hasAccess
        onPauseOrDispose { }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "K-Yogi", Modifier.weight(1f),
                fontSize = 32.sp, fontWeight = FontWeight.Light, color = MaterialTheme.colorScheme.primary,
            )
            TextButton(onClick = onHistory) { Text("History") }
        }
        TabRow(selectedTabIndex = Edition.practices.indexOf(tab), containerColor = Color.Transparent) {
            Edition.practices.forEach {
                Tab(
                    selected = it == tab, onClick = { onTab(it) }, text = { Text(it.label) },
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (!hasDndAccess) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Allow Do Not Disturb access so K-Yogi can silence your phone during a session.")
                    Button(onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }) {
                        Text("Allow access")
                    }
                }
            }
        }

        val plans = (SessionPlan.presets + custom).filter { it.practice == tab }

        plans.forEach { plan ->
            SessionCard(
                plan,
                onStart = {
                    if (plan.hasTrack || Earphones.connected(context)) MeditationService.start(context, plan, DebugHooks.speed)
                    else askEarphonesFor = plan
                },
                onEdit = when {
                    plan.builtIn -> null
                    plan.hasTrack -> ({ onEditTrack(plan) })
                    else -> ({ onEdit(plan) })
                },
            )
        }

        OutlinedButton(
            onClick = {
                if (tab == Practice.Breath) onEdit(SessionPlan(SessionPlan.newId(), "", 20, 5))
                else onEditTrack(SessionPlan(SessionPlan.newId(), "", 25, practice = tab))
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(tab.newLabel) }

        TextButton(onClick = { showDonation = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Support K-Yogi ♥", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    if (showDonation) DonationDialog { showDonation = false }

    askEarphonesFor?.let { plan ->
        AlertDialog(
            onDismissRequest = { askEarphonesFor = null },
            title = { Text("Connect earphones") },
            text = { Text("The alpha-wave music works only with earphones.") },
            confirmButton = {
                TextButton(onClick = { askEarphonesFor = null; MeditationService.start(context, plan, DebugHooks.speed) }) {
                    Text("Start anyway")
                }
            },
            dismissButton = { TextButton(onClick = { askEarphonesFor = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SessionCard(plan: SessionPlan, onStart: () -> Unit, onEdit: (() -> Unit)?) {
    var showDescription by remember(plan.id) { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(plan.title, fontSize = 22.sp)
            Text(describe(plan), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onStart) { Text("Start") }
                onEdit?.let { TextButton(onClick = it) { Text("Edit") } }
                if (plan.description.isNotBlank()) {
                    TextButton(onClick = { showDescription = !showDescription }) {
                        Text(if (showDescription) "Hide description" else "Description")
                    }
                }
            }
            if (showDescription) Text(plan.description)
        }
    }
}

private fun describe(plan: SessionPlan): String {
    if (plan.hasTrack) return "${minutes(plan.minutes)} · ${plan.practice.noun}"
    val every = "Reminder every ${minutes(plan.reminderEveryMinutes)}"
    if (plan.builtIn) return every
    val voice = if (plan.usesVoiceClips) "your voice" else "spoken text"
    return "${minutes(plan.minutes)} · $every · $voice"
}

private fun minutes(count: Int) = if (count == 1) "1 minute" else "$count minutes"
