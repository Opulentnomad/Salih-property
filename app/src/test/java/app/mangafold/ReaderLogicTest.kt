package app.mangafold

import app.mangafold.domain.NaturalOrder
import app.mangafold.domain.Spread
import app.mangafold.domain.SpreadLayout
import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderLogicTest {
    @Test fun naturalPageOrder() {
        val names = listOf("p10.jpg", "p2.jpg", "p1.jpg", "P003.jpg", "a/p1.jpg")
        assertEquals(listOf("a/p1.jpg", "p1.jpg", "p2.jpg", "P003.jpg", "p10.jpg"), names.sortedWith(NaturalOrder))
    }

    @Test fun naturalLeadingZeros() {
        assertEquals(listOf("001.png", "02.png", "10.png"), listOf("10.png", "02.png", "001.png").sortedWith(NaturalOrder))
    }

    @Test fun singleSpreads() {
        assertEquals(listOf(Spread(0), Spread(1), Spread(2)), SpreadLayout.build(3, double = false))
        assertEquals(emptyList<Spread>(), SpreadLayout.build(0, double = true))
    }

    @Test fun doubleSpreadsWithCover() {
        assertEquals(listOf(Spread(0), Spread(1, 2), Spread(3, 4), Spread(5)), SpreadLayout.build(6, double = true))
        assertEquals(listOf(Spread(0), Spread(1, 2), Spread(3, 4)), SpreadLayout.build(5, double = true))
    }

    @Test fun doubleSpreadsWithoutCover() {
        assertEquals(listOf(Spread(0, 1), Spread(2)), SpreadLayout.build(3, double = true, coverAlone = false))
    }

    @Test fun modeSwitchKeepsPage() {
        val dbl = SpreadLayout.build(10, double = true)
        val single = SpreadLayout.build(10, double = false)
        val idxD = SpreadLayout.indexOfPage(dbl, 4) // page 4 is the second of (3,4)
        assertEquals(Spread(3, 4), dbl[idxD])
        // unfolded -> folded: the exact page the user was on (first page of spread) is preserved
        assertEquals(3, dbl[idxD].first)
        assertEquals(4, SpreadLayout.indexOfPage(single, 4))
        assertEquals(0, SpreadLayout.indexOfPage(dbl, 99))
    }

    @Test fun rtlPutsFirstPageOnTheRight() {
        val s = Spread(1, 2)
        assertEquals(2 to 1, SpreadLayout.slots(s, rtl = true))   // left=2, right=1
        assertEquals(1 to 2, SpreadLayout.slots(s, rtl = false))  // left=1, right=2
    }
}
