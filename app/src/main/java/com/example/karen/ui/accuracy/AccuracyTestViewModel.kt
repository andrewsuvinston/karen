package com.example.karen.ui.accuracy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.karen.data.voice.MultiModelSpeechRecognizerEngine
import com.example.karen.data.voice.SpeechModelManager
import com.example.karen.domain.router.IntentRouter
import com.example.karen.domain.settings.SettingsRepository
import com.example.karen.domain.voice.SpeechModelOption
import com.example.karen.domain.voice.SttState
import com.example.karen.domain.voice.WerCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccuracyPhrase(
    val index: Int,
    val reference: String,
    val expectedSkillName: String?
)

data class PhraseResult(
    val phrase: AccuracyPhrase,
    val hypothesis: String,
    val wer: Double,
    val commandMatched: Boolean,
    val loadTimeMs: Long,
    val transcribeTimeMs: Long
)

data class ModelAccuracySummary(
    val model: SpeechModelOption,
    val results: List<PhraseResult>
) {
    val count: Int get() = results.size
    val avgWerPercent: Double
        get() = if (results.isEmpty()) 0.0 else results.map { it.wer }.average() * 100.0
    val commandSuccessPercent: Double
        get() {
            val cmds = results.filter { it.phrase.expectedSkillName != null }
            return if (cmds.isEmpty()) 0.0 else cmds.count { it.commandMatched }.toDouble() / cmds.size * 100.0
        }
    val avgLoadMs: Long
        get() = if (results.isEmpty()) 0L else results.map { it.loadTimeMs }.average().toLong()
    val avgTranscribeMs: Long
        get() = if (results.isEmpty()) 0L else results.map { it.transcribeTimeMs }.average().toLong()
}

data class AccuracyUiState(
    val currentIndex: Int = 0,
    val selectedModel: SpeechModelOption = SpeechModelOption.VOSK_EN_US,
    val isModelReady: Boolean = false,
    val isListening: Boolean = false,
    val partialText: String = "",
    val statusMessage: String? = null,
    val summaries: Map<SpeechModelOption, ModelAccuracySummary> = emptyMap()
)

class AccuracyTestViewModel(
    private val modelManager: SpeechModelManager,
    private val speechRecognizer: MultiModelSpeechRecognizerEngine,
    private val settingsRepository: SettingsRepository,
    private val intentRouter: IntentRouter
) : ViewModel() {

    val phrases: List<AccuracyPhrase> = listOf(
        AccuracyPhrase(1, "turn on flashlight", "Flashlight"),
        AccuracyPhrase(2, "turn off flashlight", "Flashlight"),
        AccuracyPhrase(3, "open wifi settings", "System Settings"),
        AccuracyPhrase(4, "open bluetooth settings", "System Settings"),
        AccuracyPhrase(5, "turn on do not disturb", "System Settings"),
        AccuracyPhrase(6, "set an alarm for seven thirty am", "Alarms"),
        AccuracyPhrase(7, "wake me up at six am", "Alarms"),
        AccuracyPhrase(8, "show alarms", "Alarms"),
        AccuracyPhrase(9, "set a timer for five minutes", "Timers"),
        AccuracyPhrase(10, "set a timer for thirty seconds", "Timers"),
        AccuracyPhrase(11, "pause music", "Media & Volume"),
        AccuracyPhrase(12, "play music", "Media & Volume"),
        AccuracyPhrase(13, "next song", "Media & Volume"),
        AccuracyPhrase(14, "previous track", "Media & Volume"),
        AccuracyPhrase(15, "volume up", "Media & Volume"),
        AccuracyPhrase(16, "mute volume", "Media & Volume"),
        AccuracyPhrase(17, "call mom", "Phone Calls"),
        AccuracyPhrase(18, "open calculator", "Open Apps"),
        AccuracyPhrase(19, "open chrome", "Open Apps"),
        AccuracyPhrase(20, "open settings", "System Settings"),
        AccuracyPhrase(21, "what is the capital of india", null),
        AccuracyPhrase(22, "tell me a short joke", null),
        AccuracyPhrase(23, "remember that my bike lock is four eight two one", null),
        AccuracyPhrase(24, "what did i say about my bike lock", null),
        AccuracyPhrase(25, "summarize the news from wikipedia", null),
        AccuracyPhrase(26, "how many kilometers in five miles", null),
        AccuracyPhrase(27, "please remind me to buy milk tomorrow morning", null),
        AccuracyPhrase(28, "why is the sky blue during the day", null),
        AccuracyPhrase(29, "read my latest notifications aloud", null),
        AccuracyPhrase(30, "thank you karen that is all for now", null)
    )

    private val _currentIndex = MutableStateFlow(0)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _summaries = MutableStateFlow<Map<SpeechModelOption, ModelAccuracySummary>>(emptyMap())

    val uiState: StateFlow<AccuracyUiState> = combine(
        _currentIndex,
        settingsRepository.settings,
        speechRecognizer.state,
        speechRecognizer.partialText,
        _statusMessage,
        _summaries
    ) { values ->
        val idx = values[0] as Int
        val settings = values[1] as com.example.karen.domain.settings.AppSettings
        val sttState = values[2] as SttState
        val partial = values[3] as String
        val statusMsg = values[4] as String?
        @Suppress("UNCHECKED_CAST")
        val summaries = values[5] as Map<SpeechModelOption, ModelAccuracySummary>

        AccuracyUiState(
            currentIndex = idx,
            selectedModel = settings.selectedSttModel,
            isModelReady = modelManager.isModelReady(settings.selectedSttModel),
            isListening = sttState is SttState.Listening,
            partialText = partial,
            statusMessage = when (sttState) {
                is SttState.LoadingModel -> "Loading ${settings.selectedSttModel.displayName}..."
                is SttState.Error -> sttState.message
                else -> statusMsg
            },
            summaries = summaries
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AccuracyUiState()
    )

    fun selectModel(option: SpeechModelOption) {
        settingsRepository.setSelectedSttModel(option)
        speechRecognizer.refreshModelAvailability()
    }

    fun nextPhrase() {
        _currentIndex.update { (it + 1) % phrases.size }
    }

    fun previousPhrase() {
        _currentIndex.update { if (it == 0) phrases.lastIndex else it - 1 }
    }

    fun toggleRecordPhrase(hasMicPermission: Boolean) {
        if (!hasMicPermission) {
            _statusMessage.value = "Grant Microphone permission first."
            return
        }
        val currentState = speechRecognizer.state.value
        if (currentState is SttState.Listening || currentState is SttState.LoadingModel) {
            speechRecognizer.stopListening()
            return
        }

        val phrase = phrases[_currentIndex.value]
        val model = settingsRepository.settings.value.selectedSttModel
        _statusMessage.value = null

        viewModelScope.launch {
            speechRecognizer.startListening { hypothesis ->
                val wer = WerCalculator.computeWer(phrase.reference, hypothesis)
                val matchedSkill = intentRouter.findMatchingSkill(hypothesis)
                val commandOk = phrase.expectedSkillName == null ||
                    matchedSkill?.name == phrase.expectedSkillName
                val metrics = speechRecognizer.lastMetrics.value

                val result = PhraseResult(
                    phrase = phrase,
                    hypothesis = hypothesis,
                    wer = wer,
                    commandMatched = commandOk,
                    loadTimeMs = metrics?.loadTimeMs ?: 0L,
                    transcribeTimeMs = metrics?.transcribeTimeMs ?: 0L
                )

                _summaries.update { map ->
                    val existing = map[model]?.results.orEmpty()
                        .filterNot { it.phrase.index == phrase.index } + result
                    map + (model to ModelAccuracySummary(model, existing.sortedBy { it.phrase.index }))
                }

                _statusMessage.value = "Heard: \"$hypothesis\" (WER: ${(wer * 100).toInt()}%)"
                if (_currentIndex.value < phrases.lastIndex) {
                    _currentIndex.update { it + 1 }
                }
            }
        }
    }

    fun buildMarkdownReport(): String {
        val sb = StringBuilder()
        sb.appendLine("| Model | Phrases | Avg WER | Command Success | Avg Load | Avg Transcribe |")
        sb.appendLine("|---|---|---|---|---|---|")
        _summaries.value.values.forEach { s ->
            sb.appendLine(
                "| ${s.model.displayName} | ${s.count}/30 | ${"%.1f".format(s.avgWerPercent)}% | " +
                    "${"%.1f".format(s.commandSuccessPercent)}% | ${s.avgLoadMs} ms | ${s.avgTranscribeMs} ms |"
            )
        }
        return sb.toString()
    }
}
