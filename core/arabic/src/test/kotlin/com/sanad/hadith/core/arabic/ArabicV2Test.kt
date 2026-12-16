package com.sanad.hadith.core.arabic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Normalizer v2, spelling forms and word alignment. Neutral, non-religious strings only. */
class ArabicV2Test {

    @Test fun versionIsTwo() = assertEquals(2, ArabicNormalizer.VERSION)

    @Test fun invisibleCharactersDoNotSplitWords() {
        assertEquals("مكتبه عامه", ArabicNormalizer.normalize("مكت\u200Cبة\u200F عا\u200Bمة\uFEFF"))
    }

    @Test fun persianKeyboardLettersAndPresentationForms() {
        assertEquals("كتاب علي", ArabicNormalizer.normalize("کتاب علی"))
        // ﻻ is the lam-alef ligature; ﺑ is a presentation form of ب.
        assertEquals("لا باب", ArabicNormalizer.normalize("ﻻ ﺑاب"))
    }

    @Test fun offsetMapStillValidWithLigatures() {
        val original = "ﻻ ﺑاب"
        val n = ArabicNormalizer.normalizeWithMap(original)
        assertEquals(n.text.length, n.sourceIndex.size)
        assertTrue(n.sourceIndex.all { it in original.indices })
    }

    @Test fun tokensWithRangesPointAtOriginalWords() {
        val text = "وَضَعَ الطالبُ، الكِتَابَ"
        val t = ArabicNormalizer.tokensWithRanges(text)
        assertEquals(listOf("وضع", "الطالب", "الكتاب"), t.map { it.text })
        assertEquals(listOf("وَضَعَ", "الطالبُ", "الكِتَابَ"), t.map { text.substring(it.range.start, it.range.end) })
    }

    @Test fun spellingFormsAddArticleAndPrefixes() {
        val f = ArabicVariants.forms("كتاب")
        assertTrue(f.containsAll(listOf("كتاب", "الكتاب", "والكتاب", "بالكتاب", "للكتاب", "وكتاب")))
        val g = ArabicVariants.forms("الكتاب")
        assertTrue(g.containsAll(listOf("الكتاب", "كتاب", "والكتاب")))
        assertEquals(listOf("12"), ArabicVariants.forms("12"))
        assertEquals(listOf("abc"), ArabicVariants.forms("abc"))
        assertEquals(listOf("ب"), ArabicVariants.forms("ب"))
    }

    @Test fun ftsAnyFormIsOneWordOnly() {
        val q = FtsQuery.anyForm("كتاب")
        assertTrue(q.startsWith("كتاب* OR ") && q.contains(" OR الكتاب*"))
        assertFalse(q.contains('"') || q.contains('(') || q.contains('-'))
    }

    @Test fun synonymsAreOffUntilReviewed() {
        assertTrue(ReviewedSynonyms.entries.isEmpty())
        assertFalse(ReviewedSynonyms.enabled)
    }

    @Test fun allWordsAndApproximateHighlighting() {
        val text = "قرأ الطالب كتابا ثم أعاد الكتاب"
        assertEquals(listOf("الكتاب"), MatchHighlighter.ranges(text, "الكتاب", MatchMode.ALL_WORDS).map { text.substring(it.start, it.end) })
        assertEquals(listOf("كتاب", "الكتاب"), MatchHighlighter.ranges(text, "كتاب", MatchMode.APPROXIMATE).map { text.substring(it.start, it.end) })
    }

    // ------------------------------------------------------------------ alignment

    private fun w(s: String) = ArabicNormalizer.tokens(s)

    @Test fun alignmentIdentical() {
        val r = TokenAlignment.align(w("أ ب ج د ه"), w("أ ب ج د ه"))
        assertEquals(5, r.matchedInOrder); assertEquals(5, r.longestRun)
        assertEquals(listOf(0, 1, 2, 3, 4), r.matchedRecordIndices.toList())
    }

    @Test fun alignmentCountsOrderAndRuns() {
        // input order: 1 2 3 x 4 5 ; record: 0 1 2 3 4 5 6
        val r = TokenAlignment.align(w("ا1 ا2 ا3 س ا4 ا5"), w("ا0 ا1 ا2 ا3 ا4 ا5 ا6"))
        assertEquals(5, r.matchedInOrder)
        assertEquals(3, r.longestRun)
        assertEquals(listOf(1, 2, 3, 4, 5), r.matchedRecordIndices.toList())
        // Reversed order: only one word can be "in order".
        assertEquals(1, TokenAlignment.align(w("ب ا"), w("ا ب")).matchedInOrder)
    }

    @Test fun alignmentIsStrictWordEquality() {
        // Approximate forms are a SEARCH feature only; verification needs equal words.
        assertEquals(0, TokenAlignment.align(w("كتاب"), w("الكتاب")).matchedInOrder)
        assertEquals(1, TokenAlignment.align(w("الكِتَاب"), w("الكتاب")).matchedInOrder)
    }

    @Test fun alignmentRangesJoinNeighbours() {
        val text = "أولاً: نص، اختبار محايد هنا"
        val toks = ArabicNormalizer.tokensWithRanges(text)
        val r = TokenAlignment.align(w("نص اختبار هنا"), toks.map { it.text })
        val ranges = TokenAlignment.ranges(toks, r.matchedRecordIndices)
        assertEquals(listOf("نص، اختبار", "هنا"), ranges.map { text.substring(it.start, it.end) })
    }

    @Test fun emptyAlignment() {
        assertEquals(0, TokenAlignment.align(emptyList(), w("ا")).matchedInOrder)
    }
}
