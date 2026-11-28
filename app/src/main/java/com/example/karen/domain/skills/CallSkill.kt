package com.example.karen.domain.skills

import com.example.karen.domain.router.FuzzyMatcher
import com.example.karen.domain.skill.Skill
import com.example.karen.domain.skill.SkillResult

class CallSkill(
    private val gateway: ContactGateway
) : Skill {
    override val name = "Phone Calls"
    override val description = "Look up a contact and place a call after your confirmation."
    override val examples = listOf("Call Mom", "Dial Alex")

    private val callRegex = Regex("^(?:please\\s+)?(?:call|dial|phone|ring)\\s+(.+)$", RegexOption.IGNORE_CASE)

    override fun matches(text: String): Boolean {
        return callRegex.containsMatchIn(text.trim())
    }

    override suspend fun execute(text: String): SkillResult {
        val match = callRegex.find(text.trim()) ?: return SkillResult.Error("Who would you like to call?")
        val target = match.groupValues[1].trim()
        if (target.isEmpty()) return SkillResult.Error("Who would you like to call?")

        if (!gateway.hasContactsPermission()) {
            return SkillResult.Error("Contacts permission is required to look up \"$target\". Open Permissions to grant Contacts access.")
        }
        if (!gateway.hasCallPermission()) {
            return SkillResult.Error("Phone Calls permission is required to place a call. Open Permissions to grant Phone Calls access.")
        }

        val contacts = gateway.findContacts(target)
        val matched = FuzzyMatcher.bestMatch(
            query = target,
            items = contacts,
            labelSelector = { it.displayName },
            minScore = 0.55
        )?.first

        if (matched == null) {
            return SkillResult.Error("I couldn't find a contact matching \"$target\".")
        }

        return SkillResult.Success(
            message = "Ready to call ${matched.displayName} (${matched.phoneNumber}). Please confirm.",
            requiresConfirmation = true,
            confirmationPrompt = "Call ${matched.displayName} (${matched.phoneNumber})?",
            pendingAction = {
                if (gateway.placeCall(matched.phoneNumber)) {
                    SkillResult.Success("Calling ${matched.displayName}...")
                } else {
                    SkillResult.Unsupported("I can't do that on this phone.")
                }
            }
        )
    }
}
