package com.saudinomad.towercontrol.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Original score, composed and rendered entirely in code (no audio files). A 48-second loop
 * in maqam Hijaz on D: a warm pad and sparse oud-like plucks ([base]), plus a separate
 * frame-drum and pulse layer ([tension]) that the game fades in as traffic builds.
 * Both layers have the same length and wrap around, so they loop without a gap.
 */
object MusicSynth {
    const val RATE = 22050
    private const val BEAT = 0.75
    private const val BARS = 16
    private const val BEATS_PER_BAR = 4
    val FRAMES = (BARS * BEATS_PER_BAR * BEAT * RATE).toInt()

    /** Chord per bar as MIDI notes, using only Hijaz tones (D Eb F# G A Bb C). */
    private val CHORDS = arrayOf(
        intArrayOf(38, 45, 50, 54), intArrayOf(38, 45, 50, 57), intArrayOf(39, 46, 51, 55), intArrayOf(38, 45, 50, 54),
        intArrayOf(43, 50, 55, 58), intArrayOf(43, 50, 55, 62), intArrayOf(39, 46, 51, 58), intArrayOf(38, 45, 50, 57),
    )

    /** Melody as (beat, MIDI note, loudness): two phrases that answer each other, with rests. */
    private val MELODY = arrayOf(
        doubleArrayOf(0.0, 62.0, 0.9), doubleArrayOf(1.5, 63.0, 0.6), doubleArrayOf(2.0, 66.0, 0.8), doubleArrayOf(3.0, 67.0, 0.7),
        doubleArrayOf(4.0, 69.0, 0.9), doubleArrayOf(6.0, 67.0, 0.6), doubleArrayOf(6.5, 66.0, 0.6), doubleArrayOf(8.0, 63.0, 0.8),
        doubleArrayOf(9.5, 66.0, 0.5), doubleArrayOf(10.0, 63.0, 0.6), doubleArrayOf(12.0, 62.0, 0.9),
        doubleArrayOf(18.0, 67.0, 0.8), doubleArrayOf(19.0, 69.0, 0.6), doubleArrayOf(20.0, 70.0, 0.9), doubleArrayOf(21.5, 69.0, 0.6),
        doubleArrayOf(22.0, 67.0, 0.7), doubleArrayOf(24.0, 66.0, 0.8), doubleArrayOf(25.5, 63.0, 0.6), doubleArrayOf(28.0, 62.0, 0.9),
        doubleArrayOf(34.0, 69.0, 0.7), doubleArrayOf(35.0, 70.0, 0.6), doubleArrayOf(36.0, 72.0, 0.8), doubleArrayOf(37.5, 70.0, 0.6),
        doubleArrayOf(38.0, 69.0, 0.7), doubleArrayOf(40.0, 67.0, 0.8), doubleArrayOf(42.0, 66.0, 0.6), doubleArrayOf(44.0, 69.0, 0.8),
        doubleArrayOf(50.0, 67.0, 0.7), doubleArrayOf(51.0, 66.0, 0.6), doubleArrayOf(52.0, 67.0, 0.8), doubleArrayOf(54.0, 66.0, 0.6),
        doubleArrayOf(55.0, 63.0, 0.6), doubleArrayOf(56.0, 66.0, 0.7), doubleArrayOf(58.0, 63.0, 0.7), doubleArrayOf(60.0, 62.0, 0.9),
    )

    private fun hz(midi: Double) = 440.0 * 2.0.pow((midi - 69.0) / 12.0)

    fun base(): ShortArray {
        val mix = FloatArray(FRAMES)
        val barFrames = FRAMES / BARS
        for (bar in 0 until BARS) {
            for ((v, note) in CHORDS[bar % CHORDS.size].withIndex()) pad(mix, bar * barFrames, barFrames, hz(note.toDouble()), if (v == 0) 0.13f else 0.07f)
        }
        for ((i, n) in MELODY.withIndex()) pluck(mix, (n[0] * BEAT * RATE).toInt(), hz(n[1]), (0.30 * n[2]).toFloat(), 7919 + i)
        return finish(mix, 0.62f)
    }

    fun tension(): ShortArray {
        val mix = FloatArray(FRAMES)
        val eighth = (BEAT / 2 * RATE).toInt()
        // Maqsum rhythm: dum tak . tak dum . tak .
        val pattern = "DT.TD.T."
        for (i in 0 until BARS * BEATS_PER_BAR * 2) {
            when (pattern[i % pattern.length]) {
                'D' -> dum(mix, i * eighth, 0.55f)
                'T' -> tak(mix, i * eighth, 0.16f, i)
            }
            pulse(mix, i * eighth, eighth, hz(if ((i / 8) % 8 == 2 || (i / 8) % 8 == 6) 39.0 else 38.0), 0.12f)
        }
        return finish(mix, 0.55f)
    }

    /** Slow swelling, slightly detuned chord tone; overlaps into the next bar and wraps at the loop point. */
    private fun pad(mix: FloatArray, start: Int, bar: Int, f: Double, amp: Float) {
        val fade = RATE
        val total = bar + fade
        // Whole cycles are not needed: the envelope is zero at both ends.
        val w1 = 2 * PI * f * 0.9985 / RATE
        val w2 = 2 * PI * f * 1.0015 / RATE
        for (i in 0 until total) {
            val env = min(1f, min(i, total - i) / fade.toFloat())
            val s = sin(w1 * i) + sin(w2 * i) + 0.35 * sin(2 * w1 * i) + 0.12 * sin(3 * w2 * i)
            mix[(start + i) % FRAMES] += (s * 0.5).toFloat() * amp * env * env * (3 - 2 * env)
        }
    }

    /** Karplus-Strong plucked string: warm, short and oud-like. */
    private fun pluck(mix: FloatArray, start: Int, f: Double, amp: Float, seed: Int) {
        val n = (RATE / f).toInt()
        val buf = FloatArray(n)
        var r = seed
        var prev = 0f
        for (i in 0 until n) {
            r = r * 1103515245 + 12345
            prev = 0.5f * prev + 0.5f * (((r ushr 16) and 0x7fff) / 16384f - 1f) // soft plectrum
            buf[i] = prev
        }
        val len = (2.6 * RATE).toInt()
        var k = 0
        for (i in 0 until len) {
            val next = if (k + 1 == n) 0 else k + 1
            val out = buf[k]
            buf[k] = (buf[k] + buf[next]) * 0.4975f
            k = next
            val env = min(1f, (len - i) / 4000f)
            mix[(start + i) % FRAMES] += out * amp * env
            mix[(start + i + ECHO) % FRAMES] += out * amp * env * 0.28f
        }
    }

    private val ECHO = (BEAT * 0.75 * RATE).toInt()

    private fun dum(mix: FloatArray, start: Int, amp: Float) {
        for (i in 0 until RATE / 3) {
            val t = i.toDouble() / RATE
            mix[(start + i) % FRAMES] += (sin(2 * PI * (72 * t + 2.2 * (1 - exp(-t * 28)))) * exp(-t * 13) * min(1.0, i / 60.0)).toFloat() * amp
        }
    }

    private fun tak(mix: FloatArray, start: Int, amp: Float, seed: Int) {
        var r = seed * 31 + 17
        var last = 0f
        for (i in 0 until RATE / 10) {
            r = r * 1103515245 + 12345
            val white = ((r ushr 16) and 0x7fff) / 16384f - 1f
            val high = white - last
            last = white
            mix[(start + i) % FRAMES] += high * amp * exp(-i / 420.0).toFloat()
        }
    }

    private fun pulse(mix: FloatArray, start: Int, len: Int, f: Double, amp: Float) {
        for (i in 0 until len) {
            val env = min(1.0, i / 200.0) * exp(-i / (len * 0.35)) * min(1.0, (len - i) / 200.0)
            mix[(start + i) % FRAMES] += ((sin(2 * PI * f * i / RATE) + 0.4 * sin(4 * PI * f * i / RATE)) * env).toFloat() * amp
        }
    }

    private fun finish(mix: FloatArray, peak: Float): ShortArray {
        var max = 1e-6f
        for (v in mix) max = maxOf(max, abs(v))
        val g = peak / max * Short.MAX_VALUE
        return ShortArray(mix.size) { (mix[it] * g).toInt().toShort() }
    }
}
