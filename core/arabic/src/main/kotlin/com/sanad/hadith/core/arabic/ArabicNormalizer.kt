package com.sanad.hadith.core.arabic

/**
 * Arabic normalizer, version 1 — used ONLY to build and query the search index.
 *
 * The normalized text is never displayed and never replaces the canonical text.
 * Every output character remembers which source character produced it ([Normalized.sourceIndex]),
 * so search matches can be highlighted in the original, untouched text.
 *
 * Rules (v1), applied per character:
 *  1. Diacritics (tashkeel U+064B–U+065F, superscript alef U+0670), Quranic annotation marks
 *     (U+06D6–U+06ED) and tatweel (U+0640) are removed.
 *  2. Alef forms أ إ آ ٱ → ا ;  ى → ي ;  ة → ه ;  ؤ → و ;  ئ → ي.
 *  3. Arabic-Indic (٠–٩) and Extended Arabic-Indic (۰–۹) digits → ASCII digits.
 *  4. Latin letters are lower-cased.
 *  5. Every other non-letter, non-digit character (punctuation, symbols, whitespace) becomes a
 *     single space; runs of spaces collapse to one, and leading/trailing spaces are dropped.
 *
 * Changing these rules changes the search index: bump [VERSION] and rebuild datasets.
 */
object ArabicNormalizer {
    const val VERSION = 1

    data class Normalized(
        val text: String,
        /** sourceIndex[i] = index in the original string of the character that produced text[i]. */
        val sourceIndex: IntArray,
    ) {
        override fun equals(other: Any?) = other is Normalized && text == other.text && sourceIndex.contentEquals(other.sourceIndex)
        override fun hashCode() = 31 * text.hashCode() + sourceIndex.contentHashCode()
    }

    fun normalize(input: String): String = normalizeWithMap(input).text

    fun normalizeWithMap(input: String): Normalized {
        val out = StringBuilder(input.length)
        val map = IntArray(input.length)
        var n = 0
        var pendingSpace = -1 // index of the separator that produced a pending space
        for (i in input.indices) {
            val c = input[i]
            if (isRemovable(c)) continue
            val mapped = mapChar(c)
            if (mapped == ' ') {
                if (n > 0 && pendingSpace < 0) pendingSpace = i
                continue
            }
            if (pendingSpace >= 0) {
                out.append(' '); map[n++] = pendingSpace; pendingSpace = -1
            }
            out.append(mapped); map[n++] = i
        }
        return Normalized(out.toString(), map.copyOf(n))
    }

    /** Characters that are dropped entirely (they do not even split words). */
    fun isRemovable(c: Char): Boolean =
        c in 'ً'..'ٟ' || c == 'ٰ' || c in 'ۖ'..'ۭ' || c == 'ـ'

    private fun mapChar(c: Char): Char = when (c) {
        'أ', 'إ', 'آ', 'ٱ' -> 'ا'
        'ى' -> 'ي'
        'ة' -> 'ه'
        'ؤ' -> 'و'
        'ئ' -> 'ي'
        in '٠'..'٩' -> '0' + (c - '٠')
        in '۰'..'۹' -> '0' + (c - '۰')
        else -> when {
            c.isLetter() -> c.lowercaseChar()
            c.isDigit() -> c
            else -> ' '
        }
    }

    /** Splits a (normalized) string into search tokens. Tokens contain only letters and digits. */
    fun tokens(input: String): List<String> = normalize(input).split(' ').filter { it.isNotEmpty() }
}
