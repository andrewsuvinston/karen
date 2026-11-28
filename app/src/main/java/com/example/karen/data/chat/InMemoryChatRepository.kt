package com.example.karen.data.chat

import com.example.karen.domain.chat.ChatMessage
import com.example.karen.domain.chat.ChatRepository
import com.example.karen.domain.chat.MessageSource
import com.example.karen.domain.chat.PendingConfirmation
import com.example.karen.domain.router.IntentRouter
import com.example.karen.domain.skill.Skill
import com.example.karen.domain.skill.SkillResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * In-memory chat repository backed by [IntentRouter] for instant offline skill execution
 * and a confirmation gate for sensitive actions (like placing calls).
 */
class InMemoryChatRepository(
    skills: List<Skill> = emptyList(),
    private val router: IntentRouter = IntentRouter(skills)
) : ChatRepository {

    private var pendingActionLambda: (suspend () -> SkillResult)? = null

    private val _pendingConfirmation = MutableStateFlow<PendingConfirmation?>(null)
    override val pendingConfirmation: StateFlow<PendingConfirmation?> = _pendingConfirmation.asStateFlow()

    private val _messages = MutableStateFlow(
        listOf(
            ChatMessage(
                text = "Hi, I'm Karen — your offline-first assistant. Try 'Turn on flashlight', 'Set a timer for 5 minutes', 'Open Wi-Fi settings', or 'Open Calculator'.",
                isFromUser = false,
                source = MessageSource.SYSTEM
            )
        )
    )
    override val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    override suspend fun sendUserMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        _messages.update {
            it + ChatMessage(text = trimmed, isFromUser = true, source = MessageSource.USER)
        }

        // Handle typed yes/no when a confirmation is active
        if (pendingActionLambda != null) {
            val lower = trimmed.lowercase()
            if (lower in setOf("yes", "y", "confirm", "ok", "sure", "do it")) {
                confirmPendingAction()
                return
            } else if (lower in setOf("no", "n", "cancel", "stop", "never mind")) {
                cancelPendingAction()
                return
            } else {
                // New unrelated command cancels old pending action
                pendingActionLambda = null
                _pendingConfirmation.value = null
            }
        }

        val result = router.route(trimmed)
        val reply = if (result != null) {
            handleSkillResult(result)
        } else {
            ChatMessage(
                text = "No offline skill matched \"$trimmed\". Local LLM fallback will be added in Phase 5.",
                isFromUser = false,
                source = MessageSource.STUB
            )
        }

        _messages.update { it + reply }
    }

    override suspend fun confirmPendingAction() {
        val action = pendingActionLambda ?: return
        pendingActionLambda = null
        _pendingConfirmation.value = null

        val result = runCatching { action() }.getOrElse {
            SkillResult.Unsupported("I can't do that on this phone.")
        }
        val reply = handleSkillResult(result)
        _messages.update { it + reply }
    }

    override fun cancelPendingAction() {
        if (pendingActionLambda == null && _pendingConfirmation.value == null) return
        pendingActionLambda = null
        _pendingConfirmation.value = null
        _messages.update {
            it + ChatMessage(
                text = "Cancelled.",
                isFromUser = false,
                source = MessageSource.SYSTEM
            )
        }
    }

    override fun clearHistory() {
        pendingActionLambda = null
        _pendingConfirmation.value = null
        _messages.value = listOf(
            ChatMessage(
                text = "Chat cleared. Type a command or message below.",
                isFromUser = false,
                source = MessageSource.SYSTEM
            )
        )
    }

    private fun handleSkillResult(result: SkillResult): ChatMessage {
        return when (result) {
            is SkillResult.Success -> {
                if (result.requiresConfirmation && result.pendingAction != null) {
                    pendingActionLambda = result.pendingAction
                    _pendingConfirmation.value = PendingConfirmation(
                        prompt = result.confirmationPrompt ?: result.message
                    )
                }
                ChatMessage(
                    text = result.message,
                    isFromUser = false,
                    source = MessageSource.SKILL
                )
            }
            is SkillResult.Unsupported -> ChatMessage(
                text = result.message,
                isFromUser = false,
                source = MessageSource.SKILL
            )
            is SkillResult.Error -> ChatMessage(
                text = result.message,
                isFromUser = false,
                source = MessageSource.SKILL
            )
        }
    }
}
