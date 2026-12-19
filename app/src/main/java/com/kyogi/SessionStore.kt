package com.kyogi

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class SessionStore private constructor(file: File) : JsonListStore<SessionPlan>(file) {

    val customSessions get() = items

    fun all() = SessionPlan.presets + items.value

    fun find(id: String?) = all().firstOrNull { it.id == id }

    fun save(plan: SessionPlan) {
        val list = items.value
        write(if (list.any { it.id == plan.id }) list.map { if (it.id == plan.id) plan else it } else list + plan)
    }

    fun delete(id: String) = write(items.value.filterNot { it.id == id })

    override fun toJson(item: SessionPlan): JSONObject = JSONObject()
        .put("id", item.id)
        .put("title", item.title)
        .put("minutes", item.minutes)
        .put("every", item.reminderEveryMinutes)
        .put("texts", JSONArray(item.reminderTexts))
        .put("practice", item.practice.key)
        .put("track", (item.track as? Sound.File)?.path)
        .put("description", item.description)

    override fun fromJson(json: JSONObject): SessionPlan {
        val texts = json.optJSONArray("texts") ?: JSONArray()
        return SessionPlan(
            id = json.getString("id"),
            title = json.getString("title"),
            minutes = json.getInt("minutes"),
            reminderEveryMinutes = json.getInt("every"),
            reminderTexts = (0 until texts.length()).map(texts::getString),
            practice = if (json.has("mantraFile")) Practice.Mantra else Practice.of(json.optString("practice")),
            track = (json.optString("track").ifEmpty { json.optString("mantraFile") })
                .takeIf { it.isNotEmpty() }?.let(Sound::File),
            description = json.optString("description"),
        )
    }

    companion object {
        @Volatile
        private var instance: SessionStore? = null

        fun get(context: Context) = instance ?: synchronized(this) {
            instance ?: SessionStore(File(context.applicationContext.filesDir, "sessions.json")).also { instance = it }
        }
    }
}
