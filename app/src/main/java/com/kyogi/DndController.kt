package com.kyogi

import android.app.NotificationManager
import android.content.Context

class DndController(context: Context) {

    private val manager = context.getSystemService(NotificationManager::class.java)
    private val saved = context.getSharedPreferences("dnd", Context.MODE_PRIVATE)

    val hasAccess get() = manager.isNotificationPolicyAccessGranted

    fun silence() {
        if (!hasAccess || saved.contains(KEY_FILTER)) return
        val policy = manager.notificationPolicy
        saved.edit()
            .putInt(KEY_FILTER, manager.currentInterruptionFilter)
            .putInt(KEY_CATEGORIES, policy.priorityCategories)
            .putInt(KEY_CALLS, policy.priorityCallSenders)
            .putInt(KEY_MESSAGES, policy.priorityMessageSenders)
            .putInt(KEY_EFFECTS, policy.suppressedVisualEffects)
            .commit()
        manager.notificationPolicy = NotificationManager.Policy(
            NotificationManager.Policy.PRIORITY_CATEGORY_MEDIA, 0, 0,
        )
        manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
    }

    fun restore() {
        if (!hasAccess || !saved.contains(KEY_FILTER)) return
        manager.notificationPolicy = NotificationManager.Policy(
            saved.getInt(KEY_CATEGORIES, 0),
            saved.getInt(KEY_CALLS, 0),
            saved.getInt(KEY_MESSAGES, 0),
            saved.getInt(KEY_EFFECTS, 0),
        )
        manager.setInterruptionFilter(saved.getInt(KEY_FILTER, NotificationManager.INTERRUPTION_FILTER_ALL))
        saved.edit().clear().commit()
    }

    private companion object {
        const val KEY_FILTER = "filter"
        const val KEY_CATEGORIES = "categories"
        const val KEY_CALLS = "calls"
        const val KEY_MESSAGES = "messages"
        const val KEY_EFFECTS = "effects"
    }
}
