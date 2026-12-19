package com.kyogi

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import kotlin.math.max
import kotlin.math.min

class AudioEngine(private val context: Context) {

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes)
        .build()
    private val handler = Handler(Looper.getMainLooper())
    private val speaker = Speaker(context)

    private var music: MediaPlayer? = null
    private var voice: MediaPlayer? = null
    private var musicVolume = 0f
    private var musicTarget = 0f
    private var fadingOut = false
    private var musicDone = false

    private val ramp = object : Runnable {
        override fun run() {
            val player = music ?: return
            val step = if (fadingOut) FADE_STEP else DUCK_STEP
            musicVolume = if (musicVolume < musicTarget) min(musicTarget, musicVolume + step)
            else max(musicTarget, musicVolume - step)
            player.setVolume(musicVolume, musicVolume)
            when {
                musicVolume != musicTarget -> handler.postDelayed(this, RAMP_MS)
                fadingOut -> releaseMusic()
            }
        }
    }

    fun startMusic(sound: Sound, loop: Boolean = true) {
        audioManager.requestAudioFocus(focusRequest)
        musicDone = false
        music = create(sound).apply {
            isLooping = loop
            if (!loop) setOnCompletionListener { musicDone = true }
            setVolume(0f, 0f)
            start()
        }
        rampTo(MUSIC_VOLUME)
    }

    fun play(reminder: Reminder) {
        when (reminder) {
            is Reminder.Voice -> play(reminder.resId)
            is Reminder.Spoken -> if (speaker.speak(reminder.text) { unduck() }) duck()
        }
    }

    fun play(resId: Int, onDone: () -> Unit = {}) {
        voice?.release()
        duck()
        voice = create(resId).apply {
            setOnCompletionListener { player ->
                player.release()
                if (voice === player) voice = null
                unduck()
                onDone()
            }
            start()
        }
    }

    fun pause() {
        music?.pause()
        voice?.pause()
        speaker.stop()
    }

    fun resume() {
        if (!musicDone) music?.start()
        voice?.start()
    }

    fun fadeOutMusic() {
        fadingOut = true
        rampTo(0f)
    }

    fun release() {
        handler.removeCallbacksAndMessages(null)
        speaker.release()
        voice?.release()
        voice = null
        releaseMusic()
        audioManager.abandonAudioFocusRequest(focusRequest)
    }

    private fun releaseMusic() {
        music?.release()
        music = null
    }

    private fun duck() {
        if (!fadingOut) rampTo(DUCKED_VOLUME)
    }

    private fun unduck() {
        if (!fadingOut) rampTo(MUSIC_VOLUME)
    }

    private fun rampTo(volume: Float) {
        musicTarget = volume
        handler.removeCallbacks(ramp)
        handler.post(ramp)
    }

    private fun create(resId: Int) = create(Sound.Res(resId))

    private fun create(sound: Sound) = MediaPlayer().apply {
        setAudioAttributes(attributes)
        setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
        when (sound) {
            is Sound.Res -> context.resources.openRawResourceFd(sound.resId)
                .use { setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            is Sound.File -> setDataSource(sound.path)
        }
        prepare()
    }

    private companion object {
        const val MUSIC_VOLUME = 1f
        const val DUCKED_VOLUME = 0.35f
        const val RAMP_MS = 50L
        const val DUCK_STEP = 0.05f
        const val FADE_STEP = 0.01f
    }
}
