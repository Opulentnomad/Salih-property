package com.saudinomad.towercontrol

import com.saudinomad.towercontrol.audio.MusicSynth
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

class MusicSynthTest {
    private val base = MusicSynth.base()
    private val drums = MusicSynth.tension()

    @Test
    fun layersMatchInLengthAndNeverClip() {
        assertEquals(base.size, drums.size)
        assertEquals(48.0, base.size / MusicSynth.RATE.toDouble(), 0.01)
        // Both layers at full volume, at the player's level (0.5), stay in range.
        for (i in base.indices) assertTrue(abs((base[i] + drums[i]) * 0.5) < 32767)
    }

    @Test
    fun loopPointHasNoClick() {
        for (layer in listOf(base, drums)) {
            var typical = 0
            for (i in 1 until layer.size) typical = maxOf(typical, abs(layer[i] - layer[i - 1]))
            assertTrue(abs(layer[0] - layer[layer.size - 1]) <= typical)
        }
    }

    @Test
    fun musicIsContinuousWithoutLongSilence() {
        val sec = MusicSynth.RATE
        for (s in 0 until base.size / sec) {
            var e = 0.0
            for (i in s * sec until (s + 1) * sec) e += base[i].toDouble() * base[i]
            assertTrue("second $s is silent", sqrt(e / sec) > 300)
        }
    }

    @Test
    fun renderIsDeterministic() = assertArrayEquals(base, MusicSynth.base())

    @Test
    fun writePreview() {
        val dir = File(System.getProperty("screenshotDir") ?: "build/screenshots").apply { mkdirs() }
        // Calm for the first loop, then the drums fade in, as when traffic builds up.
        val n = base.size * 2
        val bytes = ByteBuffer.allocate(44 + n * 2).order(ByteOrder.LITTLE_ENDIAN)
        bytes.put("RIFF".toByteArray()).putInt(36 + n * 2).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
        bytes.putInt(MusicSynth.RATE).putInt(MusicSynth.RATE * 2).putShort(2).putShort(16).put("data".toByteArray()).putInt(n * 2)
        for (i in 0 until n) {
            val g = ((i - base.size / 2) / (base.size / 3f)).coerceIn(0f, 1f)
            bytes.putShort(((base[i % base.size] + drums[i % base.size] * g) * 0.8f).toInt().coerceIn(-32767, 32767).toShort())
        }
        File(dir, "music_preview.wav").writeBytes(bytes.array())
    }
}
