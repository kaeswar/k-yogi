package com.kyogi

import android.content.Context
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener

class Speaker(context: Context) {

    private val handler = Handler(Looper.getMainLooper())
    private var ready = false
    private var onFinished: (() -> Unit)? = null

    private val tts = TextToSpeech(context.applicationContext) { status ->
        ready = status == TextToSpeech.SUCCESS
    }.apply {
        setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
        )
        setSpeechRate(SPEECH_RATE)
        setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) = finished()
            override fun onStop(utteranceId: String?, interrupted: Boolean) = finished()

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = finished()
        })
    }

    fun speak(text: String, onDone: () -> Unit): Boolean {
        if (!ready) return false
        onFinished = onDone
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
        return true
    }

    fun stop() {
        tts.stop()
    }

    fun release() {
        onFinished = null
        tts.shutdown()
    }

    private fun finished() {
        val callback = onFinished ?: return
        onFinished = null
        handler.post(callback)
    }

    private companion object {
        const val SPEECH_RATE = 0.85f
        const val UTTERANCE_ID = "reminder"
    }
}
