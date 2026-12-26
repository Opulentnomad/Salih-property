package com.saudinomad.towercontrol

import com.saudinomad.towercontrol.audio.MusicSynth
import com.saudinomad.towercontrol.audio.MusicTheme
import com.saudinomad.towercontrol.engine.Campaign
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
    private companion object {
        val rendered by lazy { MusicTheme.ALL.associateWith { MusicSynth.base(it) to MusicSynth.tension(it) } }
    }

    @Test
    fun everyAirportHasItsOwnTune() {
        val themes = Campaign.airports.map { MusicTheme.of(it.id) }
        assertEquals(Campaign.airports.map { it.id }, themes.map { it.id })
        assertEquals(6, themes.map { it.phrases.toList() }.toSet().size)
        assertEquals(6, themes.map { Triple(it.scale.toList(), it.bpm, it.lead) }.toSet().size)
    }

    @Test
    fun themesAreWellFormed() {
        for (t in MusicTheme.ALL) {
            assertEquals(t.id, t.beatsPerBar * 2, t.rhythm.length)
            assertEquals(t.id, 4, t.phrases.size)
            for (p in t.phrases) {
                val beats = p.split(' ').map { it.substringBefore(':').toDouble() }
                assertEquals("${t.id} $p", beats.sorted().distinct(), beats)
                assertTrue(beats.last() < 4 * t.beatsPerBar)
            }
        }
    }

    @Test
    fun layersMatchLoopCleanlyAndNeverClip() {
        for ((t, layers) in rendered) {
            val (base, drums) = layers
            assertEquals(base.size, drums.size)
            assertTrue("${t.id} is ${base.size / MusicSynth.RATE} s", base.size / MusicSynth.RATE in 25..60)
            for (i in base.indices) assertTrue(abs((base[i] + drums[i]) * 0.5) < 32767)
            for (layer in listOf(base, drums)) {
                var biggest = 0
                for (i in 1 until layer.size) biggest = maxOf(biggest, abs(layer[i] - layer[i - 1]))
                assertTrue("${t.id} clicks at the loop point", abs(layer[0] - layer[layer.size - 1]) <= biggest)
            }
            val sec = MusicSynth.RATE
            for (s in 0 until base.size / sec) {
                var e = 0.0
                for (i in s * sec until (s + 1) * sec) e += base[i].toDouble() * base[i]
                assertTrue("${t.id} second $s is silent", sqrt(e / sec) > 300)
            }
        }
    }

    @Test
    fun renderIsDeterministic() = assertArrayEquals(rendered.getValue(MusicTheme.TAIF).first, MusicSynth.base(MusicTheme.TAIF))

    /** 20 seconds of each airport's tune, drums entering halfway, for listening outside the game. */
    @Test
    fun writePreview() {
        val dir = File(System.getProperty("screenshotDir") ?: "build/screenshots").apply { mkdirs() }
        val part = 20 * MusicSynth.RATE
        val themes = MusicTheme.ALL.drop(1)
        val n = part * themes.size
        val out = ByteBuffer.allocate(44 + n * 2).order(ByteOrder.LITTLE_ENDIAN)
        out.put("RIFF".toByteArray()).putInt(36 + n * 2).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
        out.putInt(MusicSynth.RATE).putInt(MusicSynth.RATE * 2).putShort(2).putShort(16).put("data".toByteArray()).putInt(n * 2)
        for (t in themes) {
            val (base, drums) = rendered.getValue(t)
            for (i in 0 until part) {
                val fade = minOf(1f, i / 8000f, (part - i) / 20000f)
                val g = ((i - part * 0.45f) / (part * 0.15f)).coerceIn(0f, 1f)
                out.putShort(((base[i] + drums[i] * g) * 0.8f * fade).toInt().coerceIn(-32767, 32767).toShort())
            }
        }
        File(dir, "music_airports.wav").writeBytes(out.array())
    }
}
