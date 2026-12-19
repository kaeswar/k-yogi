package com.kyogi

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class Phase { Idle, Countdown, Meditating, Ending }

data class SessionStatus(
    val plan: SessionPlan? = null,
    val phase: Phase = Phase.Idle,
    val remainingMs: Long = 0,
    val paused: Boolean = false,
)

object SessionBus {
    private val mutable = MutableStateFlow(SessionStatus())
    val status: StateFlow<SessionStatus> = mutable

    fun publish(status: SessionStatus) {
        mutable.value = status
    }
}
