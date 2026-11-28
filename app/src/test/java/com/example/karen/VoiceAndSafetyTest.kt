package com.example.karen

import com.example.karen.data.chat.InMemoryChatRepository
import com.example.karen.data.settings.InMemorySettingsRepository
import com.example.karen.domain.skills.CallSkill
import com.example.karen.domain.skills.ContactEntry
import com.example.karen.domain.skills.ContactGateway
import com.example.karen.domain.voice.SpeechRecognizerEngine
import com.example.karen.domain.voice.SpeechSynthesizer
import com.example.karen.domain.voice.SttState
import com.example.karen.domain.voice.VoiceOption
import com.example.karen.ui.home.HomeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VoiceAndSafetyTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `voice utterance with yes in same phrase never auto-confirms a call`() = runTest {
        var callPlaced = false
        val contacts = object : ContactGateway {
            override fun hasContactsPermission() = true
            override fun hasCallPermission() = true
            override fun findContacts(query: String) = listOf(ContactEntry("Mom", "+15551234"))
            override fun placeCall(phoneNumber: String): Boolean {
                callPlaced = true
                return true
            }
        }
        val repo = InMemoryChatRepository(skills = listOf(CallSkill(contacts)))

        // Single utterance containing "yes" must NOT auto-confirm
        repo.sendUserMessage("call Mom yes")
        assertFalse(callPlaced)
        assertNotNull(repo.pendingConfirmation.value)

        // Separate, fresh "yes" confirms
        repo.sendUserMessage("yes")
        assertTrue(callPlaced)
    }

    @Test
    fun `starting push-to-talk stops TTS before listening`() = runTest {
        val events = mutableListOf<String>()
        val stt = object : SpeechRecognizerEngine {
            override val state = MutableStateFlow<SttState>(SttState.Idle)
            override val partialText = MutableStateFlow("")
            override val isModelAvailable = MutableStateFlow(true)
            override fun refreshModelAvailability() {}
            override suspend fun startListening(onFinalResult: (String) -> Unit) {
                events.add("stt_start")
                state.value = SttState.Listening
            }
            override fun stopListening() {
                events.add("stt_stop")
                state.value = SttState.Idle
            }
            override fun unloadModel() {}
        }
        val tts = object : SpeechSynthesizer {
            override val isSpeaking = MutableStateFlow(true)
            override val availableVoices = MutableStateFlow<List<VoiceOption>>(emptyList())
            override fun speak(text: String) { events.add("tts_speak") }
            override fun stop() {
                events.add("tts_stop")
                isSpeaking.value = false
            }
            override fun updateConfig(speed: Float, pitch: Float, voiceName: String?) {}
            override fun shutdown() {}
        }

        val vm = HomeViewModel(
            chatRepository = InMemoryChatRepository(),
            settingsRepository = InMemorySettingsRepository(),
            speechRecognizer = stt,
            speechSynthesizer = tts
        )

        vm.togglePushToTalk(hasMicPermission = true)
        advanceUntilIdle()

        assertTrue(events.indexOf("tts_stop") >= 0)
        assertTrue(events.indexOf("stt_start") > events.indexOf("tts_stop"))
        assertFalse(tts.isSpeaking.value)
    }

    @Test
    fun `push-to-talk without mic permission does not start listening`() = runTest {
        var started = false
        val stt = object : SpeechRecognizerEngine {
            override val state = MutableStateFlow<SttState>(SttState.Idle)
            override val partialText = MutableStateFlow("")
            override val isModelAvailable = MutableStateFlow(true)
            override fun refreshModelAvailability() {}
            override suspend fun startListening(onFinalResult: (String) -> Unit) { started = true }
            override fun stopListening() {}
            override fun unloadModel() {}
        }
        val tts = object : SpeechSynthesizer {
            override val isSpeaking = MutableStateFlow(false)
            override val availableVoices = MutableStateFlow<List<VoiceOption>>(emptyList())
            override fun speak(text: String) {}
            override fun stop() {}
            override fun updateConfig(speed: Float, pitch: Float, voiceName: String?) {}
            override fun shutdown() {}
        }

        val vm = HomeViewModel(
            chatRepository = InMemoryChatRepository(),
            settingsRepository = InMemorySettingsRepository(),
            speechRecognizer = stt,
            speechSynthesizer = tts
        )

        vm.togglePushToTalk(hasMicPermission = false)
        advanceUntilIdle()

        assertFalse(started)
    }

    @Test
    fun `tts speed and pitch are clamped to safe range`() {
        val repo = InMemorySettingsRepository()
        repo.setTtsSpeed(5.0f)
        repo.setTtsPitch(0.1f)
        assertEquals(2.0f, repo.settings.value.ttsSpeed, 0.001f)
        assertEquals(0.5f, repo.settings.value.ttsPitch, 0.001f)
    }
}
