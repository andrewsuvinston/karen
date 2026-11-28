package com.example.karen.domain.skills

import com.example.karen.domain.router.FuzzyMatcher
import com.example.karen.domain.skill.Skill
import com.example.karen.domain.skill.SkillResult

class SystemSettingsSkill(
    private val gateway: SystemSettingsGateway
) : Skill {
    override val name = "System Settings"
    override val description = "Open Wi-Fi, Bluetooth, Display, Sound/DND, Battery, or System settings."
    override val examples = listOf("Open Wi-Fi settings", "Open Bluetooth settings", "Turn on Do Not Disturb")

    private val panelRules: List<Pair<SettingsPanel, List<String>>> = listOf(
        SettingsPanel.WIFI to listOf("wifi", "wi fi", "wi-fi", "wfi", "internet"),
        SettingsPanel.BLUETOOTH to listOf("bluetooth", "bluetoth", "blutooth", "bt"),
        SettingsPanel.DISPLAY to listOf("brightness", "brightnes", "display", "screen"),
        SettingsPanel.SOUND to listOf("do not disturb", "dnd", "sound", "ringtone", "vibration"),
        SettingsPanel.BATTERY to listOf("battery", "batery", "power"),
        SettingsPanel.LOCATION to listOf("location", "gps"),
        SettingsPanel.AIRPLANE to listOf("airplane", "flight mode"),
        SettingsPanel.APP_DETAILS to listOf("app settings", "app info", "karen settings")
    )

    private val triggerVerbs = Regex("\\b(open|show|go to|launch|settings|setting|panel|turn on|enable)\\b", RegexOption.IGNORE_CASE)

    override fun matches(text: String): Boolean {
        val norm = FuzzyMatcher.normalize(text)
        if (norm.isEmpty()) return false
        if (norm == "settings" || norm == "open settings" || norm == "system settings") return true
        val hasTrigger = triggerVerbs.containsMatchIn(norm)
        return hasTrigger && detectPanel(norm) != null
    }

    override suspend fun execute(text: String): SkillResult {
        val norm = FuzzyMatcher.normalize(text)
        val panel = if (norm == "settings" || norm == "open settings" || norm == "system settings") {
            SettingsPanel.GENERAL
        } else {
            detectPanel(norm) ?: SettingsPanel.GENERAL
        }

        return if (gateway.openPanel(panel)) {
            SkillResult.Success("Opened ${panel.label} settings.")
        } else {
            SkillResult.Unsupported("I can't do that on this phone.")
        }
    }

    internal fun detectPanel(norm: String): SettingsPanel? {
        for ((panel, terms) in panelRules) {
            if (terms.any { norm.contains(it) }) return panel
        }
        val tokens = norm.split(" ").filter { it.length >= 4 }
        for ((panel, terms) in panelRules) {
            for (term in terms) {
                if (!term.contains(" ") && tokens.any { FuzzyMatcher.similarity(it, term) >= 0.78 }) {
                    return panel
                }
            }
        }
        return null
    }
}
