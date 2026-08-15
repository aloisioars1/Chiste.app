package com.example.util

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.util.Log
import java.util.Locale

data class TtsLanguageOption(
    val code: String,
    val displayName: String,
    val flagEmoji: String,
    val locale: Locale
)

class TextToSpeechHelper(context: Context, onInitResult: ((Boolean) -> Unit)? = null) {
    private var tts: TextToSpeech? = null
    var isReady: Boolean = false
        private set

    var currentLocale: Locale = Locale.Builder().setLanguage("el").setRegion("GR").build()
        private set

    var currentSpeed: Float = 0.88f
        private set

    var currentPitch: Float = 1.0f
        private set

    val supportedLanguages = listOf(
        TtsLanguageOption("el-GR", "Grego Moderno", "🇬🇷", Locale.Builder().setLanguage("el").setRegion("GR").build()),
        TtsLanguageOption("pt-BR", "Português (Brasil)", "🇧🇷", Locale("pt", "BR")),
        TtsLanguageOption("pt-PT", "Português (Portugal)", "🇵🇹", Locale("pt", "PT")),
        TtsLanguageOption("en-US", "Inglês (EUA)", "🇺🇸", Locale.US),
        TtsLanguageOption("en-GB", "Inglês (Reino Unido)", "🇬🇧", Locale.UK),
        TtsLanguageOption("es-ES", "Espanhol", "🇪🇸", Locale("es", "ES")),
        TtsLanguageOption("fr-FR", "Francês", "🇫🇷", Locale.FRANCE),
        TtsLanguageOption("de-DE", "Alemão", "🇩🇪", Locale.GERMANY),
        TtsLanguageOption("it-IT", "Italiano", "🇮🇹", Locale.ITALY),
        TtsLanguageOption("ru-RU", "Russo", "🇷🇺", Locale("ru", "RU"))
    )

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                applyCurrentSettings()
                isReady = true
            } else {
                isReady = false
            }
            onInitResult?.invoke(isReady)
        }
    }

    private fun applyCurrentSettings() {
        tts?.let { engine ->
            val result = engine.setLanguage(currentLocale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                val fallback = Locale(currentLocale.language)
                engine.setLanguage(fallback)
            }
            engine.setSpeechRate(currentSpeed)
            engine.setPitch(currentPitch)
        }
    }

    fun setLanguage(languageCode: String): Boolean {
        val option = supportedLanguages.find { it.code.equals(languageCode, ignoreCase = true) }
        val targetLocale = option?.locale ?: Locale(languageCode)
        currentLocale = targetLocale
        if (isReady && tts != null) {
            val res = tts?.setLanguage(targetLocale)
            return res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
        }
        return false
    }

    fun setSpeed(speed: Float) {
        currentSpeed = speed.coerceIn(0.4f, 2.0f)
        if (isReady) {
            tts?.setSpeechRate(currentSpeed)
        }
    }

    fun setPitch(pitch: Float) {
        currentPitch = pitch.coerceIn(0.5f, 1.8f)
        if (isReady) {
            tts?.setPitch(currentPitch)
        }
    }

    fun getAvailableVoices(): List<Voice> {
        return try {
            tts?.voices?.filter { voice ->
                voice.locale.language.equals(currentLocale.language, ignoreCase = true)
            }?.sortedBy { it.name } ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun setVoice(voiceName: String): Boolean {
        return try {
            val voice = tts?.voices?.find { it.name == voiceName }
            if (voice != null) {
                tts?.voice = voice
                true
            } else false
        } catch (e: Exception) {
            false
        }
    }

    fun speak(text: String, stripArticle: Boolean = false, forceGreek: Boolean = false) {
        if (!isReady || tts == null) {
            Log.w("TTS", "TextToSpeech not ready yet")
            return
        }

        if (forceGreek && !currentLocale.language.equals("el", ignoreCase = true)) {
            tts?.setLanguage(Locale.Builder().setLanguage("el").setRegion("GR").build())
        } else {
            tts?.setLanguage(currentLocale)
        }

        val cleanText = if (stripArticle) {
            text.replace(Regex("^(ο|η|το|Ο|Η|ΤΟ)\\s+"), "")
        } else {
            text
        }
        tts?.stop()
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "chiste_tts_${System.currentTimeMillis()}")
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
