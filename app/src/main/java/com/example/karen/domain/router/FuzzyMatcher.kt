package com.example.karen.domain.router

import kotlin.math.max
import kotlin.math.min

/**
 * Pure-Kotlin fuzzy matching utilities for offline intent routing, app names, and contacts.
 */
object FuzzyMatcher {

    fun normalize(input: String): String {
        return input
            .lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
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
     * token overlap, and Levenshtein similarity.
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
            for (ct in cTokens) {
                val sim = similarity(qt, ct)
                if (sim > bestTokenScore) bestTokenScore = sim
            }
        }
        val fullSim = similarity(q, c)
        return max(fullSim, bestTokenScore * 0.9)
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
