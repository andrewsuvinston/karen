package com.example.karen.data.chat

import com.example.karen.domain.chat.ChatMessage
import com.example.karen.domain.chat.ChatRepository
import com.example.karen.domain.chat.MessageSource
import com.example.karen.domain.skill.Skill
import com.example.karen.domain.skill.SkillResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * In-memory chat repository for Phase 1.
 * Dispatches matching skills if registered, otherwise returns a deterministic Phase 1 stub reply.
 */
class InMemoryChatRepository(
    private val skills: List<Skill> = emptyList()
) : ChatRepository {

    private val _messages = MutableStateFlow(
        listOf(
            ChatMessage(
                text = "Hi, I'm Karen — your offline-first assistant. Type a message below to test the Phase 1 chat shell.",
                isFromUser = false,
                source = MessageSource.SYSTEM
            )
        )
    )
    override val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    override suspend fun sendUserMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        val userMessage = ChatMessage(
            text = trimmed,
            isFromUser = true,
            source = MessageSource.USER
        )
        _messages.update { it + userMessage }

        val matchedSkill = skills.firstOrNull { it.matches(trimmed) }
        val reply = if (matchedSkill != null) {
            when (val result = matchedSkill.execute(trimmed)) {
                is SkillResult.Success -> ChatMessage(
                    text = result.message,
                    isFromUser = false,
                    source = MessageSource.SKILL
                )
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
        } else {
            ChatMessage(
                text = "Phase 1 stub reply: I received \"$trimmed\". Offline skills, speech, and local LLM are coming in the next phases.",
                isFromUser = false,
                source = MessageSource.STUB
            )
        }

        _messages.update { it + reply }
    }

    override fun clearHistory() {
        _messages.value = listOf(
            ChatMessage(
                text = "Chat cleared. Type a message below to talk to Karen.",
                isFromUser = false,
                source = MessageSource.SYSTEM
            )
        )
    }
}
