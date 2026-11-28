package com.example.karen.domain.chat

import kotlinx.coroutines.flow.StateFlow

interface ChatRepository {
    val messages: StateFlow<List<ChatMessage>>
    suspend fun sendUserMessage(text: String)
    fun clearHistory()
}
