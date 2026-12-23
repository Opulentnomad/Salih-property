package qafila.core

import kotlin.math.sqrt

/**
 * Platform-identical math. Library pow/exp/log/hypot may differ in the last bit between the JVM, Android's
 * libm and Kotlin/Native; these use only IEEE-754 basic operations (+ − × ÷ sqrt, all exactly rounded),
 * so a seed produces the same season on every device (daily seeds, share codes).
 */
object DetMath {
    private const val LN2_HI = 6.93147180369123816490e-01
    private const val LN2_LO = 1.90821492927058770002e-10
    private const val INV_LN2 = 1.44269504088896338700e+00

    fun dist(dx: Double, dy: Double): Double = sqrt(dx * dx + dy * dy)

    /** Natural log for x > 0. */
    fun ln(x: Double): Double {
        require(x > 0.0) { "ln of non-positive" }
        val bits = x.toRawBits()
        var e = ((bits ushr 52) and 0x7FF).toInt() - 1023
        var m = Double.fromBits((bits and 0x000FFFFFFFFFFFFFL) or 0x3FF0000000000000L) // [1, 2)
        if (m > 1.4142135623730951) { m *= 0.5; e += 1 }
        val s = (m - 1.0) / (m + 1.0)
        val s2 = s * s
        var term = s
        var sum = 0.0
        var k = 1
        while (k <= 41) { sum += term / k; term *= s2; k += 2 }
        return e * LN2_HI + (e * LN2_LO + 2.0 * sum)
    }

    fun exp(x: Double): Double {
        if (x > 709.0) return Double.POSITIVE_INFINITY
        if (x < -745.0) return 0.0
        val kd = x * INV_LN2
        val k = (if (kd >= 0) kd + 0.5 else kd - 0.5).toLong().toInt()
        val r = (x - k * LN2_HI) - k * LN2_LO
        var term = 1.0
        var sum = 1.0
        for (n in 1..22) { term = term * r / n; sum += term }
        return scale(sum, k)
    }

    private fun scale(v: Double, k: Int): Double {
        var out = v
        var kk = k
        while (kk > 1000) { out *= Double.fromBits(((1000 + 1023).toLong()) shl 52); kk -= 1000 }
        while (kk < -1000) { out *= Double.fromBits(((-1000 + 1023).toLong()) shl 52); kk += 1000 }
        return out * Double.fromBits(((kk + 1023).toLong()) shl 52)
    }

    /** x^y for x > 0. */
    fun pow(x: Double, y: Double): Double = if (y == 0.0) 1.0 else if (y == 1.0) x else exp(y * ln(x))
}
