package qafila.app

import qafila.model.Difficulty
import qafila.sim.Action
import qafila.state.Phase
import kotlin.math.abs
import kotlin.test.*

private class FakePlatform : Platform by ShotPlatform()

class FeelTest {
    private fun app() = AppState(FakePlatform())

    @Test
    fun everyMusicMoodIsDistinctAndLoopsWithoutAClick() {
        val sr = 22050
        val pieces = SynthBank.MOODS.associateWith { SynthBank.music(it, sr) }
        assertEquals(7, pieces.values.map { it.contentHashCode() }.toSet().size)
        for ((mood, pcm) in pieces) {
            assertTrue(pcm.size / sr in 20..45, "$mood lasts ${pcm.size / sr}s")
            // the step across the loop point is no larger than the steps the piece itself makes
            val biggest = (1 until pcm.size).maxOf { abs(pcm[it] - pcm[it - 1]) }
            assertTrue(abs(pcm.first() - pcm.last()) <= biggest, "$mood clicks at its loop point")
        }
    }

    @Test
    fun actionsHaveTheirOwnSoundsAndArrivalWaitsForTheVignette() {
        val a = app()
        val heard = mutableListOf<String>()
        val s = a.createState(a.newConfig("TUTORIAL-1", Difficulty.EASY, "peddler", emptyList(), tutorial = true))
        val g = GameSession(s, 1, { heard += it }) {}
        val cheap = qafila.sim.Engine.market(s)!!.goods.first { qafila.sim.Engine.maxBuy(s, it.good) > 0 }.good
        g.act(Action.Buy(cheap, 1)); g.act(Action.Sell(cheap, 1)); g.act(Action.BuyWater(5)); g.act(Action.Sell(cheap, 999_999))
        assertEquals(listOf("buy", "coins", "water"), heard.take(3))
        heard.clear()
        g.act(Action.Travel(s.map.routesFrom(s.caravan.node).first().id))
        assertEquals(listOf("depart"), heard)
        g.endJourneyShow()
        assertEquals(listOf("depart", "event"), heard)
    }

    @Test
    fun theLessonNeverReplacesASeasonInProgress() {
        val a = app()
        for (slot in 1..3) a.saves.writeText(slot, a.saves.encode(a.createState(a.newConfig("S$slot", Difficulty.NORMAL, "peddler", emptyList()))))
        a.startTutorial()
        assertTrue((a.screen as Screen.Slots).pending!!.tutorial)
        assertNull(a.session)
        a.saves.delete(2)
        a.startTutorial()
        assertEquals(2, a.session!!.slot)
        assertEquals(Phase.AT_NODE, a.session!!.state.phase)
    }
}
