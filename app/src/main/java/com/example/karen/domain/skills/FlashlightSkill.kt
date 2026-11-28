package com.example.karen.domain.skills

import com.example.karen.domain.router.FuzzyMatcher
import com.example.karen.domain.skill.Skill
import com.example.karen.domain.skill.SkillResult

class FlashlightSkill(
    private val gateway: FlashlightGateway
) : Skill {
    override val name = "Flashlight"
    override val description = "Turn the device flashlight/torch on or off."
    override val examples = listOf("Turn on flashlight", "Turn off torch")

    private val keywords = listOf("flashlight", "flaslight", "flash light", "torch", "troch")
    private val onPattern = Regex("\\b(on|enable|activate|start)\\b", RegexOption.IGNORE_CASE)
    private val offPattern = Regex("\\b(off|disable|deactivate|stop)\\b", RegexOption.IGNORE_CASE)

    override fun matches(text: String): Boolean {
        val norm = FuzzyMatcher.normalize(text)
        if (norm.isEmpty()) return false
        val hasKeyword = keywords.any { norm.contains(it) } ||
            norm.split(" ").any { FuzzyMatcher.similarity(it, "flashlight") >= 0.75 || FuzzyMatcher.similarity(it, "torch") >= 0.78 }
        return hasKeyword && (onPattern.containsMatchIn(norm) || offPattern.containsMatchIn(norm))
    }

    override suspend fun execute(text: String): SkillResult {
        val norm = FuzzyMatcher.normalize(text)
        val enable = when {
            offPattern.containsMatchIn(norm) -> false
            onPattern.containsMatchIn(norm) -> true
            else -> return SkillResult.Error("Please say whether to turn the flashlight on or off.")
        }
        return gateway.setFlashlight(enable)
    }
}
