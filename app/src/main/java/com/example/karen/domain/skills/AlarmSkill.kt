package com.example.karen.domain.skills

import com.example.karen.domain.router.FuzzyMatcher
import com.example.karen.domain.skill.Skill
import com.example.karen.domain.skill.SkillResult

class AlarmSkill(
    private val gateway: AlarmGateway
) : Skill {
    override val name = "Alarms"
    override val description = "Set an alarm for a specific time or show existing alarms."
    override val examples = listOf("Set an alarm for 7:30 AM", "Wake me up at 6 AM", "Show alarms")

    private val alarmKeywords = listOf("alarm", "alram", "alarms", "wake me", "wake up")
    private val showAlarmsRegex = Regex("\\b(show|open|list|view)\\b.*\\b(alarm|alarms|alram)\\b", RegexOption.IGNORE_CASE)
    private val timeRegex = Regex("\\b(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm|a\\.m\\.|p\\.m\\.)?\\b", RegexOption.IGNORE_CASE)

    override fun matches(text: String): Boolean {
        val norm = FuzzyMatcher.normalize(text)
        if (norm.isEmpty()) return false
        return alarmKeywords.any { norm.contains(it) } ||
            norm.split(" ").any { FuzzyMatcher.similarity(it, "alarm") >= 0.78 }
    }

    override suspend fun execute(text: String): SkillResult {
        if (showAlarmsRegex.containsMatchIn(text)) {
            return if (gateway.showAlarms()) {
                SkillResult.Success("Opening your alarms.")
            } else {
                SkillResult.Unsupported("I can't do that on this phone.")
            }
        }

        val parsed = parseTime(text)
            ?: return SkillResult.Error("Please specify a time for the alarm, like 'Set an alarm for 7:30 AM'.")

        val (hour24, minute) = parsed
        val formatted = String.format("%02d:%02d", hour24, minute)
        return if (gateway.setAlarm(hour24, minute, "Karen Alarm")) {
            SkillResult.Success("Setting an alarm for $formatted.")
        } else {
            SkillResult.Unsupported("I can't do that on this phone.")
        }
    }

    internal fun parseTime(text: String): Pair<Int, Int>? {
        val match = timeRegex.find(text) ?: return null
        val rawHour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: 0
        val meridiem = match.groupValues[3].lowercase().replace(".", "")

        if (minute !in 0..59) return null
        val hour24 = when {
            meridiem == "pm" && rawHour in 1..11 -> rawHour + 12
            meridiem == "am" && rawHour == 12 -> 0
            meridiem == "am" && rawHour in 1..11 -> rawHour
            meridiem == "pm" && rawHour == 12 -> 12
            meridiem.isEmpty() && rawHour in 0..23 -> rawHour
            else -> return null
        }
        return hour24 to minute
    }
}
