package qafila

import qafila.bot.BotKind
import qafila.bot.makeBot
import qafila.bot.playSeason
import qafila.model.Difficulty
import qafila.save.SaveCodec
import qafila.sim.Action
import qafila.sim.Engine
import qafila.sim.NewRun
import qafila.state.Phase
import qafila.state.RunConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DeterminismTest {
    private fun cfg(seed: Long) = RunConfig(seed, "T$seed", Difficulty.NORMAL, "peddler")

    @Test
    fun sameSeedSameChoicesSameRun() {
        for (seed in listOf(3L, 17L, 99L)) {
            val a = playSeason(cfg(seed), makeBot(BotKind.GREEDY, seed))
            val b = playSeason(cfg(seed), makeBot(BotKind.GREEDY, seed))
            assertEquals(SaveCodec.encode(a, 0), SaveCodec.encode(b, 0), "seed $seed diverged")
            assertEquals(Phase.ENDED, a.phase)
        }
    }

    @Test
    fun replayFromActionLogMatches() {
        val actions = mutableListOf<Action>()
        val bot = makeBot(BotKind.CAUTIOUS, 5)
        val original = playSeason(cfg(5), bot) { _, a -> actions.add(a) }
        // replaying the same actions (including failed ones) from a fresh state reproduces the run
        val s = NewRun.create(cfg(5))
        for (a in actions) { if (s.phase == Phase.ENDED) break; Engine.apply(s, a) }
        if (s.phase != Phase.ENDED) qafila.sim.Scoring.finish(s, qafila.state.EndReason.ABANDONED)
        assertEquals(SaveCodec.encode(original, 0), SaveCodec.encode(s, 0))
    }

    @Test
    fun saveLoadMidRunContinuesIdentically() {
        val seed = 11L
        val botA = makeBot(BotKind.GREEDY, seed)
        val s1 = NewRun.create(cfg(seed))
        // play 150 actions, save, reload, continue both with identical bots
        repeat(150) { if (s1.phase != Phase.ENDED) Engine.apply(s1, botA.decide(s1)) }
        val text = SaveCodec.encode(s1, 0)
        val s2 = SaveCodec.decode(text)
        assertEquals(text, SaveCodec.encode(s2, 0))
        val botB = makeBot(BotKind.GREEDY, 999)
        val botC = makeBot(BotKind.GREEDY, 999)
        repeat(300) {
            if (s1.phase != Phase.ENDED) Engine.apply(s1, botB.decide(s1))
            if (s2.phase != Phase.ENDED) Engine.apply(s2, botC.decide(s2))
        }
        assertEquals(SaveCodec.encode(s1, 0), SaveCodec.encode(s2, 0))
    }

    @Test
    fun corruptSaveIsRejected() {
        val s = NewRun.create(cfg(1))
        val text = SaveCodec.encode(s, 0)
        assertFailsWith<Exception> { SaveCodec.decode(text.substring(0, text.length / 2)) }
        assertTrue(SaveCodec.decodeHeader(text) != null)
    }

    @Test
    fun saveSizeIsReasonable() {
        val s = playSeason(cfg(21), makeBot(BotKind.GREEDY, 21))
        val size = SaveCodec.encode(s, 0).length
        println("SAVE end-of-season size=${size / 1024} KiB")
        assertTrue(size < 600_000)
    }
}

class CrossPlatformTest {
    @Test
    fun printCrossCheckHashes() {
        java.io.File("build/crosscheck-jvm-initial.txt").writeText(qafila.tools.CrossCheck.initial().joinToString("\n") + "\n")
        val lines = qafila.tools.CrossCheck.run()
        java.io.File("build/crosscheck-jvm.txt").writeText(lines.joinToString("\n") + "\n")
        kotlin.test.assertEquals(lines, qafila.tools.CrossCheck.run(), "same JVM run twice differs")
        println("CROSSCHECK jvm: ${lines.size} seasons, first ${lines.first()}")
    }

    @Test
    fun detMathMatchesLibraryMath() {
        var worst = 0.0
        var x = 0.013
        while (x < 60.0) {
            for (y in listOf(-1.6, -1.3, -1.0, -0.7, -0.45, 0.33, 0.8, 1.5, 2.5)) {
                val a = qafila.core.DetMath.pow(x, y); val b = Math.pow(x, y)
                worst = maxOf(worst, kotlin.math.abs(a - b) / b)
            }
            x *= 1.0137
        }
        println("DETMATH worst relative error vs Math.pow: $worst")
        kotlin.test.assertTrue(worst < 1e-14)
    }
}
