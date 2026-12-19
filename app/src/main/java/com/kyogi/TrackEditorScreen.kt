package com.kyogi

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TrackEditorScreen(initial: SessionPlan, onClose: () -> Unit) {
    val context = LocalContext.current
    val store = remember { SessionStore.get(context) }
    val files = remember { TrackFiles(context) }
    val scope = rememberCoroutineScope()
    val isNew = remember { store.find(initial.id) == null }

    var title by remember { mutableStateOf(initial.title) }
    var minutes by remember { mutableStateOf(initial.minutes.toString()) }
    var description by remember { mutableStateOf(initial.description) }
    val loops = initial.practice.loopsTrack
    var fileLabel by remember { mutableStateOf(if (initial.track != null) "Current audio file" else null) }
    var importing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val close = {
        files.discardPending(initial.id)
        onClose()
    }
    BackHandler(onBack = close)

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val name = files.displayName(uri) ?: "Audio file"
        importing = true
        scope.launch {
            val length = runCatching {
                withContext(Dispatchers.IO) {
                    files.importPending(initial.id, uri)
                    files.durationMinutes(initial.id)
                }
            }
            importing = false
            if (length.isSuccess) {
                fileLabel = name
                if (!loops) length.getOrNull()?.let { minutes = it.toString() }
                if (title.isBlank()) title = name.substringBeforeLast('.').take(40)
            } else {
                fileLabel = "Could not read that file"
            }
        }
    }

    val minutesValue = minutes.toIntOrNull()
    val hasAudio = initial.track != null || files.pending(initial.id).exists()
    val noun = initial.practice.noun
    val error = when {
        importing -> "Copying audio…"
        !hasAudio -> "Choose an audio file"
        title.isBlank() -> "Enter a name"
        minutesValue == null || minutesValue !in 1..MAX_MANTRA_MINUTES -> "Length must be 1 to $MAX_MANTRA_MINUTES minutes"
        else -> null
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            if (isNew) "New $noun" else "Edit $noun",
            fontSize = 28.sp, fontWeight = FontWeight.Light, color = MaterialTheme.colorScheme.primary,
        )
        OutlinedButton(onClick = { picker.launch(arrayOf("audio/*")) }, modifier = Modifier.fillMaxWidth()) {
            Text(if (fileLabel == null) "Choose audio file" else "Change audio file")
        }
        fileLabel?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        OutlinedTextField(
            title, { title = it.take(40) },
            label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        NumberField(minutes, { minutes = it }, "Length (min)", Modifier.fillMaxWidth())
        OutlinedTextField(
            description, { description = it },
            label = { Text(initial.practice.descriptionLabel) }, minLines = 6, modifier = Modifier.fillMaxWidth(),
        )
        Text(
            error ?: if (loops) "Plays for $minutes min (loops if the file is shorter), then the bell"
            else "Plays the recording once, bell at $minutes min",
            color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(enabled = error == null, onClick = {
                val sound = files.commit(initial.id)
                store.save(SessionPlan(
                        initial.id, title.trim(), minutesValue!!,
                        practice = initial.practice, track = sound, description = description.trim(),
                    ))
                onClose()
            }) { Text("Save") }
            OutlinedButton(onClick = close) { Text("Cancel") }
            if (!isNew) TextButton(onClick = { confirmDelete = true }) { Text("Delete") }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete $noun?") },
            text = { Text("\"${initial.title}\" and its audio file will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    store.delete(initial.id)
                    files.delete(initial.id)
                    onClose()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

private const val MAX_MANTRA_MINUTES = 180
