package com.example.data.service

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import com.example.data.srs.FuriganaParser
import java.util.Locale

class JapaneseTtsHelper(
    context: Context,
    private val onUnavailable: () -> Unit = {}
) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = TextToSpeech(appContext, this)
    private var isReady: Boolean = false
    private var isJapaneseAvailable: Boolean = false

    val engineLabel: String
        get() {
            val engine = tts ?: return ""
            val defaultPkg = engine.defaultEngine ?: return ""
            return engine.engines.firstOrNull { it.name == defaultPkg }?.label ?: defaultPkg
        }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val engine = tts
            var result = engine?.setLanguage(Locale.JAPAN) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                result = engine?.setLanguage(Locale.JAPANESE) ?: TextToSpeech.LANG_NOT_SUPPORTED
            }
            isJapaneseAvailable = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            isReady = true
        } else {
            isReady = false
            isJapaneseAvailable = false
        }
    }

    fun speak(rawText: String) {
        val clean = FuriganaParser.stripFurigana(rawText).trim()
        if (clean.isEmpty()) return
        if (!isReady || !isJapaneseAvailable) {
            onUnavailable()
            return
        }
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "card_${clean.hashCode()}")
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    companion object {
        fun openSystemTtsSettings(context: Context) {
            val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
                // Fallback ignored if OEM device omits direct TTS settings intent
            }
        }
    }
}
