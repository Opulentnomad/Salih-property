package com.sanad.hadith.core.arabic

/**
 * Common spelling variations of a search word caused by attached prefixes (proclitics),
 * used only by the APPROXIMATE search tier. These are fixed orthographic rules of Arabic writing
 * (و ف ب ك ل and the article ال), not synonyms and not a judgement about meaning.
 *
 * Example: كتاب → كتاب, الكتاب, والكتاب, بالكتاب, للكتاب, وكتاب, فكتاب, لكتاب …
 * Each form is later used as a prefix search, so كتاب also finds كتابه and كتابين.
 */
object ArabicVariants {
    /** Prefixes that may be attached to a word in Arabic writing. Order is irrelevant. */
    val PROCLITICS = listOf(
        "و", "ف", "ب", "ك", "ل",
        "ال", "وال", "فال", "بال", "كال", "لل", "ولل", "فلل",
        "وب", "فب", "ول", "فل", "وك", "فك",
    )

    /** Words shorter than this get no added prefixes (too many unrelated matches). */
    const val MIN_BASE_LENGTH = 2

    /**
     * The forms to search for one NORMALIZED token: the token itself, its form without the
     * article ال (when the rest is long enough), and that base with each proclitic attached.
     * Digit-only tokens are returned unchanged.
     */
    fun forms(token: String): List<String> {
        if (token.isEmpty() || token.any { it.isDigit() } || !token.all { it in 'ء'..'ي' || it in 'ٱ'..'ۓ' }) return listOf(token)
        val base = if (token.startsWith("ال") && token.length - 2 >= 3) token.drop(2) else token
        if (base.length < MIN_BASE_LENGTH) return listOf(token)
        return (listOf(token, base) + PROCLITICS.map { it + base }).distinct()
    }
}

/**
 * Reviewed synonym lists (spec §8.D, Layer 2 "optional synonyms").
 *
 * SANAD does not invent synonyms: a list may only be added after a documented review, with its
 * source and reviewer recorded in docs/SEARCH_DESIGN.md. No reviewed list exists yet, so this is
 * empty and synonym expansion is OFF. Nothing in the app adds synonyms in any other way.
 */
object ReviewedSynonyms {
    /** Normalized word → reviewed alternatives. Empty until a reviewed list is approved. */
    val entries: Map<String, List<String>> = emptyMap()

    val enabled: Boolean get() = entries.isNotEmpty()
}
