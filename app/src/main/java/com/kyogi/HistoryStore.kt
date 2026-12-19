package com.kyogi

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

data class HistoryEntry(
    val startedAt: Long,
    val title: String,
    val plannedMinutes: Int,
    val meditatedMs: Long,
    val completed: Boolean,
    val practice: Practice = Practice.Breath,
) {
    val time: LocalDateTime get() = LocalDateTime.ofInstant(Instant.ofEpochMilli(startedAt), ZoneId.systemDefault())
    val date: LocalDate get() = time.toLocalDate()
    val month: YearMonth get() = YearMonth.from(date)
    val meditatedMinutes get() = (meditatedMs / 60_000).toInt()
}

class HistoryStats(private val entries: List<HistoryEntry>) {

    val sessions get() = entries.size
    val minutes get() = (entries.sumOf { it.meditatedMs } / 60_000).toInt()

    fun forMonth(month: YearMonth) = HistoryStats(entries.filter { it.month == month })

    fun streakDays(today: LocalDate = LocalDate.now()): Int {
        val days = entries.filter { it.completed }.map { it.date }.toSet()
        var day = if (today in days) today else today.minusDays(1)
        var count = 0
        while (day in days) {
            count++
            day = day.minusDays(1)
        }
        return count
    }
}

class HistoryStore private constructor(file: File) : JsonListStore<HistoryEntry>(file) {

    fun add(entry: HistoryEntry) = write(listOf(entry) + items.value)

    override fun toJson(item: HistoryEntry): JSONObject = JSONObject()
        .put("startedAt", item.startedAt)
        .put("title", item.title)
        .put("planned", item.plannedMinutes)
        .put("meditatedMs", item.meditatedMs)
        .put("completed", item.completed)
        .put("practice", item.practice.key)

    override fun fromJson(json: JSONObject) = HistoryEntry(
        startedAt = json.getLong("startedAt"),
        title = json.getString("title"),
        plannedMinutes = json.getInt("planned"),
        meditatedMs = json.getLong("meditatedMs"),
        completed = json.getBoolean("completed"),
        practice = if (json.optBoolean("mantra")) Practice.Mantra else Practice.of(json.optString("practice")),
    )

    companion object {
        @Volatile
        private var instance: HistoryStore? = null

        fun get(context: Context) = instance ?: synchronized(this) {
            instance ?: HistoryStore(File(context.applicationContext.filesDir, "history.json")).also { instance = it }
        }
    }
}
