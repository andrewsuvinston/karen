package com.example.karen

import com.example.karen.domain.router.FuzzyMatcher
import com.example.karen.domain.router.IntentRouter
import com.example.karen.domain.skill.SkillResult
import com.example.karen.domain.skills.ContactEntry
import com.example.karen.domain.skills.FlashlightGateway
import com.example.karen.domain.skills.FlashlightSkill
import com.example.karen.domain.voice.GrammarVocabularyBuilder
import com.example.karen.domain.voice.WerCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechAccuracyAndPhoneticsTest {

    @Test
    fun `emoji and punctuation are stripped from contact names`() {
        assertEquals("amma", FuzzyMatcher.normalize("Amma💕"))
        assertEquals("mom", FuzzyMatcher.normalize("Mom ❤️!"))
        assertEquals("dr smith", FuzzyMatcher.normalize("Dr. Smith"))
    }

    @Test
    fun `phonetic matching matches accented and misspelled names`() {
        val contacts = listOf(
            ContactEntry("Amma💕", "+911234567890"),
            ContactEntry("Kartik", "+919876543210")
        )
        val ammaMatch = FuzzyMatcher.bestMatch("amma", contacts, { it.displayName })
        assertNotNull(ammaMatch)
        assertEquals("Amma💕", ammaMatch!!.first.displayName)

        val kartikMatch = FuzzyMatcher.bestMatch("karthik", contacts, { it.displayName })
        assertNotNull(kartikMatch)
        assertEquals("Kartik", kartikMatch!!.first.displayName)
    }

    @Test
    fun `intent router selects best matching alternative from Vosk`() {
        val flashlight = object : FlashlightGateway {
            override fun setFlashlight(enabled: Boolean) = SkillResult.Success("ok")
        }
        val router = IntentRouter(listOf(FlashlightSkill(flashlight)))
        val best = router.selectBestAlternative(
            listOf(
                "turn on flat light",
                "turn on flashlight",
                "turn on last night"
            )
        )
        assertEquals("turn on flashlight", best)
    }

    @Test
    fun `grammar vocabulary includes normalized contacts, apps, and unk`() {
        val tokens = GrammarVocabularyBuilder.buildGrammarTokens(
            contactNames = listOf("Amma💕", "Dr. Rao"),
            appNames = listOf("WhatsApp™")
        )
        assertTrue(tokens.contains("amma"))
        assertTrue(tokens.contains("rao"))
        assertTrue(tokens.contains("whatsapp"))
        assertTrue(tokens.contains("[unk]"))
        assertFalse(tokens.any { it.contains("💕") })
    }

    @Test
    fun `word error rate calculation is accurate`() {
        assertEquals(0.0, WerCalculator.computeWer("turn on flashlight", "Turn on flashlight."), 0.001)
        assertEquals(1.0 / 3.0, WerCalculator.computeWer("turn on flashlight", "turn off flashlight"), 0.001)
        assertEquals(1.0, WerCalculator.computeWer("open chrome", ""), 0.001)
    }
}
