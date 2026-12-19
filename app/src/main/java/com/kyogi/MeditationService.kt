package com.kyogi

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock

class MeditationService : Service() {

    private lateinit var audio: AudioEngine
    private lateinit var dnd: DndController
    private lateinit var wakeLock: PowerManager.WakeLock
    private val handler = Handler(Looper.getMainLooper())

    private var plan: SessionPlan? = null
    private var phase = Phase.Idle
    private var clock = SessionClock(1f)
    private var countdownEndsAt = 0L
    private val pendingReminders = ArrayDeque<Long>()
    private var reminders = emptyList<Reminder>()
    private var reminderCount = 0
    private var startedAtWall = 0L

    private val tick = object : Runnable {
        override fun run() = onTick()
    }

    override fun onCreate() {
        super.onCreate()
        audio = AudioEngine(this)
        dnd = DndController(this)
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "kyogi:session")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                if (phase == Phase.Meditating) record(completed = false)
                finish()
            }
            ACTION_PAUSE -> pause()
            ACTION_RESUME -> resume()
            else -> {
                val requested = SessionStore.get(this).find(intent?.getStringExtra(EXTRA_PLAN))
                when {
                    requested != null -> begin(requested, intent?.getFloatExtra(EXTRA_SPEED, 1f) ?: 1f)
                    plan == null -> stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun begin(newPlan: SessionPlan, speed: Float) {
        if (plan != null) return
        plan = newPlan
        clock = SessionClock(speed)
        phase = Phase.Countdown
        countdownEndsAt = SystemClock.elapsedRealtime() + COUNTDOWN_MS
        startForeground(NOTIFICATION_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        wakeLock.acquire(newPlan.durationMs + WAKE_LOCK_MARGIN_MS)
        dnd.silence()
        if (!newPlan.hasTrack) audio.startMusic(Sounds.music)
        handler.post(tick)
    }

    private fun onTick() {
        val current = plan ?: return
        when (phase) {
            Phase.Countdown -> {
                val left = countdownEndsAt - SystemClock.elapsedRealtime()
                if (left <= 0) startMeditating(current) else publish(left)
            }
            Phase.Meditating -> {
                val elapsed = clock.elapsedMs()
                if (pendingReminders.firstOrNull()?.let { it <= elapsed } == true) {
                    pendingReminders.removeFirst()
                    reminders.getOrNull(reminderCount++ % reminders.size.coerceAtLeast(1))?.let(audio::play)
                }
                if (elapsed >= current.durationMs) {
                    end()
                    return
                }
                publish(current.durationMs - elapsed)
            }
            else -> return
        }
        handler.postDelayed(tick, TICK_MS)
    }

    private fun startMeditating(current: SessionPlan) {
        phase = Phase.Meditating
        pendingReminders.addAll(current.reminderTimesMs())
        reminders = current.reminders()
        clock.start()
        startedAtWall = System.currentTimeMillis()
        current.track?.let { audio.startMusic(it, current.practice.loopsTrack) } ?: audio.play(Sounds.opening)
        publish(current.durationMs)
    }

    private fun pause() {
        if (phase != Phase.Meditating || clock.paused) return
        clock.pause()
        audio.pause()
        refresh()
    }

    private fun resume() {
        if (phase != Phase.Meditating || !clock.paused) return
        clock.resume()
        audio.resume()
        refresh()
    }

    private fun end() {
        record(completed = true)
        phase = Phase.Ending
        publish(0)
        refreshNotification()
        audio.fadeOutMusic()
        val trackOnly = plan?.hasTrack == true
        audio.play(Sounds.bell) { if (trackOnly) finish() else audio.play(Sounds.closing) { finish() } }
    }

    private fun record(completed: Boolean) {
        val current = plan ?: return
        val meditated = clock.elapsedMs().coerceAtMost(current.durationMs)
        HistoryStore.get(this).add(
            HistoryEntry(startedAtWall, current.title, current.minutes, meditated, completed, current.practice),
        )
    }

    private fun finish() {
        handler.removeCallbacksAndMessages(null)
        audio.release()
        dnd.restore()
        if (wakeLock.isHeld) wakeLock.release()
        plan = null
        phase = Phase.Idle
        pendingReminders.clear()
        reminderCount = 0
        SessionBus.publish(SessionStatus())
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (plan != null) finish()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun refresh() {
        val current = plan ?: return
        publish(current.durationMs - clock.elapsedMs())
        refreshNotification()
    }

    private fun publish(remainingMs: Long) {
        SessionBus.publish(SessionStatus(plan, phase, remainingMs, clock.paused))
    }

    private fun refreshNotification() {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Meditation session", NotificationManager.IMPORTANCE_LOW),
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Meditating · ${plan?.title.orEmpty()}")
            .setContentText(if (clock.paused) "Paused" else "Focus on your breath")
            .setContentIntent(open)
            .setOngoing(true)
        if (phase == Phase.Meditating) {
            builder.addAction(
                if (clock.paused) action("Resume", ACTION_RESUME, 2) else action("Pause", ACTION_PAUSE, 2),
            )
        }
        return builder.addAction(action("Stop", ACTION_STOP, 1)).build()
    }

    private fun action(label: String, intentAction: String, requestCode: Int): Notification.Action {
        val intent = PendingIntent.getService(
            this, requestCode, Intent(this, MeditationService::class.java).setAction(intentAction),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Action.Builder(null, label, intent).build()
    }

    companion object {
        private const val ACTION_STOP = "com.kyogi.STOP"
        private const val ACTION_PAUSE = "com.kyogi.PAUSE"
        private const val ACTION_RESUME = "com.kyogi.RESUME"
        private const val EXTRA_PLAN = "plan"
        private const val EXTRA_SPEED = "speed"
        private const val CHANNEL_ID = "session"
        private const val NOTIFICATION_ID = 1
        private const val TICK_MS = 250L
        private const val COUNTDOWN_MS = 10_000L
        private const val WAKE_LOCK_MARGIN_MS = 60 * 60_000L

        fun start(context: Context, plan: SessionPlan, speed: Float = 1f) {
            context.startForegroundService(
                Intent(context, MeditationService::class.java)
                    .putExtra(EXTRA_PLAN, plan.id)
                    .putExtra(EXTRA_SPEED, speed),
            )
        }

        fun stop(context: Context) = send(context, ACTION_STOP)
        fun pause(context: Context) = send(context, ACTION_PAUSE)
        fun resume(context: Context) = send(context, ACTION_RESUME)

        private fun send(context: Context, action: String) {
            context.startService(Intent(context, MeditationService::class.java).setAction(action))
        }
    }
}
