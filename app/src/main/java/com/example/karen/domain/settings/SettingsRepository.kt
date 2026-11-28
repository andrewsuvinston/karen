package com.example.karen.domain.settings

import kotlinx.coroutines.flow.StateFlow

interface SettingsRepository {
    val settings: StateFlow<AppSettings>
    fun updateWakePhrase(phrase: String)
    fun setLowRamMode(enabled: Boolean)
    fun setBatterySaverMode(enabled: Boolean)
    fun setOnlineActive(active: Boolean)
}
