package com.example.karen.domain.skill

/**
 * Outcome returned by executing a [Skill].
 */
sealed interface SkillResult {
    data class Success(
        val message: String,
        val speakText: String? = message,
        val requiresConfirmation: Boolean = false,
        val confirmationPrompt: String? = null,
        val pendingAction: (suspend () -> SkillResult)? = null
    ) : SkillResult

    data class Unsupported(
        val message: String = "I can't do that on this phone."
    ) : SkillResult

    data class Error(
        val message: String
    ) : SkillResult
}
