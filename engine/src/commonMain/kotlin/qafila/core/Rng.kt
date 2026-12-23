package qafila.core

import kotlinx.serialization.Serializable

/**
 * Deterministic, serializable PRNG (xoshiro256** seeded through SplitMix64).
 * Every random decision in a run goes through an [Rng] stored in the game state,
 * so the same seed plus the same choices always reproduces the same run.
 */
@Serializable
class Rng(private var s0: Long, private var s1: Long, private var s2: Long, private var s3: Long) {

    fun nextLong(): Long {
        val result = rotl(s1 * 5, 7) * 9
        val t = s1 shl 17
        s2 = s2 xor s0
        s3 = s3 xor s1
        s1 = s1 xor s2
        s0 = s0 xor s3
        s2 = s2 xor t
        s3 = rotl(s3, 45)
        return result
    }

    /** Uniform double in [0, 1). */
    fun nextDouble(): Double = (nextLong() ushr 11) * (1.0 / (1L shl 53))

    /** Uniform int in [0, bound). */
    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound must be positive: $bound" }
        val r = (nextLong() ushr 1) % bound
        return r.toInt()
    }

    /** Uniform int in [from, toInclusive]. */
    fun range(from: Int, toInclusive: Int): Int =
        if (toInclusive <= from) from else from + nextInt(toInclusive - from + 1)

    fun range(from: Double, to: Double): Double = from + (to - from) * nextDouble()

    fun chance(p: Double): Boolean = nextDouble() < p

    fun <T> pick(list: List<T>): T = list[nextInt(list.size)]

    fun <T> pickOrNull(list: List<T>): T? = if (list.isEmpty()) null else list[nextInt(list.size)]

    fun <T> weighted(items: List<T>, weight: (T) -> Double): T? {
        var total = 0.0
        for (i in items) total += maxOf(0.0, weight(i))
        if (total <= 0.0) return null
        var r = nextDouble() * total
        for (i in items) {
            val w = maxOf(0.0, weight(i))
            if (r < w) return i
            r -= w
        }
        return items.last()
    }

    fun <T> shuffled(list: List<T>): List<T> {
        val out = list.toMutableList()
        for (i in out.size - 1 downTo 1) {
            val j = nextInt(i + 1)
            val tmp = out[i]; out[i] = out[j]; out[j] = tmp
        }
        return out
    }

    /** Approximately normal (Irwin-Hall, 4 samples), mean 0, sd ~1. */
    fun gaussian(): Double {
        var s = 0.0
        repeat(4) { s += nextDouble() }
        return (s - 2.0) * 1.732
    }

    /** Derive an independent child generator (does not disturb other streams' sequences). */
    fun fork(salt: Long): Rng = seeded(nextLong() xor salt)

    fun copy(): Rng = Rng(s0, s1, s2, s3)

    fun fingerprint(): Long = s0 xor (s1 * 31) xor (s2 * 961) xor (s3 * 29791)

    companion object {
        private fun rotl(x: Long, k: Int): Long = (x shl k) or (x ushr (64 - k))

        fun splitMix(seed: Long): Long {
            var z = seed + -0x61c8864680b583ebL
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
            z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
            return z xor (z ushr 31)
        }

        fun seeded(seed: Long): Rng {
            var x = seed
            val a = splitMix(x); x += -0x61c8864680b583ebL
            val b = splitMix(x); x += -0x61c8864680b583ebL
            val c = splitMix(x); x += -0x61c8864680b583ebL
            val d = splitMix(x)
            return Rng(a, b, c, if (a == 0L && b == 0L && c == 0L && d == 0L) 1L else d)
        }

        /** Stable 64-bit hash for strings (FNV-1a), used for seeds from text. */
        fun hashString(s: String): Long {
            var h = -0x340d631b7bdddcdbL
            for (ch in s) {
                h = h xor ch.code.toLong()
                h *= 0x100000001b3L
            }
            return splitMix(h)
        }
    }
}
