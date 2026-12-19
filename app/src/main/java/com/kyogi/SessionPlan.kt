package com.kyogi

sealed interface Sound {
    data class Res(val resId: Int) : Sound
    data class File(val path: String) : Sound
}

data class Practice(
    val key: String,
    val label: String,
    val noun: String,
    val runningHint: String,
    val loopsTrack: Boolean = true,
) {
    val newLabel get() = "+ New $noun"
    val descriptionLabel get() = "${noun.replaceFirstChar(Char::uppercase)} description"

    companion object {
        val Breath = Practice("breath", "Breath watching", "session", "Focus on your breath")
        val Mantra = Practice("mantra", "Mantra", "mantra", "Stay with the mantra")

        fun of(key: String?) = Edition.practices.firstOrNull { it.key == key } ?: Breath
    }
}

sealed interface Reminder {
    data class Voice(val resId: Int) : Reminder
    data class Spoken(val text: String) : Reminder
}

data class SessionPlan(
    val id: String,
    val title: String,
    val minutes: Int,
    val reminderEveryMinutes: Int = 0,
    val reminderTexts: List<String> = emptyList(),
    val builtIn: Boolean = false,
    val practice: Practice = Practice.Breath,
    val track: Sound? = null,
    val description: String = "",
) {
    val durationMs get() = minutes * MINUTE
    val hasTrack get() = track != null
    val usesVoiceClips get() = reminderTexts.isEmpty()

    fun reminders(): List<Reminder> =
        if (usesVoiceClips) Sounds.reminders.map(Reminder::Voice) else reminderTexts.map(Reminder::Spoken)

    fun reminderTimesMs(): List<Long> {
        if (hasTrack || reminderEveryMinutes < 1) return emptyList()
        val step = reminderEveryMinutes * MINUTE
        return generateSequence(step) { it + step }
            .takeWhile { it <= durationMs - MINUTE }
            .toList()
    }

    companion object {
        private const val MINUTE = 60_000L

        val breathPresets = listOf(
            SessionPlan("p25", "25 minutes", 25, 10, builtIn = true),
            SessionPlan("p45", "45 minutes", 45, 15, builtIn = true),
        )

        val mantraPresets = listOf(
            SessionPlan(
                "m_sample", "Sample mantra (placeholder)", 25, builtIn = true,
                practice = Practice.Mantra, track = Sound.Res(R.raw.mantra_sample),
            ),
        )

        val presets = breathPresets + mantraPresets

        fun newId() = "c${System.currentTimeMillis()}"
    }
}

object Sounds {
    val music = Sound.Res(R.raw.music_alpha)
    val bell = R.raw.bell
    val opening = R.raw.voice_opening
    val closing = R.raw.voice_closing
    val reminders = listOf(R.raw.voice_reminder_1, R.raw.voice_reminder_2, R.raw.voice_reminder_3)
}
