package com.sanad.hadith.core.arabic

/**
 * Builds safe SQLite FTS4 MATCH expressions.
 * Tokens come from [ArabicNormalizer.tokens], so they contain only letters and digits and
 * can never inject FTS operators (quotes, *, -, parentheses …). Latin letters are lower-cased,
 * so words like "or"/"near" are never read as the upper-case FTS operators OR/NEAR; the only
 * operator ever written is our own upper-case OR between alternatives of ONE word.
 */
object FtsQuery {
    /** Returns null when the input has no searchable characters. */
    fun build(userQuery: String, mode: MatchMode): String? {
        val tokens = ArabicNormalizer.tokens(userQuery)
        if (tokens.isEmpty()) return null
        return when (mode) {
            MatchMode.EXACT_PHRASE -> phrase(tokens)
            MatchMode.ALL_WORDS -> tokens.joinToString(" ")
            MatchMode.APPROXIMATE -> tokens.joinToString(" ") { "$it*" }
        }
    }

    /** The words next to each other, in this order. */
    fun phrase(tokens: List<String>): String = tokens.joinToString(" ", prefix = "\"", postfix = "\"")

    /** One word as a whole word. */
    fun word(token: String): String = "\"$token\""

    /**
     * Any spelling form of ONE word ([ArabicVariants.forms]), each as a prefix:
     * `كتاب* OR الكتاب* OR والكتاب* …`. Used one word at a time, so there is no
     * operator-precedence question between OR and the implicit AND.
     */
    fun anyForm(token: String): String = ArabicVariants.forms(token).joinToString(" OR ") { "$it*" }
}
