package com.example.karen.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.karen.domain.settings.AppSettings
import com.example.karen.domain.settings.SettingsRepository
import com.example.karen.services.DeviceMemoryMonitor
import com.example.karen.services.MemorySnapshot
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    memoryMonitor: DeviceMemoryMonitor
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings

    val memorySnapshot: StateFlow<MemorySnapshot> = memoryMonitor
        .observeMemory(intervalMs = 2000L)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = memoryMonitor.currentSnapshot()
        )

    fun updateWakePhrase(phrase: String) {
        settingsRepository.updateWakePhrase(phrase)
    }

    fun setLowRamMode(enabled: Boolean) {
        settingsRepository.setLowRamMode(enabled)
    }

    fun setBatterySaverMode(enabled: Boolean) {
        settingsRepository.setBatterySaverMode(enabled)
    }
}
