package com.example.karen.domain.settings

data class AppSettings(
    val wakePhrase: String = "Hey Karen",
    val lowRamMode: Boolean = false,
    val batterySaverMode: Boolean = false,
    val isOnlineActive: Boolean = false
)
