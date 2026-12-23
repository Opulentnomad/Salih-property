package com.saudinomad.towercontrol.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class Sfx { SELECT, CLEARED, THUD, CHIME, WARNING, STRIKE, RADIO, INVALID, EMERGENCY }

/**
 * Every sound is synthesized here as 16-bit PCM: there are no audio files in the app.
 * Playback happens on a single background thread so the game loop never blocks.
 */
class SoundSynth {
    private val executor: ExecutorService = Executors.newSingleThreadExecutor { r -> Thread(r, "tc-sound").apply { isDaemon = true } }
    private val tracks = HashMap<Sfx, AudioTrack>()
    @Volatile
    private var released = false

    init {
        executor.execute {
            for (s in Sfx.entries) {
                try {
                    tracks[s] = buildTrack(render(s))
                } catch (_: Exception) {
                    // Audio unavailable (emulator without output, test environment): stay silent.
                }
            }
        }
    }

    fun play(s: Sfx) {
        if (released) return
        executor.execute {
            val t = tracks[s] ?: return@execute
            try {
                if (t.playState == AudioTrack.PLAYSTATE_PLAYING) t.stop()
                t.reloadStaticData()
                t.play()
            } catch (_: Exception) {
            }
        }
    }

    fun release() {
        released = true
        executor.execute {
            for (t in tracks.values) runCatching { t.release() }
            tracks.clear()
        }
        executor.shutdown()
    }

    private fun buildTrack(pcm: ShortArray): AudioTrack {
        val bytes = pcm.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
            )
            .setAudioFormat(
                AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(bytes)
            .build()
        track.write(pcm, 0, pcm.size)
        return track
    }

    companion object {
        const val RATE = 22050

        /** Pure function: renders a sound to PCM (unit-testable, deterministic). */
        fun render(s: Sfx): ShortArray = when (s) {
            Sfx.SELECT -> tone(listOf(Note(1320.0, 0.035, 0.25)))
            Sfx.CLEARED -> concat(noise(0.05, 0.10), tone(listOf(Note(1000.0, 0.07, 0.30), Note(1400.0, 0.09, 0.30))))
            Sfx.THUD -> thud()
            Sfx.CHIME -> bell(listOf(660.0, 990.0), 0.55)
            Sfx.WARNING -> tone(listOf(Note(880.0, 0.12, 0.38), Note(660.0, 0.12, 0.38), Note(880.0, 0.12, 0.38), Note(660.0, 0.12, 0.38)))
            Sfx.STRIKE -> buzz(196.0, 0.42)
            Sfx.RADIO -> concat(noise(0.06, 0.12), tone(listOf(Note(1200.0, 0.05, 0.22))))
            Sfx.INVALID -> tone(listOf(Note(330.0, 0.08, 0.30), Note(247.0, 0.12, 0.30)))
            Sfx.EMERGENCY -> tone(listOf(Note(1568.0, 0.07, 0.30), Note(0.0, 0.04, 0.0), Note(1568.0, 0.07, 0.30), Note(0.0, 0.04, 0.0), Note(1568.0, 0.07, 0.30)))
        }

        private class Note(val freq: Double, val dur: Double, val amp: Double)

        private fun tone(notes: List<Note>): ShortArray {
            val out = ArrayList<Short>()
            for (n in notes) {
                val len = (n.dur * RATE).toInt()
                for (i in 0 until len) {
                    val env = envelope(i, len)
                    val v = if (n.freq <= 0) 0.0 else sin(2 * PI * n.freq * i / RATE) * n.amp * env
                    out += (v * Short.MAX_VALUE).toInt().toShort()
                }
            }
            return out.toShortArray()
        }

        private fun envelope(i: Int, len: Int): Double {
            val attack = minOf(len / 8, (0.005 * RATE).toInt()).coerceAtLeast(1)
            val release = minOf(len / 4, (0.02 * RATE).toInt()).coerceAtLeast(1)
            return when {
                i < attack -> i.toDouble() / attack
                i > len - release -> (len - i).toDouble() / release
                else -> 1.0
            }
        }

        private fun bell(freqs: List<Double>, dur: Double): ShortArray {
            val len = (dur * RATE).toInt()
            return ShortArray(len) { i ->
                val t = i.toDouble() / RATE
                var v = 0.0
                freqs.forEachIndexed { k, f -> v += sin(2 * PI * f * t) * exp(-t * (5.0 + k * 2)) * 0.22 }
                val a = if (i < 80) i / 80.0 else 1.0
                (v * a * Short.MAX_VALUE).toInt().toShort()
            }
        }

        private fun thud(): ShortArray {
            val len = (0.22 * RATE).toInt()
            var seed = 1234567
            return ShortArray(len) { i ->
                val t = i.toDouble() / RATE
                seed = seed * 1103515245 + 12345
                val n = ((seed ushr 16) and 0x7fff) / 32768.0 - 0.5
                val v = sin(2 * PI * (90.0 - 40 * t) * t) * exp(-t * 18) * 0.55 + n * exp(-t * 60) * 0.25
                (v * Short.MAX_VALUE).toInt().toShort()
            }
        }

        private fun buzz(freq: Double, dur: Double): ShortArray {
            val len = (dur * RATE).toInt()
            return ShortArray(len) { i ->
                val t = i.toDouble() / RATE
                // Soft square: a few odd harmonics.
                var v = 0.0
                for (h in 1..7 step 2) v += sin(2 * PI * freq * h * t) / h
                val env = envelope(i, len)
                (v * 0.28 * env * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
            }
        }

        private fun noise(dur: Double, amp: Double): ShortArray {
            val len = (dur * RATE).toInt()
            var seed = 987654
            return ShortArray(len) { i ->
                seed = seed * 1103515245 + 12345
                val n = ((seed ushr 16) and 0x7fff) / 32768.0 - 0.5
                (n * amp * 2 * envelope(i, len) * Short.MAX_VALUE).toInt().toShort()
            }
        }

        private fun concat(vararg parts: ShortArray): ShortArray {
            val out = ShortArray(parts.sumOf { it.size })
            var o = 0
            for (p in parts) {
                p.copyInto(out, o)
                o += p.size
            }
            return out
        }
    }
}
