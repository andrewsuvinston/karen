package com.example.karen.domain.skills

import com.example.karen.domain.router.FuzzyMatcher
import com.example.karen.domain.skill.Skill
import com.example.karen.domain.skill.SkillResult

class OpenAppSkill(
    private val launcher: AppLauncher
) : Skill {
    override val name = "Open Apps"
    override val description = "Open any installed app using fuzzy name matching."
    override val examples = listOf("Open Calculator", "Launch Chrome", "Start Spotify")

    private val openRegex = Regex(
        "^(?:please\\s+)?(?:open|opne|launch|lauch|start|run)\\s+(?:the\\s+)?(.+?)(?:\\s+app)?$",
        RegexOption.IGNORE_CASE
    )

    override fun matches(text: String): Boolean {
        val trimmed = text.trim()
        val match = openRegex.find(trimmed) ?: return false
        val target = match.groupValues[1].trim()
        if (target.isEmpty()) return false
        // Avoid hijacking explicit system settings phrases
        if (target.equals("settings", ignoreCase = true) || target.endsWith("settings", ignoreCase = true)) {
            return false
        }
        return true
    }

    override suspend fun execute(text: String): SkillResult {
        val match = openRegex.find(text.trim()) ?: return SkillResult.Error("Which app should I open?")
        val query = match.groupValues[1].trim()
        val apps = launcher.getLaunchableApps()
        if (apps.isEmpty()) {
            return SkillResult.Unsupported("I can't do that on this phone.")
        }

        val best = FuzzyMatcher.bestMatch(
            query = query,
            items = apps,
            labelSelector = { it.label },
            minScore = 0.55
        )?.first ?: return SkillResult.Error("I couldn't find an installed app matching \"$query\".")

        return if (launcher.launchApp(best.packageName)) {
            SkillResult.Success("Opening ${best.label}.")
        } else {
            SkillResult.Unsupported("I can't do that on this phone.")
        }
    }
}
