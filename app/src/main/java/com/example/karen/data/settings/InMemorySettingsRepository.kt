package com.example.karen.data.settings

import com.example.karen.domain.settings.AppSettings
import com.example.karen.domain.settings.SettingsRepository
import com.example.karen.domain.voice.SpeechModelOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class InMemorySettingsRepository : SettingsRepository {
    private val _settings = MutableStateFlow(AppSettings())
    override val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    override fun updateWakePhrase(phrase: String) {
        val cleaned = phrase.trim().ifEmpty { "Hey Karen" }
        _settings.update { it.copy(wakePhrase = cleaned) }
    }

    override fun setLowRamMode(enabled: Boolean) {
        _settings.update { it.copy(lowRamMode = enabled) }
    }

    override fun setBatterySaverMode(enabled: Boolean) {
        _settings.update { it.copy(batterySaverMode = enabled) }
    }

    override fun setOnlineActive(active: Boolean) {
        _settings.update { it.copy(isOnlineActive = active) }
    }

    override fun setTtsEnabled(enabled: Boolean) {
        _settings.update { it.copy(ttsEnabled = enabled) }
    }

    override fun setTtsSpeed(speed: Float) {
        _settings.update { it.copy(ttsSpeed = speed.coerceIn(0.5f, 2.0f)) }
    }

    override fun setTtsPitch(pitch: Float) {
        _settings.update { it.copy(ttsPitch = pitch.coerceIn(0.5f, 2.0f)) }
    }

    override fun setTtsVoiceName(voiceName: String?) {
        _settings.update { it.copy(ttsVoiceName = voiceName) }
    }

    override fun setSelectedSttModel(model: SpeechModelOption) {
        _settings.update { it.copy(selectedSttModel = model) }
    }
}
