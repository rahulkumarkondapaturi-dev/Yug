package com.example.engine

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.model.VideoLanguage
import com.example.data.model.VoiceGender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class TtsState(
    val isReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val activeSceneNumber: Int? = null,
    val languageSupported: Boolean = true,
    val statusMessage: String = "Initializing device voice engine...",
)

/**
 * Real on-device TextToSpeech engine for auditioning Hindi, English, and Telugu narration.
 */
class NarrationTtsEngine(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var onUtteranceDoneCallback: ((Int?) -> Unit)? = null

    private val _state = MutableStateFlow(TtsState())
    val state: StateFlow<TtsState> = _state.asStateFlow()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    val sceneNum = utteranceId?.removePrefix("scene_")?.toIntOrNull()
                    _state.value = _state.value.copy(
                        isSpeaking = true,
                        activeSceneNumber = sceneNum,
                    )
                }

                override fun onDone(utteranceId: String?) {
                    val sceneNum = utteranceId?.removePrefix("scene_")?.toIntOrNull()
                    _state.value = _state.value.copy(
                        isSpeaking = false,
                        activeSceneNumber = null,
                    )
                    onUtteranceDoneCallback?.invoke(sceneNum)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _state.value = _state.value.copy(
                        isSpeaking = false,
                        activeSceneNumber = null,
                        statusMessage = "Voice playback error. Check device TTS voice packs.",
                    )
                }
            })
            _state.value = _state.value.copy(
                isReady = true,
                statusMessage = "Device TTS ready",
            )
        } else {
            Log.w("NarrationTtsEngine", "TTS init failed with status $status")
            _state.value = _state.value.copy(
                isReady = false,
                statusMessage = "Device TTS unavailable on this emulator/device.",
            )
        }
    }

    fun speakScene(
        sceneNumber: Int,
        text: String,
        language: VideoLanguage,
        voiceGender: VoiceGender,
        onDone: ((Int?) -> Unit)? = null,
    ) {
        val engine = tts ?: return
        if (!_state.value.isReady) return
        onUtteranceDoneCallback = onDone

        val result = engine.setLanguage(language.locale)
        val supported = result != TextToSpeech.LANG_MISSING_DATA &&
            result != TextToSpeech.LANG_NOT_SUPPORTED
        if (!supported) {
            // Fall back to English locale only so audio remains audible, and disclose it transparently
            engine.setLanguage(Locale.US)
        }

        engine.setPitch(voiceGender.pitch)
        engine.setSpeechRate(voiceGender.speechRate)

        _state.value = _state.value.copy(
            languageSupported = supported,
            statusMessage = if (supported) {
                "Speaking ${language.displayName} (${voiceGender.label})"
            } else {
                "${language.displayName} TTS pack not installed on device — using fallback voice"
            },
        )

        engine.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "scene_$sceneNumber",
        )
    }

    fun stop() {
        tts?.stop()
        _state.value = _state.value.copy(
            isSpeaking = false,
            activeSceneNumber = null,
        )
    }

    fun release() {
        onUtteranceDoneCallback = null
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
