package com.example.ui.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class TtsStatus {
    INITIALIZING,
    READY,
    MISSING_DATA,
    UNAVAILABLE
}

class LithuanianTtsManager(context: Context) : TextToSpeech.OnInitListener {
    private val _status = MutableStateFlow(TtsStatus.INITIALIZING)
    val status: StateFlow<TtsStatus> = _status.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private var tts: TextToSpeech? = try {
        TextToSpeech(context.applicationContext, this)
    } catch (_: Throwable) {
        _status.value = TtsStatus.UNAVAILABLE
        null
    }

    override fun onInit(initStatus: Int) {
        val engine = tts
        if (initStatus != TextToSpeech.SUCCESS || engine == null) {
            _status.value = TtsStatus.UNAVAILABLE
            return
        }

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                _isSpeaking.value = false
            }
        })

        val localeLtLt = Locale.forLanguageTag("lt-LT")
        val localeLt = Locale.forLanguageTag("lt")
        val availabilityLtLt = engine.isLanguageAvailable(localeLtLt)
        val availabilityLt = engine.isLanguageAvailable(localeLt)

        when {
            availabilityLtLt >= TextToSpeech.LANG_AVAILABLE -> {
                engine.language = localeLtLt
                _status.value = TtsStatus.READY
            }
            availabilityLt >= TextToSpeech.LANG_AVAILABLE -> {
                engine.language = localeLt
                _status.value = TtsStatus.READY
            }
            availabilityLtLt == TextToSpeech.LANG_MISSING_DATA ||
                availabilityLt == TextToSpeech.LANG_MISSING_DATA -> {
                engine.language = localeLtLt
                _status.value = TtsStatus.MISSING_DATA
            }
            else -> {
                _status.value = TtsStatus.UNAVAILABLE
            }
        }
    }

    fun speak(
        text: String,
        speechRate: Float = 0.9f,
        pitch: Float = 1.0f
    ): Boolean {
        val engine = tts ?: return false
        if (text.isBlank()) return false
        if (_status.value == TtsStatus.UNAVAILABLE || _status.value == TtsStatus.INITIALIZING) {
            return false
        }
        return runCatching {
            engine.setSpeechRate(speechRate.coerceIn(0.5f, 1.5f))
            engine.setPitch(pitch.coerceIn(0.7f, 1.4f))
            val result = engine.speak(
                text,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "lt_tts_${System.currentTimeMillis()}"
            )
            result == TextToSpeech.SUCCESS
        }.getOrDefault(false)
    }

    fun stop() {
        runCatching { tts?.stop() }
        _isSpeaking.value = false
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        _isSpeaking.value = false
    }
}
