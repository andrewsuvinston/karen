package com.example.karen.domain.voice

import kotlinx.coroutines.flow.StateFlow

sealed interface SttState {
    data object Idle : SttState
    data object LoadingModel : SttState
    data object Listening : SttState
    data class Error(val message: String) : SttState
}

interface SpeechRecognizerEngine {
    val state: StateFlow<SttState>
    val partialText: StateFlow<String>
    val isModelAvailable: StateFlow<Boolean>

    fun refreshModelAvailability()
    suspend fun startListening(onFinalResult: (String) -> Unit)
    fun stopListening()
    fun unloadModel()
}
