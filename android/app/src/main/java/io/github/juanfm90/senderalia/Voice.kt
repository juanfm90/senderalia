package io.github.juanfm90.senderalia

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/** Lee los avisos con la voz del móvil. Si suena música, la baja mientras habla. */
class Voice(c: Context) {
    private val audio = c.getSystemService(AudioManager::class.java)
    private val how = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(how).build()
    private var ready = false
    private var waiting: String? = null
    private lateinit var tts: TextToSpeech

    init { tts = TextToSpeech(c) { if (it == TextToSpeech.SUCCESS) prepare() } }

    @Synchronized
    private fun prepare() {
        android.util.Log.i("VOZ", "es-ES: ${tts.isLanguageAvailable(Locale("es", "ES"))} motor ${tts.defaultEngine}")
        if (tts.setLanguage(Locale("es", "ES")) < TextToSpeech.LANG_AVAILABLE) return // sin voz en español, mejor callar
        tts.setAudioAttributes(how)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) { android.util.Log.i("VOZ", "empieza a hablar") }
            override fun onDone(id: String?) { android.util.Log.i("VOZ", "termina"); audio.abandonAudioFocusRequest(focus) }
            @Deprecated("Lo llaman los Android antiguos") override fun onError(id: String?) { audio.abandonAudioFocusRequest(focus) }
        })
        ready = true
        waiting?.let { waiting = null; say(it) }
    }

    @Synchronized
    fun say(text: String) {
        android.util.Log.i("VOZ", "listo=$ready $text")
        if (!ready) { waiting = text; return }
        audio.requestAudioFocus(focus)
        if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "aviso") != TextToSpeech.SUCCESS) audio.abandonAudioFocusRequest(focus)
    }

    fun close() { audio.abandonAudioFocusRequest(focus); tts.shutdown() }
}
