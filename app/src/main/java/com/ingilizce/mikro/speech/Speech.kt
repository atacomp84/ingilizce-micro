package com.ingilizce.mikro.speech

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/** Long-lived TTS used while the app is open. */
class Speaker(context: Context) : TextToSpeech.OnInitListener {
    @Volatile
    private var ready = false
    private val tts = TextToSpeech(context.applicationContext, this)

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.setLanguage(Locale.US)
            ready = true
        }
    }

    fun speak(text: String, slow: Boolean = false) {
        if (!ready) return
        tts.setSpeechRate(if (slow) 0.6f else 1.0f)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "app")
    }

    fun shutdown() {
        tts.stop()
        tts.shutdown()
    }
}

/** Speaks one sentence from a notification button, then releases the engine. */
object OneShotSpeaker {
    fun speak(context: Context, text: String, onDone: () -> Unit) {
        val handler = Handler(Looper.getMainLooper())
        val finished = AtomicBoolean(false)
        var tts: TextToSpeech? = null

        fun finish() {
            if (finished.compareAndSet(false, true)) {
                handler.post {
                    tts?.shutdown()
                    onDone()
                }
            }
        }

        tts = TextToSpeech(context.applicationContext) { status ->
            val engine = tts
            if (status == TextToSpeech.SUCCESS && engine != null) {
                engine.setLanguage(Locale.US)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        finish()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        finish()
                    }
                })
                engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "notification")
            } else {
                finish()
            }
        }
        // Broadcast receivers get ~10 s; never hold on longer than that.
        handler.postDelayed({ finish() }, 9_000)
    }
}
