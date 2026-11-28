package com.example.karen.domain.chat

import java.util.UUID

enum class MessageSource {
    USER,
    STUB,
    SKILL,
    LLM,
    WEB,
    SYSTEM
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isFromUser: Boolean,
    val timestampMillis: Long = System.currentTimeMillis(),
    val source: MessageSource = if (isFromUser) MessageSource.USER else MessageSource.STUB,
    val isStreaming: Boolean = false
)
