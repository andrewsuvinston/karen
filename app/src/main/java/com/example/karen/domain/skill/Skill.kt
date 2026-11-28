package com.example.karen.domain.skill

/**
 * Plugin contract for every assistant ability in Karen.
 */
interface Skill {
    val name: String
    val description: String
    val examples: List<String>

    fun matches(text: String): Boolean

    suspend fun execute(text: String): SkillResult
}
