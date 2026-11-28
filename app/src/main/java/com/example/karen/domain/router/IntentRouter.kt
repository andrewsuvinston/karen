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

    suspend fun route(text: String): SkillResult? {
        val skill = findMatchingSkill(text) ?: return null
        return skill.execute(text.trim())
    }
}
