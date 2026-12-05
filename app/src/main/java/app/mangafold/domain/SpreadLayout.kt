package app.mangafold.domain

/** A reader "page slot": either one page or a facing pair. */
data class Spread(val first: Int, val second: Int? = null) {
    val pages: List<Int> get() = listOfNotNull(first, second)
    operator fun contains(page: Int) = page == first || page == second
}

/** Pure logic for double-page spreads, so it can be unit-tested without Android. */
object SpreadLayout {
    /**
     * Single mode: one page per spread. Double mode: pairs (1,2),(3,4)… with page 0 (the cover) alone
     * when [coverAlone]; a trailing odd page stands alone.
     */
    fun build(pageCount: Int, double: Boolean, coverAlone: Boolean = true): List<Spread> {
        if (pageCount <= 0) return emptyList()
        if (!double) return List(pageCount) { Spread(it) }
        val out = mutableListOf<Spread>()
        var p = 0
        if (coverAlone) { out += Spread(0); p = 1 }
        while (p < pageCount) {
            out += if (p + 1 < pageCount) Spread(p, p + 1) else Spread(p)
            p += 2
        }
        return out
    }

    /** Index of the spread holding [page], so a mode switch keeps the reader on the same page. */
    fun indexOfPage(spreads: List<Spread>, page: Int): Int =
        spreads.indexOfFirst { page in it }.takeIf { it >= 0 } ?: 0

    /**
     * Left-to-right visual slots of a spread. RTL manga: the first page of the pair is on the RIGHT,
     * so the left slot holds the second page. LTR: first page on the left.
     */
    fun slots(spread: Spread, rtl: Boolean): Pair<Int?, Int?> =
        if (spread.second == null) {
            spread.first to null // single page: centred, second slot unused
        } else if (rtl) spread.second to spread.first else spread.first to spread.second
}
