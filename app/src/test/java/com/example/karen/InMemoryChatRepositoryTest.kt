package com.example.karen

import com.example.karen.data.chat.InMemoryChatRepository
import com.example.karen.domain.chat.MessageSource
import com.example.karen.domain.skill.Skill
import com.example.karen.domain.skill.SkillResult
import com.example.karen.domain.skills.CallSkill
import com.example.karen.domain.skills.ContactEntry
import com.example.karen.domain.skills.ContactGateway
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InMemoryChatRepositoryTest {

    @Test
    fun `initial state contains system greeting`() {
        val repo = InMemoryChatRepository()
        val messages = repo.messages.value
        assertEquals(1, messages.size)
        assertFalse(messages.first().isFromUser)
        assertEquals(MessageSource.SYSTEM, messages.first().source)
    }

    @Test
    fun `sending text message appends user message and fallback reply`() = runTest {
        val repo = InMemoryChatRepository()
        repo.sendUserMessage("Hello Karen")

        val messages = repo.messages.value
        assertEquals(3, messages.size)
        assertEquals("Hello Karen", messages[1].text)
        assertTrue(messages[1].isFromUser)
        assertEquals(MessageSource.USER, messages[1].source)

        assertFalse(messages[2].isFromUser)
        assertEquals(MessageSource.STUB, messages[2].source)
        assertTrue(messages[2].text.contains("Hello Karen"))
    }

    @Test
    fun `blank message is ignored`() = runTest {
        val repo = InMemoryChatRepository()
        repo.sendUserMessage("   ")
        assertEquals(1, repo.messages.value.size)
    }

    @Test
    fun `matching skill overrides stub reply`() = runTest {
        val fakeSkill = object : Skill {
            override val name = "Ping"
            override val description = "Responds to ping"
            override val examples = listOf("ping")
            override fun matches(text: String) = text.equals("ping", ignoreCase = true)
            override suspend fun execute(text: String) = SkillResult.Success("pong")
        }
        val repo = InMemoryChatRepository(skills = listOf(fakeSkill))
        repo.sendUserMessage("ping")

        val reply = repo.messages.value.last()
        assertEquals("pong", reply.text)
        assertEquals(MessageSource.SKILL, reply.source)
    }

    @Test
    fun `unsupported skill result returns clear message`() = runTest {
        val unsupportedSkill = object : Skill {
            override val name = "Unsupported"
            override val description = "Returns unsupported"
            override val examples = emptyList<String>()
            override fun matches(text: String) = text == "fly"
            override suspend fun execute(text: String) = SkillResult.Unsupported()
        }
        val repo = InMemoryChatRepository(skills = listOf(unsupportedSkill))
        repo.sendUserMessage("fly")

        val reply = repo.messages.value.last()
        assertEquals("I can't do that on this phone.", reply.text)
        assertEquals(MessageSource.SKILL, reply.source)
    }

    @Test
    fun `call skill requires confirmation before placing call`() = runTest {
        var callPlaced = false
        val gateway = object : ContactGateway {
            override fun hasContactsPermission() = true
            override fun hasCallPermission() = true
            override fun findContacts(query: String) = listOf(ContactEntry("Mom", "+15551234"))
            override fun placeCall(phoneNumber: String): Boolean {
                callPlaced = true
                return true
            }
        }
        val repo = InMemoryChatRepository(skills = listOf(CallSkill(gateway)))

        repo.sendUserMessage("call Mom")
        assertFalse(callPlaced)
        assertNotNull(repo.pendingConfirmation.value)

        repo.confirmPendingAction()
        assertTrue(callPlaced)
        assertNull(repo.pendingConfirmation.value)
        assertEquals("Calling Mom...", repo.messages.value.last().text)
    }

    @Test
    fun `cancelling pending call does not place call`() = runTest {
        var callPlaced = false
        val gateway = object : ContactGateway {
            override fun hasContactsPermission() = true
            override fun hasCallPermission() = true
            override fun findContacts(query: String) = listOf(ContactEntry("Mom", "+15551234"))
            override fun placeCall(phoneNumber: String): Boolean {
                callPlaced = true
                return true
            }
        }
        val repo = InMemoryChatRepository(skills = listOf(CallSkill(gateway)))

        repo.sendUserMessage("call Mom")
        repo.sendUserMessage("no")
        assertFalse(callPlaced)
        assertNull(repo.pendingConfirmation.value)
        assertEquals("Cancelled.", repo.messages.value.last().text)
    }

    @Test
    fun `clearHistory resets conversation`() = runTest {
        val repo = InMemoryChatRepository()
        repo.sendUserMessage("Hi")
        assertEquals(3, repo.messages.value.size)

        repo.clearHistory()
        assertEquals(1, repo.messages.value.size)
        assertEquals(MessageSource.SYSTEM, repo.messages.value.first().source)
    }
}
