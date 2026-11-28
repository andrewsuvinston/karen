package com.example.karen.domain.voice

import kotlinx.coroutines.flow.StateFlow

data class VoiceOption(
    val name: String,
    val locale: String
)

interface SpeechSynthesizer {
    val isSpeaking: StateFlow<Boolean>
    val availableVoices: StateFlow<List<VoiceOption>>

    fun speak(text: String)
    fun stop()
    fun updateConfig(speed: Float, pitch: Float, voiceName: String?)
    fun shutdown()
}
