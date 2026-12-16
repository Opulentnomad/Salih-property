package com.sanad.hadith.core.arabic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Neutral, non-religious test strings only. */
class ArabicNormalizerTest {

    @Test fun removesDiacriticsAndTatweel() {
        assertEquals("الكتاب علي الطاوله", ArabicNormalizer.normalize("الكِتَابُ عَلَى الطـــاوِلَةِ"))
    }

    @Test fun unifiesLetterForms() {
        assertEquals("اسد ايمان امال ا", ArabicNormalizer.normalize("أسد إيمان آمال ٱ"))
        assertEquals("مدرسه مستشفي سوال بير", ArabicNormalizer.normalize("مدرسة مستشفى سؤال بئر"))
    }

    @Test fun convertsDigitsAndCollapsesPunctuation() {
        assertEquals("رقم 123 و 45", ArabicNormalizer.normalize("  رقم ١٢٣، و «۴۵»!  "))
        assertEquals("hello world", ArabicNormalizer.normalize("Hello,   WORLD."))
    }

    @Test fun offsetMapPointsIntoOriginal() {
        val original = "الكِتَابُ، جديد"
        val n = ArabicNormalizer.normalizeWithMap(original)
        assertEquals(n.text.length, n.sourceIndex.size)
        n.text.forEachIndexed { i, c ->
            if (c != ' ') assertEquals(c, ArabicNormalizer.normalize(original[n.sourceIndex[i]].toString()).single())
        }
        assertTrue(n.sourceIndex.toList().zipWithNext().all { (a, b) -> a < b })
    }

    @Test fun normalizationIsIdempotent() {
        val once = ArabicNormalizer.normalize("قَالَ: «إِنَّ الكِتَابَ جَدِيدٌ»")
        assertEquals(once, ArabicNormalizer.normalize(once))
    }

    @Test fun highlightPhraseIncludesTrailingDiacritics() {
        val text = "وَضَعَ الكِتَابُ الجَدِيدُ هُنَا"
        val r = MatchHighlighter.ranges(text, "الكتاب الجديد", MatchMode.EXACT_PHRASE)
        assertEquals(1, r.size)
        assertEquals("الكِتَابُ الجَدِيدُ", text.substring(r[0].start, r[0].end))
    }

    @Test fun highlightPrefixWords() {
        val text = "المكتبات والكتب كثيرة"
        val r = MatchHighlighter.ranges(text, "المكت كثير", MatchMode.ALL_WORDS_PREFIX)
        assertEquals(listOf("المكت", "كثير"), r.map { text.substring(it.start, it.end) })
    }

    @Test fun phraseDoesNotMatchPartialWords() {
        assertTrue(MatchHighlighter.ranges("المكتبات", "المكتب", MatchMode.EXACT_PHRASE).isEmpty())
    }

    @Test fun ftsQueryIsSafe() {
        assertEquals("\"الكتاب الجديد\"", FtsQuery.build("الكِتَابُ \"الجديد\"", MatchMode.EXACT_PHRASE))
        assertEquals("كتب* or* near*", FtsQuery.build("كتب* OR NEAR -", MatchMode.ALL_WORDS_PREFIX))
        assertNull(FtsQuery.build(" ،.!؟ \"*", MatchMode.ALL_WORDS_PREFIX))
    }

    @Test fun snippetKeepsRangesAligned() {
        val text = "كلمة ".repeat(80) + "هدف" + " نهاية".repeat(80)
        val ranges = MatchHighlighter.ranges(text, "هدف", MatchMode.ALL_WORDS_PREFIX)
        val (snip, shifted) = MatchHighlighter.snippet(text, ranges)
        assertTrue(snip.startsWith("… ") && snip.endsWith(" …"))
        assertEquals("هدف", snip.substring(shifted[0].start, shifted[0].end))
    }
}
