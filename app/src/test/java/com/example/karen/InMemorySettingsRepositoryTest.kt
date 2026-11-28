package com.example.karen

import com.example.karen.data.settings.InMemorySettingsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InMemorySettingsRepositoryTest {

    @Test
    fun `default settings match specification`() {
        val repo = InMemorySettingsRepository()
        val s = repo.settings.value
        assertEquals("Hey Karen", s.wakePhrase)
        assertFalse(s.lowRamMode)
        assertFalse(s.batterySaverMode)
        assertFalse(s.isOnlineActive)
    }

    @Test
    fun `blank wake phrase falls back to Hey Karen`() {
        val repo = InMemorySettingsRepository()
        repo.updateWakePhrase("   ")
        assertEquals("Hey Karen", repo.settings.value.wakePhrase)
    }

    @Test
    fun `custom wake phrase is trimmed and saved`() {
        val repo = InMemorySettingsRepository()
        repo.updateWakePhrase("  Hey Assistant  ")
        assertEquals("Hey Assistant", repo.settings.value.wakePhrase)
    }

    @Test
    fun `toggles update settings state`() {
        val repo = InMemorySettingsRepository()
        repo.setLowRamMode(true)
        repo.setBatterySaverMode(true)
        repo.setOnlineActive(true)

        val s = repo.settings.value
        assertTrue(s.lowRamMode)
        assertTrue(s.batterySaverMode)
        assertTrue(s.isOnlineActive)
    }
}
