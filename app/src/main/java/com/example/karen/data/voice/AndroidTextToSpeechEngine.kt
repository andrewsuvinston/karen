package com.example.karen.data.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.karen.domain.voice.SpeechSynthesizer
import com.example.karen.domain.voice.VoiceOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/**
 * Offline Android TextToSpeech wrapper with speed, pitch, and local voice selection.
 */
class AndroidTextToSpeechEngine(context: Context) : SpeechSynthesizer, TextToSpeech.OnInitListener {

    private val _isSpeaking = MutableStateFlow(false)
    override val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<VoiceOption>>(emptyList())
    override val availableVoices: StateFlow<List<VoiceOption>> = _availableVoices.asStateFlow()

    private var ready = false
    private var speed = 1.0f
    private var pitch = 1.0f
    private var selectedVoiceName: String? = null

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext, this)

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ready = true
            tts.language = Locale.US
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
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
            })
            val offlineVoices = runCatching {
                tts.voices
                    ?.filter { !it.isNetworkConnectionRequired }
                    ?.sortedBy { it.name }
                    ?.map { VoiceOption(name = it.name, locale = it.locale.displayName) }
                    .orEmpty()
            }.getOrDefault(emptyList())
            _availableVoices.value = offlineVoices
            applyConfig()
        }
    }

    override fun speak(text: String) {
        val cleaned = text.trim()
        if (!ready || cleaned.isEmpty()) return
        applyConfig()
        tts.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    override fun stop() {
        if (ready) {
            tts.stop()
        }
        _isSpeaking.value = false
    }

    override fun updateConfig(speed: Float, pitch: Float, voiceName: String?) {
        this.speed = speed.coerceIn(0.5f, 2.0f)
        this.pitch = pitch.coerceIn(0.5f, 2.0f)
        this.selectedVoiceName = voiceName
        if (ready) applyConfig()
    }

    private fun applyConfig() {
        tts.setSpeechRate(speed)
        tts.setPitch(pitch)
        val target = selectedVoiceName ?: return
        runCatching {
            tts.voices?.firstOrNull { it.name == target }?.let { tts.voice = it }
        }
    }

    override fun shutdown() {
        ready = false
        _isSpeaking.value = false
        runCatching { tts.shutdown() }
    }
}
