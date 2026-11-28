package com.example.karen.domain.router

import com.example.karen.domain.skill.Skill
import com.example.karen.domain.skill.SkillResult

/**
 * Deterministic offline intent router. Evaluates registered [Skill]s in priority order
 * before any language model fallback is considered.
 */
class IntentRouter(
    private val skills: List<Skill>
) {
    fun findMatchingSkill(text: String): Skill? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        return skills.firstOrNull { it.matches(trimmed) }
    }

    /**
     * Evaluates a ranked list of STT alternatives and returns the first alternative
     * that matches a registered [Skill], or the top non-blank alternative if none match.
     */
    fun selectBestAlternative(alternatives: List<String>): String {
        val cleaned = alternatives.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return ""
        return cleaned.firstOrNull { findMatchingSkill(it) != null } ?: cleaned.first()
    }

    suspend fun route(text: String): SkillResult? {
        val skill = findMatchingSkill(text) ?: return null
        return skill.execute(text.trim())
    }
}
