package com.example.karen.domain.voice

import com.example.karen.domain.router.FuzzyMatcher
import org.json.JSONArray

/**
 * Builds a Vosk grammar JSON array combining core command words with the user's
 * normalized contact names and installed app names, plus "[unk]" for out-of-grammar fallback.
 */
object GrammarVocabularyBuilder {

    private val baseCommandWords = listOf(
        "turn", "on", "off", "enable", "disable", "activate", "flashlight", "torch",
        "open", "launch", "start", "run", "settings", "wifi", "bluetooth", "brightness",
        "display", "do", "not", "disturb", "sound", "battery", "location", "airplane", "mode",
        "set", "an", "a", "alarm", "for", "wake", "me", "up", "at", "show", "alarms",
        "timer", "countdown", "second", "seconds", "minute", "minutes", "hour", "hours",
        "am", "pm", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
        "ten", "fifteen", "twenty", "thirty", "forty", "fifty",
        "play", "pause", "stop", "resume", "music", "next", "previous", "skip", "song", "track",
        "volume", "up", "down", "mute", "unmute", "louder", "quieter",
        "call", "dial", "phone", "ring", "yes", "no", "confirm", "cancel"
    )

    fun buildGrammarTokens(
        contactNames: List<String>,
        appNames: List<String>
    ): List<String> {
        val tokens = LinkedHashSet<String>(baseCommandWords)
        (contactNames + appNames).forEach { raw ->
            val norm = FuzzyMatcher.normalize(raw)
            norm.split(" ").filter { it.isNotEmpty() }.forEach { token ->
                tokens.add(token)
            }
        }
        tokens.add("[unk]")
        return tokens.toList()
    }

    fun buildGrammarJson(
        contactNames: List<String>,
        appNames: List<String>
    ): String {
        val arr = JSONArray()
        buildGrammarTokens(contactNames, appNames).forEach { arr.put(it) }
        return arr.toString()
    }
}
