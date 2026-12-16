package com.sanad.hadith.core.arabic

/**
 * Builds a safe SQLite FTS4 MATCH expression from user input.
 * Tokens come from [ArabicNormalizer.tokens], so they contain only letters and digits and
 * can never inject FTS operators (quotes, *, -, parentheses …). Latin letters are lower-cased,
 * so words like "or"/"near" are never read as the upper-case FTS operators OR/NEAR.
 */
object FtsQuery {
    /** Returns null when the input has no searchable characters. */
    fun build(userQuery: String, mode: MatchMode): String? {
        val tokens = ArabicNormalizer.tokens(userQuery)
        if (tokens.isEmpty()) return null
        return when (mode) {
            MatchMode.EXACT_PHRASE -> tokens.joinToString(" ", prefix = "\"", postfix = "\"")
            MatchMode.ALL_WORDS_PREFIX -> tokens.joinToString(" ") { "$it*" }
        }
    }
}
