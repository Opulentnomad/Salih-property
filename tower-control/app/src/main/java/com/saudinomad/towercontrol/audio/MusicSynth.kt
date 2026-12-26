package com.saudinomad.towercontrol.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Renders a [MusicTheme] to PCM entirely in code (no audio files). Each theme becomes two layers
 * of equal length that loop without a gap: [base] (pad, bass and lead) plays all the time and
 * [tension] (frame drum and pulse) is faded in by the game as traffic builds.
 */
object MusicSynth {
    const val RATE = 22050
    private const val BARS = 16

    fun frames(t: MusicTheme): Int = (BARS * t.beatsPerBar * 60.0 / t.bpm * RATE).toInt()

    private fun hz(midi: Double) = 440.0 * 2.0.pow((midi - 69.0) / 12.0)

    private fun note(t: MusicTheme, degree: Int): Double =
        t.tonic + t.scale[Math.floorMod(degree, 7)] + 12.0 * Math.floorDiv(degree, 7)

    fun base(t: MusicTheme): ShortArray {
        val mix = FloatArray(frames(t))
        val beat = 60.0 / t.bpm * RATE
        val bar = mix.size / BARS
        for (b in 0 until BARS) {
            val d = t.bass[b % t.bass.size]
            // Open fifths leave room for the quarter tones of the melody.
            pad(mix, b * bar, bar, hz(note(t, d) - 24), 0.13f)
            pad(mix, b * bar, bar, hz(note(t, d) - 12), 0.07f)
            pad(mix, b * bar, bar, hz(note(t, d + 4) - 12), 0.06f)
        }
        val phraseBeats = 4 * t.beatsPerBar
        t.phrases.forEachIndexed { p, phrase ->
            val notes = phrase.split(' ').map { it.split(':') }.map { it[0].toDouble() to it[1].toInt() }
            notes.forEachIndexed { i, (at, degree) ->
                val start = ((p * phraseBeats + at) * beat).toInt()
                val next = if (i + 1 < notes.size) notes[i + 1].first else phraseBeats.toDouble()
                val len = ((next - at).coerceAtMost(3.0) * beat).toInt()
                val f = hz(note(t, degree))
                // Phrase starts and long notes are leaned on; passing notes stay light.
                val accent = if (i == 0 || next - at >= 1.5) 1f else 0.7f
                val echo = (beat * 0.75).toInt()
                when (t.lead) {
                    Lead.OUD -> pluck(mix, start, f, 0.29f * accent, 2.6, 0.5f, i * 31 + p, echo, t.echo)
                    Lead.QANUN -> pluck(mix, start, f, 0.24f * accent, 1.8, 0.15f, i * 31 + p, echo, t.echo)
                    Lead.LYRE -> pluck(mix, start, f, 0.26f * accent, 1.1, 0.3f, i * 31 + p, echo, t.echo)
                    Lead.FLUTE -> flute(mix, start, len + RATE / 8, f, 0.15f * accent, echo, t.echo)
                    Lead.SYNTH -> synth(mix, start, len, f, 0.11f * accent, echo, t.echo)
                }
            }
        }
        return finish(mix, 0.62f)
    }

    fun tension(t: MusicTheme): ShortArray {
        val mix = FloatArray(frames(t))
        val steps = t.beatsPerBar * 2
        val step = mix.size.toDouble() / (BARS * steps)
        for (i in 0 until BARS * steps) {
            val at = (i * step).toInt()
            when (t.rhythm[i % steps]) {
                'D' -> dum(mix, at, 0.55f)
                'T' -> tak(mix, at, 0.16f, i)
            }
            pulse(mix, at, step.toInt(), hz(note(t, t.bass[(i / steps) % t.bass.size]) - 24), 0.12f)
        }
        return finish(mix, 0.55f)
    }

    /** Slow swelling, slightly detuned tone; overlaps into the next bar and wraps at the loop point. */
    private fun pad(mix: FloatArray, start: Int, bar: Int, f: Double, amp: Float) {
        val fade = min(RATE, bar / 2)
        val total = bar + fade
        val w1 = 2 * PI * f * 0.9985 / RATE
        val w2 = 2 * PI * f * 1.0015 / RATE
        for (i in 0 until total) {
            val env = min(1f, min(i, total - i) / fade.toFloat())
            val s = sin(w1 * i) + sin(w2 * i) + 0.35 * sin(2 * w1 * i)
            mix[(start + i) % mix.size] += (s * 0.5).toFloat() * amp * env * env * (3 - 2 * env)
        }
    }

    /** Karplus-Strong string. [soft] rounds the attack: high for oud, low for a bright qanun. */
    private fun pluck(mix: FloatArray, start: Int, f: Double, amp: Float, seconds: Double, soft: Float, seed: Int, echo: Int, echoAmp: Float) {
        // A fractional read keeps quarter tones in tune despite the whole-sample loop.
        val n = (RATE / f - 0.5).toInt()
        val speed = (n + 0.5) * f / RATE
        val buf = FloatArray(n)
        var r = seed * 7919 + 12345
        var prev = 0f
        for (i in 0 until n) {
            r = r * 1103515245 + 12345
            prev = soft * prev + (1 - soft) * (((r ushr 16) and 0x7fff) / 16384f - 1f)
            buf[i] = prev
        }
        val len = (seconds * RATE).toInt()
        val raw = FloatArray((len * speed).toInt() + 4)
        var k = 0
        for (i in raw.indices) {
            val next = if (k + 1 == n) 0 else k + 1
            raw[i] = buf[k]
            buf[k] = (buf[k] + buf[next]) * 0.4975f
            k = next
        }
        for (i in 0 until len) {
            val pos = i * speed
            val a = pos.toInt()
            val v = (raw[a] + (raw[a + 1] - raw[a]) * (pos - a).toFloat()) * amp * min(1f, (len - i) / 4000f)
            add(mix, start + i, v, echo, echoAmp)
        }
    }

    /** Reed-flute voice: soft attack, late vibrato and a little breath. */
    private fun flute(mix: FloatArray, start: Int, len: Int, f: Double, amp: Float, echo: Int, echoAmp: Float) {
        var phase = 0.0
        var r = start + 99
        var breath = 0f
        val attack = RATE * 0.09f
        val release = RATE * 0.14f
        for (i in 0 until len) {
            val t = i.toDouble() / RATE
            val vibrato = 0.006 * sin(2 * PI * 5.1 * t) * min(1.0, t * 1.6)
            phase += 2 * PI * f * (1 + vibrato) / RATE
            r = r * 1103515245 + 12345
            breath = 0.75f * breath + 0.25f * (((r ushr 16) and 0x7fff) / 16384f - 1f)
            val env = min(1f, min(i / attack, (len - i) / release))
            val s = sin(phase) + 0.32 * sin(2 * phase) + 0.16 * sin(3 * phase)
            add(mix, start + i, ((s + breath * 0.16).toFloat()) * amp * env, echo, echoAmp)
        }
    }

    private fun synth(mix: FloatArray, start: Int, len: Int, f: Double, amp: Float, echo: Int, echoAmp: Float) {
        for (i in 0 until len) {
            val x = 2 * PI * f * i / RATE
            val tone = exp(-i / (RATE * 0.35))
            val env = min(1f, min(i / 120f, (len - i) / 900f)) * (0.45 + 0.55 * exp(-i / (RATE * 0.5)))
            var s = sin(x) + 0.6 * sin(x * 1.004)
            for (h in 2..6) s += sin(x * h) / h * tone
            add(mix, start + i, (s * env).toFloat() * amp, echo, echoAmp)
        }
    }

    private fun add(mix: FloatArray, at: Int, v: Float, echo: Int, echoAmp: Float) {
        mix[at % mix.size] += v
        mix[(at + echo) % mix.size] += v * echoAmp
    }

    private fun dum(mix: FloatArray, start: Int, amp: Float) {
        for (i in 0 until RATE / 3) {
            val t = i.toDouble() / RATE
            mix[(start + i) % mix.size] += (sin(2 * PI * (72 * t + 2.2 * (1 - exp(-t * 28)))) * exp(-t * 13) * min(1.0, i / 60.0)).toFloat() * amp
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
            mix[(start + i) % mix.size] += high * amp * exp(-i / 420.0).toFloat()
        }
    }

    private fun pulse(mix: FloatArray, start: Int, len: Int, f: Double, amp: Float) {
        for (i in 0 until len) {
            val env = min(1.0, i / 200.0) * exp(-i / (len * 0.35)) * min(1.0, (len - i) / 200.0)
            mix[(start + i) % mix.size] += ((sin(2 * PI * f * i / RATE) + 0.4 * sin(4 * PI * f * i / RATE)) * env).toFloat() * amp
        }
    }

    private fun finish(mix: FloatArray, peak: Float): ShortArray {
        var max = 1e-6f
        for (v in mix) max = maxOf(max, abs(v))
        val g = peak / max * Short.MAX_VALUE
        return ShortArray(mix.size) { (mix[it] * g).toInt().toShort() }
    }
}
