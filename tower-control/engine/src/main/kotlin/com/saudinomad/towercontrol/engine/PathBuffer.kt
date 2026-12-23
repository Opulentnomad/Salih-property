package com.saudinomad.towercontrol.engine

/**
 * Pre-allocated polyline with cumulative arc length. Points are kept roughly
 * [SPACING] apart so arc-length lookups are cheap. No allocation after construction.
 */
class PathBuffer(val capacity: Int = CAPACITY) {
    val xs = DoubleArray(capacity)
    val ys = DoubleArray(capacity)
    /** cum[i] = arc length from point 0 to point i. */
    val cum = DoubleArray(capacity)
    var count = 0
        private set

    val isEmpty get() = count == 0
    val length get() = if (count == 0) 0.0 else cum[count - 1]
    val lastX get() = xs[count - 1]
    val lastY get() = ys[count - 1]

    fun clear() {
        count = 0
    }

    fun isFull() = count >= capacity

    /** Appends a raw point; returns false when full. */
    fun addRaw(x: Double, y: Double): Boolean {
        if (count >= capacity) return false
        xs[count] = x
        ys[count] = y
        cum[count] = if (count == 0) 0.0 else cum[count - 1] + Geo.dist(xs[count - 1], ys[count - 1], x, y)
        count++
        return true
    }

    /**
     * Appends a drawn point, skipping points closer than [SPACING] and filling long jumps
     * with evenly spaced points so fast swipes stay smooth.
     */
    fun addDrawn(x: Double, y: Double) {
        if (count == 0) {
            addRaw(x, y)
            return
        }
        val lx = xs[count - 1]
        val ly = ys[count - 1]
        val d = Geo.dist(lx, ly, x, y)
        if (d < SPACING) return
        val steps = (d / SPACING).toInt()
        for (i in 1..steps) {
            val t = i * SPACING / d
            if (!addRaw(lx + (x - lx) * t, ly + (y - ly) * t)) return
        }
    }

    fun copyFrom(other: PathBuffer, upToInclusive: Int = other.count - 1) {
        count = 0
        val n = minOf(upToInclusive + 1, capacity, other.count)
        for (i in 0 until n) {
            xs[i] = other.xs[i]
            ys[i] = other.ys[i]
            cum[i] = other.cum[i]
        }
        count = n
    }

    /** Index of the first point whose arc length is >= [s] (clamped). */
    fun indexAtArc(s: Double, from: Int = 0): Int {
        var i = from.coerceIn(0, maxOf(0, count - 1))
        while (i < count - 1 && cum[i] < s) i++
        return i
    }

    /** Heading of the chord between arc lengths [s0] and [s1] (s0 < s1). */
    fun chordHeading(s0: Double, s1: Double): Double {
        val i0 = indexAtArc(s0.coerceAtLeast(0.0))
        val i1 = indexAtArc(s1)
        if (i1 <= i0) {
            if (count < 2) return 0.0
            return Geo.headingOf(xs[count - 1] - xs[count - 2], ys[count - 1] - ys[count - 2])
        }
        return Geo.headingOf(xs[i1] - xs[i0], ys[i1] - ys[i0])
    }

    companion object {
        const val CAPACITY = 640
        const val SPACING = 8.0
    }
}
