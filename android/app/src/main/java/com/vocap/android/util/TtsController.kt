package com.vocap.android.util

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/** 系统 TTS 封装：英文（美音）+ 中文释义朗读。 */
class TtsController(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    @Volatile
    private var enOk = false
    @Volatile
    private var zhOk = false

    fun init() {
        if (tts != null) return
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val t = tts ?: return@TextToSpeech
                enOk = t.setLanguage(Locale.US) >= TextToSpeech.LANG_AVAILABLE
                zhOk = t.setLanguage(Locale.SIMPLIFIED_CHINESE) >= TextToSpeech.LANG_AVAILABLE
            }
        }
    }

    fun hasChinese(): Boolean = zhOk

    fun speak(text: String, chinese: Boolean = false, rate: Float = 1.0f, british: Boolean = false) {
        val t = tts ?: return
        if (text.isBlank()) return
        val ok = if (chinese) zhOk else enOk
        if (!ok) return
        t.setLanguage(
            when {
                chinese -> Locale.SIMPLIFIED_CHINESE
                british -> Locale.UK
                else -> Locale.US
            }
        )
        t.setSpeechRate(rate)
        t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "vocap-${System.nanoTime()}")
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
