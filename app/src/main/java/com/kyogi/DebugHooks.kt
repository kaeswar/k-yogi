package com.kyogi

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo

object DebugHooks {
    var speed = 1f
        private set

    fun read(context: Context, intent: Intent?) {
        val debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (debuggable) speed = intent?.getFloatExtra("speed", 1f) ?: 1f
    }
}
