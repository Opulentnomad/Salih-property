package com.sanad.hadith.core.arabic

/**
 * Word-level comparison of a submitted text with a record, used by verification.
 * Words are compared after [ArabicNormalizer] normalization, and must be EQUAL to count
 * (no prefix tolerance, no synonyms): verification is deliberately stricter than search.
 */
object TokenAlignment {

    data class Result(
        val inputWords: Int,
        val recordWords: Int,
        /** Longest common subsequence: input words found in the record in the same order. */
        val matchedInOrder: Int,
        /** Longest run of consecutive input words found consecutively in the record. */
        val longestRun: Int,
        /** Indices (into the record words) of the words matched in order, ascending. */
        val matchedRecordIndices: IntArray,
    ) {
        override fun equals(other: Any?) = other is Result && inputWords == other.inputWords &&
            recordWords == other.recordWords && matchedInOrder == other.matchedInOrder &&
            longestRun == other.longestRun && matchedRecordIndices.contentEquals(other.matchedRecordIndices)
        override fun hashCode() = matchedRecordIndices.contentHashCode() + 31 * matchedInOrder
    }

    fun align(input: List<String>, record: List<String>): Result {
        val n = input.size
        val m = record.size
        if (n == 0 || m == 0) return Result(n, m, 0, 0, IntArray(0))
        // LCS table (n+1) x (m+1) and longest common substring in the same pass.
        val lcs = Array(n + 1) { IntArray(m + 1) }
        var run = IntArray(m + 1)
        var longest = 0
        for (i in 1..n) {
            val next = IntArray(m + 1)
            for (j in 1..m) {
                if (input[i - 1] == record[j - 1]) {
                    lcs[i][j] = lcs[i - 1][j - 1] + 1
                    next[j] = run[j - 1] + 1
                    if (next[j] > longest) longest = next[j]
                } else {
                    lcs[i][j] = maxOf(lcs[i - 1][j], lcs[i][j - 1])
                }
            }
            run = next
        }
        // Backtrack to find which record words were matched.
        val picked = IntArray(lcs[n][m])
        var k = picked.size - 1
        var i = n
        var j = m
        while (i > 0 && j > 0) {
            when {
                input[i - 1] == record[j - 1] && lcs[i][j] == lcs[i - 1][j - 1] + 1 -> { picked[k--] = j - 1; i--; j-- }
                lcs[i - 1][j] >= lcs[i][j - 1] -> i--
                else -> j--
            }
        }
        return Result(n, m, lcs[n][m], longest, picked)
    }

    /**
     * Highlight ranges in the original text for the matched record words. Consecutive matched
     * words are joined into one range (including the space or punctuation between them).
     */
    fun ranges(recordTokens: List<ArabicNormalizer.Token>, matched: IntArray): List<TextRange> {
        val out = mutableListOf<TextRange>()
        var prev = -2
        for (idx in matched) {
            val r = recordTokens[idx].range
            if (idx == prev + 1 && out.isNotEmpty()) out[out.lastIndex] = TextRange(out.last().start, r.end) else out += r
            prev = idx
        }
        return out
    }
}
