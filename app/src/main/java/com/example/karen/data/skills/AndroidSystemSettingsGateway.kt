package com.example.karen.data.skills

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.example.karen.domain.skills.SettingsPanel
import com.example.karen.domain.skills.SystemSettingsGateway

class AndroidSystemSettingsGateway(private val context: Context) : SystemSettingsGateway {

    override fun openPanel(panel: SettingsPanel): Boolean {
        val intent = when (panel) {
            SettingsPanel.WIFI -> Intent(Settings.ACTION_WIFI_SETTINGS)
            SettingsPanel.BLUETOOTH -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            SettingsPanel.DISPLAY -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
            SettingsPanel.SOUND -> Intent(Settings.ACTION_SOUND_SETTINGS)
            SettingsPanel.BATTERY -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            SettingsPanel.LOCATION -> Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            SettingsPanel.AIRPLANE -> Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            SettingsPanel.APP_DETAILS -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            SettingsPanel.GENERAL -> Intent(Settings.ACTION_SETTINGS)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
