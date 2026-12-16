package com.sanad.hadith.core.arabic

/**
 * Arabic normalizer, version 2 — used ONLY to build and query the search index and to compare
 * texts during verification.
 *
 * The normalized text is never displayed and never replaces the canonical text.
 * Every output character remembers which source character produced it ([Normalized.sourceIndex]),
 * so matches can be highlighted in the original, untouched text.
 *
 * Rules, applied per character:
 *  1. Removed entirely (they do not split words): diacritics (tashkeel U+064B–U+065F, superscript
 *     alef U+0670), Quranic annotation marks (U+06D6–U+06ED), tatweel (U+0640) and — new in v2 —
 *     invisible format characters: zero-width space/joiners and direction marks (U+200B–U+200F,
 *     U+202A–U+202E, U+2060–U+2069), Arabic letter mark (U+061C), soft hyphen (U+00AD), BOM (U+FEFF).
 *  2. Alef forms أ إ آ ٱ ٲ ٳ → ا ;  ى → ي ;  ة → ه ;  ؤ → و ;  ئ → ي.
 *  3. New in v2 — letters typed with Persian/Urdu keyboards: ک → ك ; ی ي ې → ي ; ۀ ە → ه.
 *  4. New in v2 — Arabic presentation forms (U+FB50–U+FDFF, U+FE70–U+FEFC) are decomposed with
 *     NFKC first (so the ligature ﻻ becomes لا), then rules 1–3 apply.
 *  5. Arabic-Indic (٠–٩) and Extended Arabic-Indic (۰–۹) digits → ASCII digits.
 *  6. Latin letters are lower-cased.
 *  7. Every other non-letter, non-digit character (punctuation, symbols, whitespace) becomes a
 *     single space; runs of spaces collapse to one, and leading/trailing spaces are dropped.
 *
 * Changing these rules changes the search index: bump [VERSION] and rebuild datasets.
 */
object ArabicNormalizer {
    const val VERSION = 2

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
        var map = IntArray(input.length + 8)
        var n = 0
        var pendingSpace = -1 // index of the separator that produced a pending space
        fun emit(ch: Char, source: Int) {
            if (n == map.size) map = map.copyOf(map.size * 2)
            out.append(ch); map[n++] = source
        }
        fun accept(c: Char, i: Int) {
            if (isRemovable(c)) return
            val mapped = mapChar(c)
            if (mapped == ' ') {
                if (n > 0 && pendingSpace < 0) pendingSpace = i
                return
            }
            if (pendingSpace >= 0) { emit(' ', pendingSpace); pendingSpace = -1 }
            emit(mapped, i)
        }
        for (i in input.indices) {
            val c = input[i]
            if (isPresentationForm(c)) {
                for (d in java.text.Normalizer.normalize(c.toString(), java.text.Normalizer.Form.NFKC)) accept(d, i)
            } else {
                accept(c, i)
            }
        }
        return Normalized(out.toString(), map.copyOf(n))
    }

    /** Characters that are dropped entirely (they do not even split words). */
    fun isRemovable(c: Char): Boolean =
        c in 'ً'..'ٟ' || c == 'ٰ' || c in 'ۖ'..'ۭ' || c == 'ـ' ||
            c in '\u200B'..'\u200F' || c in '\u202A'..'\u202E' || c in '\u2060'..'\u2069' ||
            c == '\u061C' || c == '\u00AD' || c == '\uFEFF'

    private fun isPresentationForm(c: Char) = c in 'ﭐ'..'﷿' || c in 'ﹰ'..'ﻼ'

    private fun mapChar(c: Char): Char = when (c) {
        'أ', 'إ', 'آ', 'ٱ', 'ٲ', 'ٳ' -> 'ا'
        'ى', 'ی', 'ې' -> 'ي'
        'ة', 'ۀ', 'ە' -> 'ه'
        'ؤ' -> 'و'
        'ئ' -> 'ي'
        'ک' -> 'ك'
        in '٠'..'٩' -> '0' + (c - '٠')
        in '۰'..'۹' -> '0' + (c - '۰')
        else -> when {
            c.isLetter() -> c.lowercaseChar()
            c.isDigit() -> c
            else -> ' '
        }
    }

    /** Splits a string into normalized search tokens. Tokens contain only letters and digits. */
    fun tokens(input: String): List<String> = normalize(input).split(' ').filter { it.isNotEmpty() }

    /** A normalized token and the range of the ORIGINAL text it came from (trailing marks included). */
    data class Token(val text: String, val range: TextRange)

    /** Like [tokens], but each token also knows where it is in [original], for highlighting. */
    fun tokensWithRanges(original: String): List<Token> {
        val norm = normalizeWithMap(original)
        val out = mutableListOf<Token>()
        var start = -1
        for (i in 0..norm.text.length) {
            val space = i == norm.text.length || norm.text[i] == ' '
            if (!space && start < 0) start = i
            if (space && start >= 0) {
                val s = norm.sourceIndex[start]
                var e = norm.sourceIndex[i - 1] + 1
                while (e < original.length && isRemovable(original[e])) e++
                out += Token(norm.text.substring(start, i), TextRange(s, e))
                start = -1
            }
        }
        return out
    }
}
