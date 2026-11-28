package com.example.karen.domain.settings

import com.example.karen.domain.voice.SpeechModelOption
import kotlinx.coroutines.flow.StateFlow

interface SettingsRepository {
    val settings: StateFlow<AppSettings>
    fun updateWakePhrase(phrase: String)
    fun setLowRamMode(enabled: Boolean)
    fun setBatterySaverMode(enabled: Boolean)
    fun setOnlineActive(active: Boolean)
    fun setTtsEnabled(enabled: Boolean)
    fun setTtsSpeed(speed: Float)
    fun setTtsPitch(pitch: Float)
    fun setTtsVoiceName(voiceName: String?)
    fun setSelectedSttModel(model: SpeechModelOption)
}
