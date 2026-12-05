package app.mangafold.domain

/**
 * Chapter range expressions as the upstream CLI takes them: `all`, `1,3,5-10`,
 * `1000-` (1000 and up), decimals allowed (`10.5`).
 */
object ChapterRanges {
    data class Span(val begin: Double, val end: Double) { // end = +Inf for "N-"
        operator fun contains(n: Double) = n >= begin && n <= end
    }

    private val part = Regex("""^(\d+(?:\.\d+)?)(?:(-)(\d+(?:\.\d+)?)?)?$""")

    /** @return null for `all`/blank (every chapter); throws on a malformed expression. */
    fun parse(expr: String): List<Span>? {
        val e = expr.trim()
        if (e.isEmpty() || e.equals("all", ignoreCase = true)) return null
        return e.split(',').map { raw ->
            val m = part.matchEntire(raw.trim()) ?: throw IllegalArgumentException("invalid range \"${raw.trim()}\"")
            val a = m.groupValues[1].toDouble()
            when {
                m.groupValues[2].isEmpty() -> Span(a, a)
                m.groupValues[3].isEmpty() -> Span(a, Double.POSITIVE_INFINITY)
                else -> {
                    val b = m.groupValues[3].toDouble()
                    if (b < a) throw IllegalArgumentException("invalid range \"${raw.trim()}\"") else Span(a, b)
                }
            }
        }
    }

    fun isValid(expr: String): Boolean = runCatching { parse(expr) }.isSuccess

    fun matches(spans: List<Span>?, number: Double): Boolean = spans == null || spans.any { number in it }

    /** Chapters of [all] selected by [expr] (locked ones excluded). */
    fun select(all: List<Chapter>, expr: String): List<Chapter> {
        val spans = parse(expr)
        return all.filter { !it.locked && !it.unnumbered && matches(spans, it.number) }
    }

    /**
     * Compact range string for the chapters in [selected], collapsing runs only when no
     * *unselected* listed chapter lies inside the run (so `5-10` never pulls in a skipped 7).
     */
    fun format(selected: Collection<Chapter>, all: List<Chapter>): String {
        val sel = selected.map { it.number }.distinct().sorted()
        if (sel.isEmpty()) return ""
        val selectedSet = sel.toSet()
        val skipped = all.map { it.number }.filter { it !in selectedSet }.distinct().sorted()
        fun fmt(d: Double) = if (d == Math.floor(d)) d.toLong().toString() else d.toString()
        val out = mutableListOf<String>()
        var i = 0
        while (i < sel.size) {
            var j = i
            while (j + 1 < sel.size && skipped.none { it > sel[j] && it < sel[j + 1] }) j++
            out += if (i == j) fmt(sel[i]) else "${fmt(sel[i])}-${fmt(sel[j])}"
            i = j + 1
        }
        return out.joinToString(",")
    }
}
