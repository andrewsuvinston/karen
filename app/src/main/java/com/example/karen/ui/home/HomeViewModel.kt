package com.example.karen.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.karen.domain.chat.ChatMessage
import com.example.karen.domain.chat.ChatRepository
import com.example.karen.domain.chat.PendingConfirmation
import com.example.karen.domain.settings.AppSettings
import com.example.karen.domain.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String = "",
    val liveTranscript: String = "",
    val isListening: Boolean = false,
    val isOnlineActive: Boolean = false,
    val statusHint: String? = null,
    val pendingConfirmation: PendingConfirmation? = null
)

class HomeViewModel(
    private val chatRepository: ChatRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val _inputText = MutableStateFlow("")
    private val _liveTranscript = MutableStateFlow("")
    private val _isListening = MutableStateFlow(false)
    private val _statusHint = MutableStateFlow<String?>(null)

    val uiState: StateFlow<HomeUiState> = combine(
        chatRepository.messages,
        _inputText,
        _liveTranscript,
        _isListening,
        settingsRepository.settings,
        _statusHint,
        chatRepository.pendingConfirmation
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val messages = values[0] as List<ChatMessage>
        val inputText = values[1] as String
        val liveTranscript = values[2] as String
        val isListening = values[3] as Boolean
        val settings = values[4] as AppSettings
        val statusHint = values[5] as String?
        val pending = values[6] as PendingConfirmation?
        HomeUiState(
            messages = messages,
            inputText = inputText,
            liveTranscript = liveTranscript,
            isListening = isListening,
            isOnlineActive = settings.isOnlineActive,
            statusHint = statusHint,
            pendingConfirmation = pending
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = HomeUiState()
    )

    fun onInputChanged(text: String) {
        _inputText.value = text
    }

    fun sendTextMessage() {
        val text = _inputText.value.trim()
        if (text.isEmpty()) return
        _inputText.value = ""
        viewModelScope.launch {
            chatRepository.sendUserMessage(text)
        }
    }

    fun confirmPendingAction() {
        viewModelScope.launch {
            chatRepository.confirmPendingAction()
        }
    }

    fun cancelPendingAction() {
        chatRepository.cancelPendingAction()
    }

    fun onMicClicked() {
        val next = !_isListening.value
        _isListening.value = next
        _liveTranscript.value = if (next) {
            "Listening (Phase 3 will enable on-device STT)..."
        } else {
            ""
        }
        _statusHint.value = if (next) {
            "Voice capture is a visual stub in Phase 2. Use text input below."
        } else {
            null
        }
    }

    fun clearChat() {
        chatRepository.clearHistory()
    }
}
