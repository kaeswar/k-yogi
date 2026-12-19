package com.kyogi

import android.os.SystemClock

class SessionClock(private val speed: Float) {

    private var accumulated = 0L
    private var since = 0L

    var paused = false
        private set

    fun start() {
        accumulated = 0
        since = now()
        paused = false
    }

    fun elapsedMs() = accumulated + if (paused) 0 else ((now() - since) * speed).toLong()

    fun pause() {
        if (paused) return
        accumulated = elapsedMs()
        paused = true
    }

    fun resume() {
        if (!paused) return
        since = now()
        paused = false
    }

    private fun now() = SystemClock.elapsedRealtime()
}
