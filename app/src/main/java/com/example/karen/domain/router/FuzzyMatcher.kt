package com.example.karen.domain.router

import kotlin.math.max
import kotlin.math.min

/**
 * Pure-Kotlin fuzzy and phonetic matching utilities for offline intent routing,
 * app names, and contacts (including emoji/punctuation stripping).
 */
object FuzzyMatcher {

    private val nonAlphaNumOrSpace = Regex("[^\\p{L}\\p{N}\\s]")
    private val multiSpace = Regex("\\s+")

    /**
     * Strips emoji, symbols, and punctuation (e.g. "Amma💕" -> "amma"),
     * collapses whitespace, and lowercases.
     */
    fun normalize(input: String): String {
        return nonAlphaNumOrSpace.replace(input.lowercase(), " ")
            .replace(multiSpace, " ")
            .trim()
    }

    /**
     * Generates a compact Metaphone/Soundex-inspired phonetic key for a word or phrase,
     * handling common English and Indian-English consonant/vowel variations.
     */
    fun phoneticKey(input: String): String {
        val norm = normalize(input)
        if (norm.isEmpty()) return ""
        return norm.split(" ")
            .filter { it.isNotEmpty() }
            .joinToString(" ") { phoneticWord(it) }
    }

    private fun phoneticWord(word: String): String {
        if (word.length <= 1) return word
        var s = word
            .replace("ph", "f")
            .replace("gh", "g")
            .replace("kh", "k")
            .replace("bh", "b")
            .replace("dh", "d")
            .replace("th", "t")
            .replace("sh", "s")
            .replace("ch", "c")
            .replace("wh", "w")
            .replace("ck", "k")
            .replace("qu", "kw")
            .replace("q", "k")
            .replace("x", "ks")
            .replace("z", "s")
            .replace("v", "w")

        // Soft c -> s before e/i/y, else k
        val sb = StringBuilder(s.length)
        for (i in s.indices) {
            val ch = s[i]
            val next = s.getOrNull(i + 1)
            val mapped = when {
                ch == 'c' && next in listOf('e', 'i', 'y') -> 's'
                ch == 'c' -> 'k'
                else -> ch
            }
            sb.append(mapped)
        }
        s = sb.toString()

        // Keep first char, drop interior vowels and 'h', collapse adjacent duplicates
        val out = StringBuilder(s.length)
        out.append(s[0])
        var prev = s[0]
        for (i in 1 until s.length) {
            val ch = s[i]
            if (ch in listOf('a', 'e', 'i', 'o', 'u', 'y', 'h')) continue
            if (ch != prev) {
                out.append(ch)
                prev = ch
            }
        }
        return out.toString()
    }

    /**
     * Returns similarity in [0.0, 1.0] using normalized Levenshtein distance.
     */
    fun similarity(a: String, b: String): Double {
        val s1 = normalize(a)
        val s2 = normalize(b)
        if (s1.isEmpty() && s2.isEmpty()) return 1.0
        if (s1.isEmpty() || s2.isEmpty()) return 0.0
        if (s1 == s2) return 1.0

        val dist = levenshtein(s1, s2)
        val maxLen = max(s1.length, s2.length)
        return 1.0 - (dist.toDouble() / maxLen.toDouble())
    }

    /**
     * Scores how well [query] matches [candidate] using exact, prefix, substring,
     * token overlap, Levenshtein similarity, and phonetic key similarity.
     */
    fun scoreMatch(query: String, candidate: String): Double {
        val q = normalize(query)
        val c = normalize(candidate)
        if (q.isEmpty() || c.isEmpty()) return 0.0
        if (q == c) return 1.0
        if (c.startsWith(q)) return 0.92
        if (c.contains(q)) return 0.85

        val qTokens = q.split(" ").filter { it.isNotEmpty() }
        val cTokens = c.split(" ").filter { it.isNotEmpty() }

        var bestTokenScore = 0.0
        for (qt in qTokens) {
            val qtPhonetic = phoneticWord(qt)
            for (ct in cTokens) {
                val sim = similarity(qt, ct)
                val phonSim = if (qtPhonetic.isNotEmpty()) {
                    similarityRaw(qtPhonetic, phoneticWord(ct)) * 0.90
                } else {
                    0.0
                }
                val combined = max(sim, phonSim)
                if (combined > bestTokenScore) bestTokenScore = combined
            }
        }

        val fullSim = similarity(q, c)
        val fullPhonetic = similarityRaw(phoneticKey(q), phoneticKey(c)) * 0.88
        return maxOf(fullSim, fullPhonetic, bestTokenScore * 0.92)
    }

    fun <T> bestMatch(
        query: String,
        items: List<T>,
        labelSelector: (T) -> String,
        minScore: Double = 0.55
    ): Pair<T, Double>? {
        var bestItem: T? = null
        var bestScore = 0.0
        for (item in items) {
            val score = scoreMatch(query, labelSelector(item))
            if (score > bestScore) {
                bestScore = score
                bestItem = item
            }
        }
        return if (bestItem != null && bestScore >= minScore) {
            bestItem to bestScore
        } else {
            null
        }
    }

    private fun similarityRaw(s1: String, s2: String): Double {
        if (s1.isEmpty() && s2.isEmpty()) return 1.0
        if (s1.isEmpty() || s2.isEmpty()) return 0.0
        if (s1 == s2) return 1.0
        val dist = levenshtein(s1, s2)
        return 1.0 - (dist.toDouble() / max(s1.length, s2.length).toDouble())
    }

    private fun levenshtein(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = temp
            }
        }
        return dp[b.length]
    }
}
