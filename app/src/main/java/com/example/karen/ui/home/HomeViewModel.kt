package com.example.karen.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.karen.domain.chat.ChatMessage
import com.example.karen.domain.chat.ChatRepository
import com.example.karen.domain.chat.MessageSource
import com.example.karen.domain.chat.PendingConfirmation
import com.example.karen.domain.settings.AppSettings
import com.example.karen.domain.settings.SettingsRepository
import com.example.karen.domain.voice.SpeechRecognizerEngine
import com.example.karen.domain.voice.SpeechSynthesizer
import com.example.karen.domain.voice.SttState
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
    val isLoadingSpeechModel: Boolean = false,
    val isSpeaking: Boolean = false,
    val isOnlineActive: Boolean = false,
    val statusHint: String? = null,
    val pendingConfirmation: PendingConfirmation? = null
)

class HomeViewModel(
    private val chatRepository: ChatRepository,
    private val settingsRepository: SettingsRepository,
    private val speechRecognizer: SpeechRecognizerEngine,
    private val speechSynthesizer: SpeechSynthesizer
) : ViewModel() {

    private val _inputText = MutableStateFlow("")
    private val _statusHint = MutableStateFlow<String?>(null)
    private var lastSpokenMessageId: String? = chatRepository.messages.value.lastOrNull()?.id

    init {
        viewModelScope.launch {
            chatRepository.messages.collect { list ->
                val latest = list.lastOrNull() ?: return@collect
                if (!latest.isFromUser &&
                    latest.source != MessageSource.SYSTEM &&
                    latest.id != lastSpokenMessageId
                ) {
                    lastSpokenMessageId = latest.id
                    val s = settingsRepository.settings.value
                    if (s.ttsEnabled && speechRecognizer.state.value !is SttState.Listening) {
                        speechSynthesizer.updateConfig(s.ttsSpeed, s.ttsPitch, s.ttsVoiceName)
                        speechSynthesizer.speak(latest.text)
                    }
                }
            }
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        chatRepository.messages,
        _inputText,
        speechRecognizer.partialText,
        speechRecognizer.state,
        settingsRepository.settings,
        _statusHint,
        chatRepository.pendingConfirmation,
        speechSynthesizer.isSpeaking
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val messages = values[0] as List<ChatMessage>
        val inputText = values[1] as String
        val partialText = values[2] as String
        val sttState = values[3] as SttState
        val settings = values[4] as AppSettings
        val statusHint = values[5] as String?
        val pending = values[6] as PendingConfirmation?
        val isSpeaking = values[7] as Boolean

        val effectiveHint = when (sttState) {
            is SttState.LoadingModel -> "Loading offline speech model..."
            is SttState.Listening -> "Listening... Tap mic again to stop."
            is SttState.Error -> sttState.message
            SttState.Idle -> statusHint
        }

        HomeUiState(
            messages = messages,
            inputText = inputText,
            liveTranscript = partialText,
            isListening = sttState is SttState.Listening,
            isLoadingSpeechModel = sttState is SttState.LoadingModel,
            isSpeaking = isSpeaking,
            isOnlineActive = settings.isOnlineActive,
            statusHint = effectiveHint,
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

    fun togglePushToTalk(hasMicPermission: Boolean) {
        if (!hasMicPermission) {
            _statusHint.value = "Microphone permission is needed for push-to-talk."
            return
        }

        // Always stop TTS before listening so Karen never hears itself
        speechSynthesizer.stop()

        val currentState = speechRecognizer.state.value
        if (currentState is SttState.Listening || currentState is SttState.LoadingModel) {
            speechRecognizer.stopListening()
            return
        }

        _statusHint.value = null
        viewModelScope.launch {
            speechRecognizer.startListening { finalTranscript ->
                viewModelScope.launch {
                    chatRepository.sendUserMessage(finalTranscript)
                }
            }
        }
    }

    fun stopSpeaking() {
        speechSynthesizer.stop()
    }

    fun confirmPendingAction() {
        viewModelScope.launch {
            chatRepository.confirmPendingAction()
        }
    }

    fun cancelPendingAction() {
        chatRepository.cancelPendingAction()
    }

    fun clearChat() {
        speechSynthesizer.stop()
        chatRepository.clearHistory()
    }
}
