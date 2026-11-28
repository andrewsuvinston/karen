package com.example.karen.data.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.SystemClock
import com.example.karen.domain.router.IntentRouter
import com.example.karen.domain.settings.SettingsRepository
import com.example.karen.domain.skills.AppLauncher
import com.example.karen.domain.skills.ContactGateway
import com.example.karen.domain.voice.GrammarVocabularyBuilder
import com.example.karen.domain.voice.SpeechModelOption
import com.example.karen.domain.voice.SpeechRecognizerEngine
import com.example.karen.domain.voice.SttState
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.util.concurrent.atomic.AtomicBoolean

data class RecognitionMetrics(
    val modelOption: SpeechModelOption,
    val loadTimeMs: Long,
    val transcribeTimeMs: Long,
    val usedGrammarPass: Boolean
)

/**
 * Multi-model on-device STT engine supporting:
 * - Vosk US/IN with command-biased grammar pass + unrestricted setMaxAlternatives(5) fallback
 * - Optional Whisper tiny/base (int8) via sherpa-onnx for push-to-talk Accurate Mode
 *
 * Models are loaded on-demand and unloaded immediately after transcription.
 * Audio buffers are kept in RAM only during the utterance and discarded immediately.
 */
class MultiModelSpeechRecognizerEngine(
    private val modelManager: SpeechModelManager,
    private val settingsRepository: SettingsRepository,
    private val intentRouter: IntentRouter,
    private val contactGateway: ContactGateway,
    private val appLauncher: AppLauncher
) : SpeechRecognizerEngine {

    companion object {
        private const val SAMPLE_RATE = 16000
        private const val MAX_ALTERNATIVES = 5
    }

    private val _state = MutableStateFlow<SttState>(SttState.Idle)
    override val state: StateFlow<SttState> = _state.asStateFlow()

    private val _partialText = MutableStateFlow("")
    override val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _isModelAvailable = MutableStateFlow(
        modelManager.isModelReady(settingsRepository.settings.value.selectedSttModel)
    )
    override val isModelAvailable: StateFlow<Boolean> = _isModelAvailable.asStateFlow()

    private val _lastMetrics = MutableStateFlow<RecognitionMetrics?>(null)
    val lastMetrics: StateFlow<RecognitionMetrics?> = _lastMetrics.asStateFlow()

    private val isRecording = AtomicBoolean(false)

    override fun refreshModelAvailability() {
        _isModelAvailable.value = modelManager.isModelReady(
            settingsRepository.settings.value.selectedSttModel
        )
    }

    @SuppressLint("MissingPermission")
    override suspend fun startListening(onFinalResult: (String) -> Unit) = withContext(Dispatchers.IO) {
        if (isRecording.get()) return@withContext
        val option = settingsRepository.settings.value.selectedSttModel
        if (!modelManager.isModelReady(option)) {
            _isModelAvailable.value = false
            _state.value = SttState.Error("${option.displayName} is not downloaded. Open Voice screen to download.")
            return@withContext
        }

        _isModelAvailable.value = true
        _partialText.value = ""
        _state.value = SttState.LoadingModel

        var voskModel: Model? = null
        var liveVoskRecognizer: Recognizer? = null
        var audioRecord: AudioRecord? = null
        val recordedChunks = ArrayList<ShortArray>()

        try {
            val loadStart = SystemClock.elapsedRealtime()
            if (!option.isWhisper) {
                voskModel = Model(modelManager.modelDir(option).absolutePath)
                liveVoskRecognizer = Recognizer(voskModel, SAMPLE_RATE.toFloat())
            }
            val loadTimeMs = SystemClock.elapsedRealtime() - loadStart

            val minBuf = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )

            if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
                _state.value = SttState.Error("Microphone could not be initialized.")
                return@withContext
            }

            isRecording.set(true)
            audioRecord.startRecording()
            _state.value = SttState.Listening

            val buffer = ShortArray(2048)
            while (isRecording.get()) {
                val read = audioRecord.read(buffer, 0, buffer.size)
                if (read > 0) {
                    recordedChunks.add(buffer.copyOf(read))
                    if (liveVoskRecognizer != null) {
                        if (liveVoskRecognizer.acceptWaveForm(buffer, read)) {
                            val text = extractTextField(liveVoskRecognizer.result, "text")
                            if (text.isNotEmpty()) _partialText.value = text
                        } else {
                            val partial = extractTextField(liveVoskRecognizer.partialResult, "partial")
                            if (partial.isNotEmpty()) _partialText.value = partial
                        }
                    } else {
                        _partialText.value = "Recording for ${option.displayName}..."
                    }
                }
            }

            runCatching { audioRecord.stop() }
            runCatching { audioRecord.release() }
            audioRecord = null
            runCatching { liveVoskRecognizer?.close() }
            liveVoskRecognizer = null

            val transcribeStart = SystemClock.elapsedRealtime()
            var finalLoadTimeMs = loadTimeMs
            var usedGrammar = false

            val finalText = if (option.isWhisper) {
                val whisperLoadStart = SystemClock.elapsedRealtime()
                val text = transcribeWithWhisper(option, recordedChunks)
                finalLoadTimeMs = SystemClock.elapsedRealtime() - whisperLoadStart
                text
            } else {
                val model = voskModel!!
                val (text, grammarHit) = transcribeWithVoskTwoPass(model, recordedChunks)
                usedGrammar = grammarHit
                text
            }

            val transcribeTimeMs = SystemClock.elapsedRealtime() - transcribeStart
            _lastMetrics.value = RecognitionMetrics(
                modelOption = option,
                loadTimeMs = finalLoadTimeMs,
                transcribeTimeMs = transcribeTimeMs,
                usedGrammarPass = usedGrammar
            )

            _partialText.value = ""
            _state.value = SttState.Idle
            if (finalText.isNotBlank()) {
                onFinalResult(finalText)
            }
        } catch (e: Exception) {
            _state.value = SttState.Error(e.message ?: "Speech recognition failed.")
        } finally {
            isRecording.set(false)
            recordedChunks.clear()
            runCatching { audioRecord?.stop() }
            runCatching { audioRecord?.release() }
            runCatching { liveVoskRecognizer?.close() }
            runCatching { voskModel?.close() }
        }
    }

    private fun transcribeWithVoskTwoPass(
        model: Model,
        chunks: List<ShortArray>
    ): Pair<String, Boolean> {
        if (chunks.isEmpty()) return "" to false

        // Pass 1: Command-biased grammar pass with contact & app names
        val contacts = if (contactGateway.hasContactsPermission()) {
            contactGateway.findContacts("").map { it.displayName }
        } else {
            emptyList()
        }
        val apps = appLauncher.getLaunchableApps().map { it.label }
        val grammarJson = GrammarVocabularyBuilder.buildGrammarJson(contacts, apps)

        val grammarResult = runCatching {
            Recognizer(model, SAMPLE_RATE.toFloat(), grammarJson).use { rec ->
                for (c in chunks) rec.acceptWaveForm(c, c.size)
                extractTextField(rec.finalResult, "text")
            }
        }.getOrDefault("")

        if (grammarResult.isNotBlank() && grammarResult != "[unk]") {
            return grammarResult to true
        }

        // Pass 2: Unrestricted model with setMaxAlternatives on the same audio
        val alternatives = runCatching {
            Recognizer(model, SAMPLE_RATE.toFloat()).use { rec ->
                rec.setMaxAlternatives(MAX_ALTERNATIVES)
                for (c in chunks) rec.acceptWaveForm(c, c.size)
                parseAlternatives(rec.finalResult)
            }
        }.getOrDefault(emptyList())

        val best = intentRouter.selectBestAlternative(alternatives)
        return best to false
    }

    private fun transcribeWithWhisper(
        option: SpeechModelOption,
        chunks: List<ShortArray>
    ): String {
        if (chunks.isEmpty()) return ""
        val files = modelManager.findWhisperFiles(option)
            ?: throw IllegalStateException("Whisper model files missing for ${option.displayName}")

        val config = OfflineRecognizerConfig(
            featConfig = FeatureConfig(sampleRate = SAMPLE_RATE, featureDim = 80),
            modelConfig = OfflineModelConfig(
                whisper = OfflineWhisperModelConfig(
                    encoder = files.encoder,
                    decoder = files.decoder,
                    language = "en",
                    task = "transcribe"
                ),
                tokens = files.tokens,
                numThreads = 2,
                debug = false
            )
        )

        val totalSamples = chunks.sumOf { it.size }
        val floatSamples = FloatArray(totalSamples)
        var offset = 0
        for (chunk in chunks) {
            for (s in chunk) {
                floatSamples[offset++] = s / 32768.0f
            }
        }

        val recognizer = OfflineRecognizer(assetManager = null, config = config)
        return try {
            val stream = recognizer.createStream()
            try {
                stream.acceptWaveform(floatSamples, SAMPLE_RATE)
                recognizer.decode(stream)
                recognizer.getResult(stream).text.trim()
            } finally {
                stream.release()
            }
        } finally {
            recognizer.release()
        }
    }

    override fun stopListening() {
        isRecording.set(false)
    }

    override fun unloadModel() {
        isRecording.set(false)
    }

    internal fun extractTextField(json: String?, key: String): String {
        if (json.isNullOrBlank()) return ""
        return runCatching {
            JSONObject(json).optString(key, "").trim()
        }.getOrDefault("")
    }

    internal fun parseAlternatives(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val obj = JSONObject(json)
            val arr = obj.optJSONArray("alternatives")
            if (arr != null && arr.length() > 0) {
                buildList {
                    for (i in 0 until arr.length()) {
                        val t = arr.optJSONObject(i)?.optString("text", "")?.trim().orEmpty()
                        if (t.isNotEmpty()) add(t)
                    }
                }
            } else {
                val single = obj.optString("text", "").trim()
                if (single.isNotEmpty()) listOf(single) else emptyList()
            }
        }.getOrDefault(emptyList())
    }
}
