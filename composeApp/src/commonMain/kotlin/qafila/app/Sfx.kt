package qafila.app

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Procedural sound: every sound is synthesised from code at start-up (no audio files).
 * Volumes default to gentle levels; failures to open an audio device are silent.
 */
class Sfx(private val out: AudioOut) {
    private var sfxVol = 0.5f
    private var ambVol = 0.3f
    private var enabled = true
    private val sr = out.sampleRate
    private val cache = HashMap<String, ShortArray>()

    fun apply(s: Settings) {
        enabled = !s.muted && s.master > 0f
        sfxVol = s.master * s.sfx
        ambVol = s.master * s.ambient
        out.setLoopVolume(if (enabled) ambVol else 0f)
    }

    fun play(name: String) {
        if (!enabled || sfxVol <= 0.01f) return
        val pcm = cache.getOrPut(name) { SynthBank.make(name, sr) }
        runCatching { out.play(pcm, sfxVol) }
    }

    fun ambient(name: String?) {
        if (name == null) { out.loop(null, 0f); return }
        val pcm = cache.getOrPut("amb_$name") { SynthBank.ambient(name, sr) }
        runCatching { out.loop(pcm, if (enabled) ambVol else 0f) }
    }
}

/** Minimal synth bank; extended in the audio pass. */
object SynthBank {
    fun make(name: String, sr: Int): ShortArray = when (name) {
        "click" -> tone(sr, 0.05, 880.0, 0.25)
        else -> tone(sr, 0.08, 660.0, 0.2)
    }

    fun ambient(name: String, sr: Int): ShortArray = ShortArray(sr)

    fun tone(sr: Int, dur: Double, f: Double, amp: Double): ShortArray {
        val n = (sr * dur).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / sr
            val env = exp(-t * 30)
            (sin(2 * PI * f * t) * env * amp * 32767).toInt().toShort()
        }
    }
}
