package qafila.app

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import qafila.core.Rng
import kotlin.concurrent.Volatile
import kotlin.math.roundToInt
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
 * Procedural sound: every sound is synthesised from code (no audio files), always off the UI thread.
 * Volumes default to gentle levels; failures to open an audio device are silent.
 */
class Sfx(private val out: AudioOut) {
    @Volatile private var sfxVol = 0.5f
    @Volatile private var ambVol = 0.3f
    @Volatile private var musicVol = 0.3f
    @Volatile private var enabled = true
    /** 0..1 cross-fade applied on top of the music volume */
    @Volatile private var fade = 0f
    private val sr = out.sampleRate
    // each cache is touched only by its own single-threaded scope
    private val fxScope = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))
    private val bedScope = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))
    private val fxCache = HashMap<String, ShortArray>()
    private val bedCache = HashMap<String, ShortArray>()
    private var currentAmbient: String? = null
    private var currentMusic: String? = null
    private var musicJob: Job? = null

    init {
        fxScope.launch { for (name in listOf("click", "buy", "coins", "page", "arrive", "event")) fxCache.getOrPut(name) { SynthBank.make(name, sr) } }
    }

    private fun musicLevel() = if (enabled) musicVol * fade else 0f

    fun apply(s: Settings) {
        enabled = !s.muted && s.master > 0f
        sfxVol = s.master * s.sfx
        ambVol = s.master * s.ambient
        musicVol = s.master * s.music
        out.setLoopVolume(if (enabled) ambVol else 0f)
        out.setMusicVolume(musicLevel())
    }

    fun play(name: String) {
        if (!enabled || sfxVol <= 0.01f) return
        fxScope.launch { runCatching { out.play(fxCache.getOrPut(name) { SynthBank.make(name, sr) }, sfxVol) } }
    }

    fun ambient(name: String?) {
        if (name == currentAmbient) return
        currentAmbient = name
        bedScope.launch {
            val pcm = name?.let { bedCache.getOrPut("amb_$it") { SynthBank.ambient(it, sr) } }
            if (name == currentAmbient) runCatching { out.loop(pcm, if (enabled) ambVol else 0f) }
        }
    }

    /** Cross-fades to the piece for [mood] (see [SynthBank.MOODS]); null fades to silence. */
    fun music(mood: String?) {
        if (mood == currentMusic) return
        currentMusic = mood
        musicJob?.cancel()
        musicJob = bedScope.launch {
            val pcm = mood?.let { bedCache.getOrPut("music_$it") { SynthBank.music(it, sr) } }
            while (fade > 0f) { fade = (fade - 0.08f).coerceAtLeast(0f); out.setMusicVolume(musicLevel()); delay(40) }
            ensureActive()
            runCatching { out.music(pcm, 0f) }
            while (pcm != null && fade < 1f) { delay(50); fade = (fade + 0.05f).coerceAtMost(1f); out.setMusicVolume(musicLevel()) }
        }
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

    private val RAST = doubleArrayOf(0.0, 200.0, 350.0, 500.0, 700.0, 900.0, 1050.0, 1200.0)
    private val NAHAWAND = doubleArrayOf(0.0, 200.0, 300.0, 500.0, 700.0, 800.0, 1000.0, 1200.0)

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
            // goods dropped into a pack, one coin paid
            "buy" -> { val b = buf(0.35); drum(b, sr, 0.0, 210.0, 90.0, 0.16, 0.8, rng, noise = 0.7); bell(b, sr, 0.09, 2350.0, 0.22, 0.25, 2.01, 1.0, 14.0); toPcm(b, 0.45) }
            // a handful of coins counted out
            "coins" -> { val b = buf(0.6); for (k in 0 until 5) bell(b, sr, k * 0.055, rng.range(2200.0, 3400.0), 0.3, 0.55 - k * 0.07, 2.01, 1.1, 11.0); toPcm(b, 0.5) }
            "water" -> { val b = buf(0.7); for (k in 0 until 9) { val f = rng.range(420.0, 900.0); val s0 = ((k * 0.065) * sr).toInt(); for (i in 0 until (0.07 * sr).toInt()) { val x = i / (0.07 * sr); if (s0 + i < b.size) b[s0 + i] += sin(2 * PI * f * (1 + x * 0.5) * i / sr) * sin(PI * x) * 0.5 } }; toPcm(b, 0.25) }
            "camel" -> { val b = buf(0.9); var ph = 0.0; for (i in b.indices) { val x = i.toDouble() / b.size; ph += 2 * PI * (120 - 45 * x + 7 * sin(x * 60)) / sr; b[i] = (sin(ph) + 0.6 * sin(2 * ph) + 0.4 * sin(3 * ph)) * sin(PI * x) * (0.7 + 0.3 * rng.nextDouble()) }; toPcm(b, 0.4) }
            "deal" -> { val b = buf(1.1); for ((k, deg) in listOf(0, 4, 7).withIndex()) pluck(b, sr, k * 0.11, freq(146.8, RAST[deg]) * 2, 0.9, 0.55, rng); toPcm(b, 0.55) }
            "rest" -> { val b = buf(1.6); ney(b, sr, 0.0, 293.7, 0.7, 0.4, rng); ney(b, sr, 0.6, 261.6, 0.95, 0.4, rng); toPcm(b, 0.2) }
            "nope" -> { val b = buf(0.22); drum(b, sr, 0.0, 130.0, 80.0, 0.1, 0.6, rng); drum(b, sr, 0.1, 110.0, 70.0, 0.1, 0.5, rng); toPcm(b, 0.4) }
            "hit" -> { val b = buf(0.5); drum(b, sr, 0.0, 150.0, 45.0, 0.45, 0.9, rng, noise = 0.45); toPcm(b, 0.65) }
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

    /** Breathy reed-flute note with a slow attack and gentle vibrato. */
    private fun ney(buf: DoubleArray, sr: Int, start: Double, f: Double, dur: Double, amp: Double, rng: Rng) {
        val s0 = (start * sr).toInt()
        val len = (dur * sr).toInt()
        var ph = 0.0
        var lp = 0.0
        for (i in 0 until len) {
            val p = s0 + i
            if (p >= buf.size) break
            val t = i.toDouble() / sr
            ph += 2 * PI * f * (1 + 0.006 * sin(2 * PI * 5.0 * t) * min(1.0, t * 3)) / sr
            val env = min(1.0, t / 0.09) * min(1.0, (dur - t) / 0.18).coerceAtLeast(0.0)
            lp += ((rng.nextDouble() * 2 - 1) - lp) * 0.3
            buf[p] += (sin(ph) + 0.22 * sin(2 * ph) + 0.08 * sin(3 * ph) + lp * 0.22) * env * amp
        }
    }

    /**
     * One piece's character. [drums] is one bar: D = dum, T = tak, t = soft tak, - = rest; its length is the meter.
     */
    private class Style(val tonic: Double, val maqam: DoubleArray, val beat: Double, val drums: String, val density: Double,
                        val ney: Boolean = false, val octave: Double = 2.0, val drone: Double = 1.0, val drum: Double = 1.0)

    private val styles = linkedMapOf(
        "road" to Style(146.8, BAYATI, 0.50, "D-T-", 0.80),
        "road2" to Style(130.8, RAST, 0.56, "D--T-T--", 0.60),
        "town" to Style(146.8, HIJAZ, 0.28, "DT-TD-T-", 0.62),
        "town2" to Style(164.8, RAST, 0.30, "D-TTD-Tt", 0.58),
        "camp" to Style(110.0, NAHAWAND, 0.85, "----", 0.62, ney = true, octave = 4.0, drone = 1.6),
        "sea" to Style(123.5, RAST, 0.32, "D--T-t", 0.55, drone = 1.3),
        "danger" to Style(98.0, HIJAZ, 0.24, "DD-TD-TT", 0.42, drone = 1.8, drum = 1.7),
    )

    /** Every mood with a piece of its own. */
    val MOODS: List<String> get() = styles.keys.toList()

    /**
     * A loop of 24-40 seconds: drone, melody and frame drum. The tune is built from two-bar phrases in A A B A
     * form, so it can be remembered. The loop is a whole number of bars and rings out into its own start, so the
     * rhythm never stumbles when it repeats.
     */
    fun music(mood: String, sr: Int): ShortArray {
        val st = styles[mood] ?: styles.getValue("road")
        val rng = Rng.seeded(Rng.hashString("music:$mood"))
        val meter = st.drums.length
        val phraseBeats = 2 * meter
        val phraseSec = phraseBeats * st.beat
        val forms = (32.0 / (phraseSec * 4)).roundToInt().coerceAtLeast(1)
        val loop = forms * 4 * phraseSec
        val n = (loop * sr).toInt()
        val b = DoubleArray(n + (2.5 * sr).toInt())
        // drone on tonic and fifth, tuned to whole cycles per loop so it has no seam
        fun whole(f: Double) = floor(f * loop + 0.5) / loop
        val f1 = whole(st.tonic / 2); val f2 = whole(st.tonic * 0.75)
        for (i in 0 until n) {
            val t = i.toDouble() / sr
            b[i] += (sin(2 * PI * f1 * t) * 0.10 + sin(2 * PI * f2 * t) * 0.05) * st.drone * (0.8 + 0.2 * sin(2 * PI * 4 * t / loop))
        }
        // null = rest; phrases walk mostly by step and come to rest on the tonic or fifth
        fun phrase(startDeg: Int, endDeg: Int): List<Int?> {
            var deg = startDeg
            return List(phraseBeats) { k ->
                if (k == phraseBeats - 2) endDeg
                else if (k > phraseBeats - 2) null
                else {
                    deg = (deg + (rng.weighted(listOf(-2, -1, 0, 1, 2)) { x -> when (x) { -1, 1 -> 3.0; 0 -> 0.5; else -> 1.0 } } ?: 1)).coerceIn(0, 7)
                    if (k == 0 || rng.chance(st.density)) deg else null
                }
            }
        }
        var at = 0.0
        repeat(forms) {
            val a = phrase(0, 4)
            val answer = a.dropLast(2) + listOf(0, null)
            val c = phrase(5, 4)
            for (ph in listOf(a, answer, c, answer)) {
                for ((k, deg) in ph.withIndex()) {
                    val t = at + k * st.beat
                    when (st.drums[k % meter]) {
                        'D' -> drum(b, sr, t, 120.0, 70.0, 0.4, 0.33 * st.drum, rng)
                        'T' -> drum(b, sr, t, 420.0, 300.0, 0.15, 0.17 * st.drum, rng, noise = 0.6)
                        't' -> drum(b, sr, t, 420.0, 300.0, 0.12, 0.09 * st.drum, rng, noise = 0.6)
                    }
                    if (deg == null) continue
                    val f = freq(st.tonic, st.maqam[deg]) * st.octave
                    if (st.ney) ney(b, sr, t, f, st.beat * 1.5, 0.14, rng)
                    else pluck(b, sr, t, f, min(1.4, st.beat * 4), 0.32, rng, damp = 0.995, bright = 0.35)
                }
                at += phraseSec
            }
        }
        for (i in n until b.size) b[i - n] += b[i]
        // equal loudness (not equal peaks) across pieces, so a change of place never jumps in volume
        val peak = b.maxOf { abs(it) }
        val rms = kotlin.math.sqrt((0 until n).sumOf { b[it] * b[it] } / n)
        return toPcm(b.copyOf(n), min(0.6, 0.075 * peak / rms))
    }
}
