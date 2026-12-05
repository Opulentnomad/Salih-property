package app.mangafold

import app.mangafold.domain.Chapter
import app.mangafold.domain.ChapterRanges
import app.mangafold.domain.UrlExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChapterRangesTest {
    private fun ch(n: Double, locked: Boolean = false) = Chapter(number = n, locked = locked, title = "c$n")
    private val all = listOf(ch(1.0), ch(2.0), ch(3.0), ch(4.0), ch(5.0), ch(5.5), ch(6.0), ch(7.0, locked = true))

    @Test fun parsesForms() {
        assertNull(ChapterRanges.parse("all"))
        assertNull(ChapterRanges.parse(" "))
        val s = ChapterRanges.parse("1,3,5-6,10-")!!
        assertEquals(4, s.size)
        assertTrue(ChapterRanges.matches(s, 5.5))
        assertTrue(ChapterRanges.matches(s, 1000.0))
        assertFalse(ChapterRanges.matches(s, 2.0))
    }

    @Test fun validation() {
        assertTrue(ChapterRanges.isValid("1,3,5-10"))
        assertTrue(ChapterRanges.isValid("all"))
        assertFalse(ChapterRanges.isValid("abc"))
        assertFalse(ChapterRanges.isValid("10-5"))
        assertFalse(ChapterRanges.isValid("1,,2"))
    }

    @Test fun selectSkipsLocked() {
        assertEquals(listOf(1.0, 3.0), ChapterRanges.select(all, "1,3").map { it.number })
        assertEquals(7, ChapterRanges.select(all, "all").size)
    }

    @Test fun formatCollapsesOnlyContiguousRuns() {
        val sel = all.filter { it.number in listOf(1.0, 2.0, 3.0, 5.0, 6.0) }
        // 4 and 5.5 are listed but unselected, so 3 and 5 must not merge, nor 5 and 6
        assertEquals("1-3,5,6", ChapterRanges.format(sel, all))
        assertEquals("1-6", ChapterRanges.format(all.filter { it.number <= 6.0 }, all))
        assertEquals("", ChapterRanges.format(emptyList(), all))
    }

    @Test fun formatRoundTripsThroughParse() {
        val sel = all.filter { it.number in listOf(2.0, 3.0, 5.5) }
        val expr = ChapterRanges.format(sel, all)
        assertEquals(sel.map { it.number }, ChapterRanges.select(all, expr).map { it.number })
    }

    @Test fun extractsSharedUrl() {
        assertEquals("https://mangadex.org/title/abc", UrlExtractor.firstUrl("Look: https://mangadex.org/title/abc."))
        assertNull(UrlExtractor.firstUrl("nothing"))
        assertNull(UrlExtractor.firstUrl(null))
    }
}
