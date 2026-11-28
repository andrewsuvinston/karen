package com.example.karen.domain.settings

import com.example.karen.domain.voice.SpeechModelOption

data class AppSettings(
    val wakePhrase: String = "Hey Karen",
    val lowRamMode: Boolean = false,
    val batterySaverMode: Boolean = false,
    val isOnlineActive: Boolean = false,
    val ttsEnabled: Boolean = true,
    val ttsSpeed: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val ttsVoiceName: String? = null,
    val selectedSttModel: SpeechModelOption = SpeechModelOption.VOSK_EN_US
)
