package com.saudinomad.towercontrol.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.SystemClock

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

    private var theme = MusicTheme.MENU
    private var stoppedAt = 0L

    @Synchronized
    fun start() {
        if (worker?.running == true) return
        // Respect the player's own music, but don't mistake our own fading track for it.
        val ownFade = SystemClock.elapsedRealtime() - stoppedAt < 2000
        if (!ownFade && audioManager?.isMusicActive == true) return
        worker = Worker(theme).also { it.start() }
    }

    @Synchronized
    fun stop() {
        if (worker?.running == true) stoppedAt = SystemClock.elapsedRealtime()
        worker?.running = false
        worker = null
    }

    /** Switches tunes: the old one fades out while the new one is prepared and fades in. */
    @Synchronized
    fun setTheme(next: MusicTheme) {
        if (next === theme) return
        theme = next
        if (worker?.running == true) {
            stop()
            start()
        }
    }

    private inner class Worker(private val theme: MusicTheme) : Thread("tc-music") {
        @Volatile
        var running = true

        override fun run() {
            var track: AudioTrack? = null
            try {
                val (base, drums) = layers(theme)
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
        /** The last few rendered tunes (about 4 MB each), so moving between screens is instant. */
        private val cache = object : LinkedHashMap<String, Pair<ShortArray, ShortArray>>(4, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<ShortArray, ShortArray>>) = size > 2
        }

        @Synchronized
        private fun layers(t: MusicTheme): Pair<ShortArray, ShortArray> =
            cache.getOrPut(t.id) { MusicSynth.base(t) to MusicSynth.tension(t) }
    }
}
