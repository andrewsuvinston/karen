package com.example.karen.domain.chat

import kotlinx.coroutines.flow.StateFlow

data class PendingConfirmation(
    val prompt: String
)

interface ChatRepository {
    val messages: StateFlow<List<ChatMessage>>
    val pendingConfirmation: StateFlow<PendingConfirmation?>
    suspend fun sendUserMessage(text: String)
    suspend fun confirmPendingAction()
    fun cancelPendingAction()
    fun clearHistory()
}
