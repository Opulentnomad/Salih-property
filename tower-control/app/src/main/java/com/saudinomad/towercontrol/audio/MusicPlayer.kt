package com.saudinomad.towercontrol.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack

/**
 * Streams the two music layers from one background thread, mixed sample by sample so they
 * never drift apart. [tension] (0..1) fades the drums in and out; [ducked] lowers the music
 * while the game is paused. Stays silent if the player is already listening to something else.
 */
class MusicPlayer(context: Context) {
    private val audioManager = context.getSystemService(AudioManager::class.java)

    @Volatile
    var tension = 0f

    @Volatile
    var ducked = false

    @Volatile
    private var worker: Worker? = null

    @Synchronized
    fun start() {
        if (worker?.running == true || audioManager?.isMusicActive == true) return
        worker = Worker().also { it.start() }
    }

    @Synchronized
    fun stop() {
        worker?.running = false
        worker = null
    }

    private inner class Worker : Thread("tc-music") {
        @Volatile
        var running = true

        override fun run() {
            var track: AudioTrack? = null
            try {
                val (base, drums) = layers()
                if (!running) return
                val min = AudioTrack.getMinBufferSize(MusicSynth.RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
                if (min <= 0) return
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(MusicSynth.RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                    )
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(maxOf(min, BLOCK * 4))
                    .build()
                track.play()
                val out = ShortArray(BLOCK)
                var pos = 0
                var gain = 0f
                var drumGain = 0f
                // After stop(), keep going until the fade-out has finished.
                while (running || gain > 0.002f) {
                    val goal = if (!running) 0f else if (ducked) 0.18f else LEVEL
                    val drumGoal = tension.coerceIn(0f, 1f)
                    val slew = if (running) 0.00004f else 0.0004f
                    for (i in 0 until BLOCK) {
                        gain += (goal - gain) * slew
                        drumGain += (drumGoal - drumGain) * 0.00003f
                        val v = (base[pos] + drums[pos] * drumGain) * gain
                        out[i] = v.toInt().coerceIn(-32767, 32767).toShort()
                        if (++pos == base.size) pos = 0
                    }
                    if (track.write(out, 0, BLOCK) < 0) break
                }
            } catch (_: Exception) {
                // No audio output available: play without music.
            } finally {
                running = false
                runCatching { track?.release() }
            }
        }
    }

    companion object {
        private const val BLOCK = 1024
        /** Music sits well under the radio beeps and warnings. */
        private const val LEVEL = 0.5f
        private var cache: Pair<ShortArray, ShortArray>? = null

        @Synchronized
        private fun layers(): Pair<ShortArray, ShortArray> =
            cache ?: (MusicSynth.base() to MusicSynth.tension()).also { cache = it }
    }
}
