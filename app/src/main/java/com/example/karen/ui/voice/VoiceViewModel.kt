package com.example.karen.ui.voice

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.karen.data.voice.ModelDownloadState
import com.example.karen.data.voice.RecognitionMetrics
import com.example.karen.data.voice.SpeechModelManager
import com.example.karen.domain.settings.AppSettings
import com.example.karen.domain.settings.SettingsRepository
import com.example.karen.domain.voice.SpeechModelOption
import com.example.karen.domain.voice.SpeechRecognizerEngine
import com.example.karen.domain.voice.SpeechSynthesizer
import com.example.karen.domain.voice.VoiceOption
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class VoiceViewModel(
    private val modelManager: SpeechModelManager,
    private val speechRecognizer: SpeechRecognizerEngine,
    private val speechSynthesizer: SpeechSynthesizer,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val modelStates: StateFlow<Map<SpeechModelOption, ModelDownloadState>> = modelManager.states
    val settings: StateFlow<AppSettings> = settingsRepository.settings
    val availableVoices: StateFlow<List<VoiceOption>> = speechSynthesizer.availableVoices

    fun selectModel(option: SpeechModelOption) {
        settingsRepository.setSelectedSttModel(option)
        speechRecognizer.refreshModelAvailability()
    }

    fun downloadModel(option: SpeechModelOption) {
        viewModelScope.launch {
            val ok = modelManager.downloadAndInstall(option)
            if (ok) {
                speechRecognizer.refreshModelAvailability()
            }
        }
    }

    fun deleteModel(option: SpeechModelOption) {
        modelManager.deleteModel(option)
        speechRecognizer.refreshModelAvailability()
    }

    fun setTtsEnabled(enabled: Boolean) {
        settingsRepository.setTtsEnabled(enabled)
        if (!enabled) speechSynthesizer.stop()
    }

    fun setTtsSpeed(speed: Float) {
        settingsRepository.setTtsSpeed(speed)
        val s = settingsRepository.settings.value
        speechSynthesizer.updateConfig(s.ttsSpeed, s.ttsPitch, s.ttsVoiceName)
    }

    fun setTtsPitch(pitch: Float) {
        settingsRepository.setTtsPitch(pitch)
        val s = settingsRepository.settings.value
        speechSynthesizer.updateConfig(s.ttsSpeed, s.ttsPitch, s.ttsVoiceName)
    }

    fun selectVoice(voiceName: String) {
        settingsRepository.setTtsVoiceName(voiceName)
        val s = settingsRepository.settings.value
        speechSynthesizer.updateConfig(s.ttsSpeed, s.ttsPitch, s.ttsVoiceName)
    }

    fun testSpeech() {
        val s = settingsRepository.settings.value
        speechSynthesizer.updateConfig(s.ttsSpeed, s.ttsPitch, s.ttsVoiceName)
        speechSynthesizer.speak("Hi, I am Karen. All speech stays on your device.")
    }
}
