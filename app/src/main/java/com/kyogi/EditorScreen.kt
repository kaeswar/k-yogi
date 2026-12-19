package com.kyogi

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EditorScreen(initial: SessionPlan, onClose: () -> Unit) {
    val context = LocalContext.current
    val store = remember { SessionStore.get(context) }
    val isNew = remember { store.find(initial.id) == null }

    var title by rememberSaveable { mutableStateOf(initial.title) }
    var minutes by rememberSaveable { mutableStateOf(initial.minutes.toString()) }
    var every by rememberSaveable { mutableStateOf(initial.reminderEveryMinutes.toString()) }
    var useVoice by rememberSaveable { mutableStateOf(initial.usesVoiceClips) }
    var texts by rememberSaveable { mutableStateOf(initial.reminderTexts.joinToString("\n")) }
    var confirmDelete by remember { mutableStateOf(false) }

    BackHandler(onBack = onClose)

    val minutesValue = minutes.toIntOrNull()
    val everyValue = everyValue(every)
    val lines = texts.lines().map(String::trim).filter(String::isNotEmpty)
    val error = when {
        title.isBlank() -> "Enter a name"
        minutesValue == null || minutesValue !in 1..MAX_MINUTES -> "Length must be 1 to $MAX_MINUTES minutes"
        everyValue == null -> "Reminder interval must be at least 1 minute"
        !useVoice && lines.isEmpty() -> "Add at least one reminder line"
        else -> null
    }
    val plan = if (error == null) {
        SessionPlan(initial.id, title.trim(), minutesValue!!, everyValue!!, if (useVoice) emptyList() else lines)
    } else null

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            if (isNew) "New session" else "Edit session",
            fontSize = 28.sp, fontWeight = FontWeight.Light, color = MaterialTheme.colorScheme.primary,
        )
        OutlinedTextField(
            title, { title = it.take(40) },
            label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField(minutes, { minutes = it }, "Length (min)", Modifier.weight(1f))
            NumberField(every, { every = it }, "Reminder every (min)", Modifier.weight(1f))
        }

        Text("Reminder voice", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Choice("My voice clips", selected = useVoice) { useVoice = true }
        Choice("Read text aloud", selected = !useVoice) { useVoice = false }
        if (!useVoice) {
            OutlinedTextField(
                texts, { texts = it },
                label = { Text("One reminder per line") }, minLines = 4, modifier = Modifier.fillMaxWidth(),
            )
        }

        Text(
            error ?: schedule(plan!!),
            color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(enabled = plan != null, onClick = { plan?.let(store::save); onClose() }) { Text("Save") }
            OutlinedButton(onClick = onClose) { Text("Cancel") }
            if (!isNew) TextButton(onClick = { confirmDelete = true }) { Text("Delete") }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete session?") },
            text = { Text("\"${initial.title}\" will be removed.") },
            confirmButton = { TextButton(onClick = { store.delete(initial.id); onClose() }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
internal fun NumberField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier) {
    OutlinedTextField(
        value, { onChange(it.filter(Char::isDigit).take(3)) },
        label = { Text(label) }, singleLine = true, modifier = modifier,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

@Composable
private fun Choice(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected, onClick = onSelect, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, Modifier.padding(start = 12.dp))
    }
}

private fun everyValue(text: String) = text.toIntOrNull()?.takeIf { it >= 1 }

private fun schedule(plan: SessionPlan): String {
    val times = plan.reminderTimesMs().map { it / 60_000 }
    return if (times.isEmpty()) "No reminders, only the bell at ${plan.minutes} min"
    else "Reminders at ${times.joinToString(", ")} min · bell at ${plan.minutes} min"
}

private const val MAX_MINUTES = 180
