package com.example.karen.domain.skills

import com.example.karen.domain.skill.SkillResult

data class AppEntry(
    val label: String,
    val packageName: String
)

data class ContactEntry(
    val displayName: String,
    val phoneNumber: String
)

enum class MediaAction {
    PLAY, PAUSE, TOGGLE_PLAY_PAUSE, NEXT, PREVIOUS, STOP,
    VOLUME_UP, VOLUME_DOWN, MUTE, UNMUTE
}

enum class SettingsPanel(val label: String) {
    WIFI("Wi-Fi"),
    BLUETOOTH("Bluetooth"),
    DISPLAY("Display & Brightness"),
    SOUND("Sound & Do Not Disturb"),
    BATTERY("Battery"),
    LOCATION("Location"),
    AIRPLANE("Airplane Mode"),
    APP_DETAILS("App Settings"),
    GENERAL("System Settings")
}

interface AppLauncher {
    fun getLaunchableApps(): List<AppEntry>
    fun launchApp(packageName: String): Boolean
}

interface ContactGateway {
    fun hasContactsPermission(): Boolean
    fun hasCallPermission(): Boolean
    fun findContacts(query: String): List<ContactEntry>
    fun placeCall(phoneNumber: String): Boolean
}

interface AlarmGateway {
    fun setAlarm(hour24: Int, minute: Int, label: String?): Boolean
    fun setTimer(seconds: Int, label: String?): Boolean
    fun showAlarms(): Boolean
}

interface MediaGateway {
    fun performMediaAction(action: MediaAction): SkillResult
}

interface FlashlightGateway {
    fun setFlashlight(enabled: Boolean): SkillResult
}

interface SystemSettingsGateway {
    fun openPanel(panel: SettingsPanel): Boolean
}
