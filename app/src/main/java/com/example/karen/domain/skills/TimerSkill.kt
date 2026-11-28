package com.example.karen.domain.skills

import com.example.karen.domain.router.FuzzyMatcher
import com.example.karen.domain.skill.Skill
import com.example.karen.domain.skill.SkillResult

class TimerSkill(
    private val gateway: AlarmGateway
) : Skill {
    override val name = "Timers"
    override val description = "Start a countdown timer in seconds, minutes, or hours."
    override val examples = listOf("Set a timer for 10 minutes", "Timer 30 seconds")

    private val durationRegex = Regex(
        "(\\d+)\\s*(h|hr|hrs|hour|hours|m|min|mins|minute|minutes|s|sec|secs|second|seconds)\\b",
        RegexOption.IGNORE_CASE
    )

    override fun matches(text: String): Boolean {
        val norm = FuzzyMatcher.normalize(text)
        if (norm.isEmpty()) return false
        return norm.contains("timer") ||
            norm.contains("countdown") ||
            norm.split(" ").any { FuzzyMatcher.similarity(it, "timer") >= 0.78 }
    }

    override suspend fun execute(text: String): SkillResult {
        val totalSeconds = parseDurationSeconds(text)
            ?: return SkillResult.Error("Please specify a duration, like 'Set a timer for 5 minutes'.")

        if (totalSeconds <= 0) {
            return SkillResult.Error("Timer duration must be greater than zero.")
        }

        return if (gateway.setTimer(totalSeconds, "Karen Timer")) {
            SkillResult.Success("Starting a timer for ${formatDuration(totalSeconds)}.")
        } else {
            SkillResult.Unsupported("I can't do that on this phone.")
        }
    }

    internal fun parseDurationSeconds(text: String): Int? {
        val matches = durationRegex.findAll(text).toList()
        if (matches.isEmpty()) return null
        var total = 0
        for (m in matches) {
            val amount = m.groupValues[1].toIntOrNull() ?: continue
            val unit = m.groupValues[2].lowercase()
            total += when {
                unit.startsWith("h") -> amount * 3600
                unit.startsWith("m") -> amount * 60
                else -> amount
            }
        }
        return total
    }

    private fun formatDuration(seconds: Int): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return buildList {
            if (h > 0) add("$h hr")
            if (m > 0) add("$m min")
            if (s > 0) add("$s sec")
        }.joinToString(" ")
    }
}
