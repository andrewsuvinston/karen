package com.example.karen.domain.voice

import com.example.karen.domain.router.FuzzyMatcher
import kotlin.math.min

/**
 * Computes Word Error Rate (WER) between a reference phrase and a hypothesis transcript.
 */
object WerCalculator {

    fun computeWer(reference: String, hypothesis: String): Double {
        val refWords = FuzzyMatcher.normalize(reference).split(" ").filter { it.isNotEmpty() }
        val hypWords = FuzzyMatcher.normalize(hypothesis).split(" ").filter { it.isNotEmpty() }

        if (refWords.isEmpty()) return if (hypWords.isEmpty()) 0.0 else 1.0

        val n = refWords.size
        val m = hypWords.size
        val dp = IntArray(m + 1) { it }

        for (i in 1..n) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..m) {
                val temp = dp[j]
                val cost = if (refWords[i - 1] == hypWords[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = temp
            }
        }
        return dp[m].toDouble() / n.toDouble()
    }
}
