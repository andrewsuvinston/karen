package com.example.karen.domain.skills

import com.example.karen.domain.router.FuzzyMatcher
import com.example.karen.domain.skill.Skill
import com.example.karen.domain.skill.SkillResult

class MediaSkill(
    private val gateway: MediaGateway
) : Skill {
    override val name = "Media & Volume"
    override val description = "Control music playback (play, pause, next, previous) and media volume."
    override val examples = listOf("Pause music", "Next track", "Volume up", "Mute volume")

    override fun matches(text: String): Boolean {
        return parseAction(text) != null
    }

    override suspend fun execute(text: String): SkillResult {
        val action = parseAction(text)
            ?: return SkillResult.Error("I didn't understand that media or volume command.")
        return gateway.performMediaAction(action)
    }

    internal fun parseAction(text: String): MediaAction? {
        val norm = FuzzyMatcher.normalize(text)
        if (norm.isEmpty()) return null

        return when {
            norm.contains("unmute") -> MediaAction.UNMUTE
            norm.contains("mute") || norm.contains("silence volume") -> MediaAction.MUTE
            (norm.contains("volume") || norm.contains("volum") || norm.contains("sound")) &&
                (norm.contains("up") || norm.contains("increase") || norm.contains("louder") || norm.contains("raise")) -> MediaAction.VOLUME_UP
            (norm.contains("volume") || norm.contains("volum") || norm.contains("sound")) &&
                (norm.contains("down") || norm.contains("decrease") || norm.contains("quieter") || norm.contains("lower")) -> MediaAction.VOLUME_DOWN
            norm.contains("turn up volume") || norm.contains("louder") -> MediaAction.VOLUME_UP
            norm.contains("turn down volume") || norm.contains("quieter") -> MediaAction.VOLUME_DOWN
            norm.contains("pause") -> MediaAction.PAUSE
            norm.contains("resume") || norm == "play" || norm == "play music" -> MediaAction.PLAY
            norm.contains("stop music") || norm.contains("stop playback") -> MediaAction.STOP
            norm.contains("next song") || norm.contains("next track") || norm == "skip" || norm.contains("skip song") -> MediaAction.NEXT
            norm.contains("previous song") || norm.contains("previous track") || norm.contains("prev track") -> MediaAction.PREVIOUS
            else -> null
        }
    }
}
