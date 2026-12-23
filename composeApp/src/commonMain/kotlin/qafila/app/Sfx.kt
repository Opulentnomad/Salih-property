package qafila.app

import qafila.core.Rng
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Procedural sound: every sound is synthesised from code at start-up (no audio files).
 * Volumes default to gentle levels; failures to open an audio device are silent.
 */
class Sfx(private val out: AudioOut) {
    private var sfxVol = 0.5f
    private var ambVol = 0.3f
    private var musicVol = 0.3f
    private var enabled = true
    private val sr = out.sampleRate
    private val cache = HashMap<String, ShortArray>()
    private var currentAmbient: String? = null
    private var musicOn = false

    fun apply(s: Settings) {
        enabled = !s.muted && s.master > 0f
        sfxVol = s.master * s.sfx
        ambVol = s.master * s.ambient
        musicVol = s.master * s.music
        out.setLoopVolume(if (enabled) ambVol else 0f)
        out.setMusicVolume(if (enabled) musicVol else 0f)
    }

    fun play(name: String) {
        if (!enabled || sfxVol <= 0.01f) return
        val pcm = cache.getOrPut(name) { SynthBank.make(name, sr) }
        runCatching { out.play(pcm, sfxVol) }
    }

    fun ambient(name: String?) {
        if (name == currentAmbient) return
        currentAmbient = name
        if (name == null) { out.loop(null, 0f); return }
        val pcm = cache.getOrPut("amb_$name") { SynthBank.ambient(name, sr) }
        runCatching { out.loop(pcm, if (enabled) ambVol else 0f) }
    }

    fun music(on: Boolean) {
        if (on == musicOn) return
        musicOn = on
        if (!on) { out.music(null, 0f); return }
        val pcm = cache.getOrPut("music") { SynthBank.music(sr, 7L) }
        runCatching { out.music(pcm, if (enabled) musicVol else 0f) }
    }
}

/**
 * Small synthesis toolkit: Karplus–Strong plucked strings (oud-like), FM bells (camel bells, coins),
 * filtered noise (wind, sand, murmur), pitch-dropping membranes (frame drum), and maqam melodies with
 * quarter-tones (Bayati, Hijaz) — something only a synthesiser makes easy.
 */
object SynthBank {
    // maqam degrees in cents above the tonic
    private val HIJAZ = doubleArrayOf(0.0, 100.0, 400.0, 500.0, 700.0, 800.0, 1000.0, 1200.0)
    private val BAYATI = doubleArrayOf(0.0, 150.0, 300.0, 500.0, 700.0, 800.0, 1000.0, 1200.0)

    private fun freq(tonic: Double, cents: Double) = tonic * 2.0.pow(cents / 1200.0)

    private fun toPcm(buf: DoubleArray, gain: Double = 0.9): ShortArray {
        var peak = 1e-9
        for (v in buf) peak = max(peak, abs(v))
        val g = gain / peak
        return ShortArray(buf.size) { i -> (tanh(buf[i] * g * 1.1) * 32767 * 0.92).toInt().toShort() }
    }

    private fun pluck(buf: DoubleArray, sr: Int, start: Double, f: Double, dur: Double, amp: Double, rng: Rng, damp: Double = 0.996, bright: Double = 0.5) {
        val n = max(2, (sr / f).toInt())
        val line = DoubleArray(n) { (rng.nextDouble() * 2 - 1) }
        // soften the excitation for a warmer, oud-like attack
        for (k in 1 until n) line[k] = line[k] * bright + line[k - 1] * (1 - bright)
        val s0 = (start * sr).toInt()
        val len = (dur * sr).toInt()
        var idx = 0
        for (i in 0 until len) {
            val p = s0 + i
            if (p >= buf.size) break
            val cur = line[idx]
            val next = line[(idx + 1) % n]
            line[idx] = (cur + next) * 0.5 * damp
            val env = if (i < 40) i / 40.0 else 1.0
            buf[p] += cur * amp * env
            idx = (idx + 1) % n
        }
    }

    private fun bell(buf: DoubleArray, sr: Int, start: Double, f: Double, dur: Double, amp: Double, ratio: Double = 1.41, index: Double = 2.2, decay: Double = 4.0) {
        val s0 = (start * sr).toInt()
        val len = (dur * sr).toInt()
        for (i in 0 until len) {
            val p = s0 + i
            if (p >= buf.size) break
            val t = i.toDouble() / sr
            val env = exp(-t * decay) * min(1.0, i / 30.0)
            val mod = sin(2 * PI * f * ratio * t) * index * env
            buf[p] += sin(2 * PI * f * t + mod) * amp * env
        }
    }

    private fun drum(buf: DoubleArray, sr: Int, start: Double, f0: Double, f1: Double, dur: Double, amp: Double, rng: Rng, noise: Double = 0.3) {
        val s0 = (start * sr).toInt()
        val len = (dur * sr).toInt()
        var phase = 0.0
        var lp = 0.0
        for (i in 0 until len) {
            val p = s0 + i
            if (p >= buf.size) break
            val t = i.toDouble() / sr
            val f = f1 + (f0 - f1) * exp(-t * 18)
            phase += 2 * PI * f / sr
            val env = exp(-t * 9)
            lp += ((rng.nextDouble() * 2 - 1) - lp) * 0.25
            buf[p] += (sin(phase) * (1 - noise) + lp * noise * exp(-t * 30) * 3) * amp * env
        }
    }

    private fun noiseBed(sr: Int, seconds: Double, rng: Rng, cutoff: Double, lfoHz: Double, depth: Double, amp: Double): DoubleArray {
        val n = (sr * seconds).toInt()
        val out = DoubleArray(n)
        var lp1 = 0.0
        var lp2 = 0.0
        val a = 1 - exp(-2 * PI * cutoff / sr)
        for (i in 0 until n) {
            val w = rng.nextDouble() * 2 - 1
            lp1 += (w - lp1) * a
            lp2 += (lp1 - lp2) * a
            val t = i.toDouble() / sr
            val lfo = 1 - depth + depth * (0.5 + 0.5 * sin(2 * PI * lfoHz * t) * (0.6 + 0.4 * sin(2 * PI * lfoHz * 2.7 * t + 1.3)))
            out[i] = lp2 * lfo * amp
        }
        return out
    }

    /** Make the end flow into the start so the clip loops without a click. */
    private fun seamless(buf: DoubleArray, sr: Int, fade: Double = 0.6): DoubleArray {
        val f = min((fade * sr).toInt(), buf.size / 3)
        val n = buf.size - f
        val out = DoubleArray(n)
        for (i in 0 until n) out[i] = buf[i]
        for (i in 0 until f) {
            val x = i.toDouble() / f
            out[i] = buf[n + i] * (1 - x) + buf[i] * x
        }
        return out
    }

    fun make(name: String, sr: Int): ShortArray {
        val rng = Rng.seeded(Rng.hashString(name))
        val d = 0.4 * 3.14 // ~1.25 s scratch length
        fun buf(sec: Double) = DoubleArray((sr * sec).toInt())
        return when (name) {
            "click" -> { val b = buf(0.06); drum(b, sr, 0.0, 900.0, 500.0, 0.05, 0.6, rng, noise = 0.6); toPcm(b, 0.45) }
            "coin" -> { val b = buf(0.5); bell(b, sr, 0.0, 2350.0, 0.45, 0.6, 2.01, 1.2, 9.0); bell(b, sr, 0.06, 3120.0, 0.4, 0.4, 2.01, 1.0, 10.0); toPcm(b, 0.5) }
            "depart" -> { val b = buf(1.4); bell(b, sr, 0.0, 880.0, 1.2, 0.7); bell(b, sr, 0.42, 880.0, 1.0, 0.55); pluck(b, sr, 0.2, freq(146.8, HIJAZ[4]), 1.1, 0.5, rng); toPcm(b, 0.6) }
            "arrive" -> { val b = buf(1.6); val ton = 146.8; for ((k, deg) in listOf(0, 2, 4, 3).withIndex()) pluck(b, sr, k * 0.22, freq(ton, HIJAZ[deg]) * 2, 1.0, 0.6, rng); toPcm(b, 0.6) }
            "event" -> { val b = buf(1.5); drum(b, sr, 0.0, 180.0, 90.0, 0.5, 0.6, rng); pluck(b, sr, 0.12, freq(196.0, BAYATI[1]) * 2, 1.2, 0.5, rng); pluck(b, sr, 0.36, freq(196.0, BAYATI[0]) * 2, 1.1, 0.45, rng); toPcm(b, 0.55) }
            "danger" -> { val b = buf(1.4); for ((k, t) in listOf(0.0, 0.35, 0.6, 0.8, 0.95).withIndex()) drum(b, sr, t, 140.0, 55.0, 0.45, 0.8 - k * 0.08, rng); toPcm(b, 0.7) }
            "strike" -> { val b = buf(0.35); drum(b, sr, 0.0, 300.0, 80.0, 0.3, 0.8, rng, noise = 0.7); toPcm(b, 0.6) }
            "victory" -> { val b = buf(2.4); val ton = 146.8; for ((k, deg) in listOf(0, 2, 3, 4, 7).withIndex()) pluck(b, sr, k * 0.18, freq(ton, HIJAZ[deg]) * 2, 1.6, 0.6, rng); bell(b, sr, 1.0, 1175.0, 1.3, 0.3); toPcm(b, 0.65) }
            "defeat" -> { val b = buf(2.4); val ton = 146.8; for ((k, deg) in listOf(4, 3, 1, 0).withIndex()) pluck(b, sr, k * 0.3, freq(ton, BAYATI[deg]) * 2, 1.6, 0.6, rng, damp = 0.994); toPcm(b, 0.6) }
            "page" -> { val b = noiseBed(sr, 0.18, rng, 2500.0, 5.0, 0.9, 0.5); for (i in b.indices) b[i] *= sin(PI * i / b.size); toPcm(b, 0.3) }
            else -> { val b = buf(d / 10); bell(b, sr, 0.0, 660.0, 0.1, 0.4); toPcm(b, 0.4) }
        }
    }

    fun ambient(name: String, sr: Int): ShortArray {
        val rng = Rng.seeded(Rng.hashString("amb:$name"))
        return when (name) {
            "wind" -> toPcm(seamless(noiseBed(sr, 12.0, rng, 380.0, 0.09, 0.7, 1.0), sr), 0.55)
            "storm" -> {
                val b = noiseBed(sr, 10.0, rng, 900.0, 0.23, 0.6, 1.0)
                val hiss = noiseBed(sr, 10.0, rng.fork(1), 3200.0, 0.5, 0.8, 0.35)
                for (i in b.indices) b[i] += hiss[i]
                toPcm(seamless(b, sr), 0.8)
            }
            "night" -> {
                val b = noiseBed(sr, 12.0, rng, 260.0, 0.07, 0.6, 0.6)
                // crickets: amplitude-modulated high sine chirps
                var t0 = 0.3
                while (t0 < 11.0) {
                    val f = rng.range(4200.0, 4800.0)
                    val chirps = rng.range(3, 6)
                    for (c in 0 until chirps) {
                        val s0 = ((t0 + c * 0.07) * sr).toInt()
                        for (i in 0 until (0.04 * sr).toInt()) { val p = s0 + i; if (p < b.size) b[p] += sin(2 * PI * f * i / sr) * sin(PI * i / (0.04 * sr)) * 0.06 }
                    }
                    t0 += rng.range(0.6, 1.6)
                }
                toPcm(seamless(b, sr), 0.45)
            }
            "town" -> {
                val b = noiseBed(sr, 12.0, rng, 520.0, 0.35, 0.5, 0.8)
                // distant voices band + occasional bells and plucks
                var t = 0.8
                while (t < 11.0) {
                    if (rng.chance(0.5)) bell(b, sr, t, rng.range(800.0, 1000.0), 1.0, 0.18) else pluck(b, sr, t, freq(146.8, HIJAZ[rng.nextInt(8)]) * 2, 0.9, 0.16, rng)
                    t += rng.range(1.2, 2.8)
                }
                toPcm(seamless(b, sr), 0.5)
            }
            "sea" -> {
                val n = (sr * 12.0).toInt()
                val b = noiseBed(sr, 12.0, rng, 700.0, 0.0, 0.0, 1.0)
                for (i in 0 until n) { val t = i.toDouble() / sr; b[i] *= 0.25 + 0.75 * (0.5 + 0.5 * sin(2 * PI * t / 6.0)).pow(2.0) }
                toPcm(seamless(b, sr), 0.55)
            }
            else -> ShortArray(sr)
        }
    }

    /**
     * A gentle 32-second loop: drone on the tonic and fifth, an oud-like melody that walks maqam Bayati
     * (with its three-quarter-tone second), and a soft frame drum on the strong beats.
     */
    fun music(sr: Int, seed: Long): ShortArray {
        val rng = Rng.seeded(seed)
        val seconds = 32.0
        val b = DoubleArray((sr * seconds).toInt())
        val ton = 146.8 // D
        // drone
        for (i in b.indices) {
            val t = i.toDouble() / sr
            b[i] += (sin(2 * PI * ton / 2 * t) * 0.10 + sin(2 * PI * ton * 0.75 * t) * 0.05) * (0.8 + 0.2 * sin(2 * PI * t / 8))
        }
        val beat = 0.5
        var t = 0.0
        var deg = 0
        var bar = 0
        while (t < seconds - 1.5) {
            // frame drum: dum on 1, tak on 3 of each 4-beat bar
            val pos = ((t / beat).toInt()) % 4
            if (pos == 0) drum(b, sr, t, 120.0, 70.0, 0.4, 0.35, rng)
            if (pos == 2) drum(b, sr, t, 420.0, 300.0, 0.15, 0.18, rng, noise = 0.6)
            // melody: phrase-shaped random walk, resting on the tonic at phrase ends
            val phraseEnd = pos == 3 && bar % 2 == 1
            if (phraseEnd) deg = if (rng.chance(0.6)) 0 else 4
            else {
                val step = rng.weighted(listOf(-2, -1, 0, 1, 2)) { s -> when (s) { -1, 1 -> 3.0; 0 -> 0.6; else -> 1.0 } } ?: 1
                deg = (deg + step).coerceIn(0, 7)
            }
            if (rng.chance(0.85)) {
                pluck(b, sr, t, freq(ton, BAYATI[deg]) * 2, 1.2, 0.32, rng, damp = 0.995, bright = 0.35)
                if (rng.chance(0.25)) pluck(b, sr, t + beat / 2, freq(ton, BAYATI[(deg + 1).coerceAtMost(7)]) * 2, 0.6, 0.18, rng, damp = 0.995, bright = 0.35)
            }
            t += beat
            if (pos == 3) bar++
        }
        return toPcm(seamless(b, sr, 1.0), 0.5)
    }
}
