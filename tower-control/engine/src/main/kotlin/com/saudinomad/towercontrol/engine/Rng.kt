package com.saudinomad.towercontrol.engine

/**
 * Small deterministic RNG (SplitMix64). Platform-independent: the same seed produces the
 * same sequence on every device and JVM, which the daily challenge relies on.
 */
class Rng(seed: Long) {
    private var state: Long = seed

    fun nextLong(): Long {
        state += -0x61c8864680b583ebL
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    /** Uniform in [0, 1). */
    fun nextDouble(): Double = (nextLong() ushr 11) * (1.0 / (1L shl 53))

    /** Uniform in [0, bound). */
    fun nextInt(bound: Int): Int {
        require(bound > 0)
        return ((nextLong() ushr 33) % bound).toInt()
    }

    fun range(lo: Double, hi: Double): Double = lo + (hi - lo) * nextDouble()

    fun chance(p: Double): Boolean = nextDouble() < p

    companion object {
        /** Stable 64-bit hash for building seeds from text (e.g. stage ids, dates). */
        fun hash(text: String): Long {
            var h = -0x340d631b7bdddcdbL // FNV-1a offset basis
            for (ch in text) {
                h = h xor ch.code.toLong()
                h *= 0x100000001b3L
            }
            return h
        }
    }
}
