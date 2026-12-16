package com.sanad.hadith.core.arabic

/** A half-open range [start, end) in the ORIGINAL (displayed) text. */
data class TextRange(val start: Int, val end: Int)

enum class MatchMode {
    /** All words, in this order, next to each other (the whole phrase). */
    EXACT_PHRASE,

    /** Every word must appear as a whole word, in any order. */
    ALL_WORDS,

    /**
     * Every word must appear in one of its spelling forms ([ArabicVariants.forms]: with or without
     * ال and attached prefixes), and may be the beginning of a longer word. Approximate.
     */
    APPROXIMATE,
}

/**
 * Finds where a query matches a text, using the same normalization as the search index,
 * and returns the ranges in the original text so they can be highlighted.
 * Diacritics that follow a matched letter are included in the range, so a highlight never
 * splits a letter from its marks.
 */
object MatchHighlighter {

    fun ranges(original: String, query: String, mode: MatchMode): List<TextRange> {
        val q = ArabicNormalizer.tokens(query)
        if (q.isEmpty()) return emptyList()
        val norm = ArabicNormalizer.normalizeWithMap(original)
        val words = wordSpans(norm.text)
        val hits = mutableListOf<Pair<Int, Int>>() // ranges in normalized text
        when (mode) {
            MatchMode.EXACT_PHRASE -> {
                for (w in 0..words.size - q.size) {
                    if (q.indices.all { k -> norm.text.substring(words[w + k].first, words[w + k].second) == q[k] }) {
                        hits += words[w].first to words[w + q.size - 1].second
                    }
                }
            }
            MatchMode.ALL_WORDS -> for ((s, e) in words) {
                if (norm.text.substring(s, e) in q) hits += s to e
            }
            MatchMode.APPROXIMATE -> {
                val forms = q.flatMap { ArabicVariants.forms(it) }.distinct()
                for ((s, e) in words) {
                    val word = norm.text.substring(s, e)
                    val form = forms.filter { word.startsWith(it) }.maxByOrNull { it.length } ?: continue
                    hits += s to s + form.length
                }
            }
        }
        return hits.map { (s, e) -> toOriginal(original, norm, s, e) }
    }

    private fun wordSpans(text: String): List<Pair<Int, Int>> {
        val spans = mutableListOf<Pair<Int, Int>>()
        var start = -1
        for (i in 0..text.length) {
            val space = i == text.length || text[i] == ' '
            if (!space && start < 0) start = i
            if (space && start >= 0) { spans += start to i; start = -1 }
        }
        return spans
    }

    private fun toOriginal(original: String, norm: ArabicNormalizer.Normalized, s: Int, e: Int): TextRange {
        val start = norm.sourceIndex[s]
        var end = norm.sourceIndex[e - 1] + 1
        while (end < original.length && ArabicNormalizer.isRemovable(original[end])) end++
        return TextRange(start, end)
    }

    /**
     * A short excerpt of [original] around the first range, for result lists.
     * Returns the excerpt and the ranges shifted into it. Ellipses mark cut text.
     */
    fun snippet(original: String, ranges: List<TextRange>, radius: Int = 90): Pair<String, List<TextRange>> {
        if (original.length <= radius * 2 + 20) return original to ranges
        val first = ranges.firstOrNull() ?: return original.take(radius * 2).trimEnd() + "…" to emptyList()
        var from = (first.start - radius).coerceAtLeast(0)
        var to = (first.end + radius).coerceAtMost(original.length)
        // move to word boundaries
        while (from > 0 && !original[from - 1].isWhitespace()) from--
        while (to < original.length && !original[to].isWhitespace()) to++
        val prefix = if (from > 0) "… " else ""
        val suffix = if (to < original.length) " …" else ""
        val shift = prefix.length - from
        val inside = ranges.filter { it.start >= from && it.end <= to }.map { TextRange(it.start + shift, it.end + shift) }
        return prefix + original.substring(from, to) + suffix to inside
    }
}
