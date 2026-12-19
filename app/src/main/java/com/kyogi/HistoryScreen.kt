package com.kyogi

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val entries by remember { HistoryStore.get(context) }.items.collectAsStateWithLifecycle()
    val stats = HistoryStats(entries)
    val thisMonth = YearMonth.now()
    val monthStats = stats.forMonth(thisMonth)
    val byMonth = entries.groupBy { it.month }
    var expanded by rememberSaveable { mutableStateOf(setOf(thisMonth.toString())) }

    BackHandler(onBack = onBack)

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "History", Modifier.weight(1f),
                    fontSize = 32.sp, fontWeight = FontWeight.Light, color = MaterialTheme.colorScheme.primary,
                )
                TextButton(onClick = onBack) { Text("Back") }
            }
        }
        item { Text("This month", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Sessions", monthStats.sessions.toString(), Modifier.weight(1f))
                StatTile("Minutes", "%,d".format(monthStats.minutes), Modifier.weight(1f))
                StatTile("Day streak", stats.streakDays().toString(), Modifier.weight(1f))
            }
        }
        item {
            Text(
                "All time: ${count(stats.sessions, "session")} · ${"%,d".format(stats.minutes)} min",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (entries.isEmpty()) {
            item { Text("No sessions yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        byMonth.forEach { (month, monthEntries) ->
            val key = month.toString()
            val open = key in expanded
            item(key = key) {
                MonthHeader(month, HistoryStats(monthEntries), open) {
                    expanded = if (open) expanded - key else expanded + key
                }
            }
            if (open) {
                monthEntries.groupBy { it.date }.forEach { (day, dayEntries) ->
                    item { Text(dayLabel(day), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    items(dayEntries) { EntryRow(it) }
                }
            }
        }
    }
}

@Composable
private fun MonthHeader(month: YearMonth, stats: HistoryStats, open: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(top = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(month.format(MONTH), fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
            Text(
                "${count(stats.sessions, "session")} · ${"%,d".format(stats.minutes)} min",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(if (open) "▾" else "▸", fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
    }
}

private fun count(n: Int, word: String) = if (n == 1) "1 $word" else "$n ${word}s"

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 28.sp, color = MaterialTheme.colorScheme.primary)
            Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EntryRow(entry: HistoryEntry) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(entry.title, fontSize = 17.sp)
                Text(
                    "${entry.practice.label} · ${entry.time.format(TIME)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                if (entry.completed) "${entry.plannedMinutes} min ✓"
                else "Stopped at ${entry.meditatedMinutes} of ${entry.plannedMinutes} min",
                color = if (entry.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun dayLabel(day: LocalDate): String {
    val today = LocalDate.now()
    return when (day) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> day.format(DAY)
    }
}

private val TIME = DateTimeFormatter.ofPattern("h:mm a")
private val DAY = DateTimeFormatter.ofPattern("EEE, d MMM")
private val MONTH = DateTimeFormatter.ofPattern("MMMM yyyy")
