package qafila

import qafila.content.Content
import qafila.core.Rng
import qafila.model.Difficulty
import qafila.model.Role
import qafila.sim.Action
import qafila.sim.CombatMove
import qafila.sim.Engine
import qafila.sim.NewRun
import qafila.sim.TutorialFlow
import qafila.state.GameState
import qafila.state.Phase
import qafila.state.RunConfig
import kotlin.test.*

class TutorialTest {
    /** The app always starts the lesson with this seed. */
    private fun lesson(seed: String = "TUTORIAL-1") =
        NewRun.create(RunConfig(Rng.hashString(seed), seed, Difficulty.EASY, "peddler", tutorial = true))
    private val steps get() = Content.db.tutorial
    private fun GameState.step(i: Int) = steps[TutorialFlow.current(steps, i, this)].id
    private fun ok(s: GameState, a: Action) = Engine.apply(s, a).let { assertTrue(it.ok, "$a: ${it.message?.en}") }

    @Test
    fun everyRoadTeachesAnEventThenAnEasyEncounter() {
        var paths = 0
        val firstRoads = lesson().let { it.map.routesFrom(it.caravan.node).map { r -> r.id } }
        for (r1 in firstRoads) for (choice in 0..2) for (i2 in 0..7) {
            val s = lesson()
            val guard = Engine.market(s)!!.crewForHire.first()
            assertEquals(Role.GUARD, Content.db.crewDef(guard).role)
            ok(s, Action.Hire(guard)); ok(s, Action.BuyCamel("baladi")); ok(s, Action.BuyWater(200))
            assertEquals("travel", s.step(steps.indexOfFirst { it.id == "travel" }))
            ok(s, Action.Travel(r1))
            assertEquals(Phase.EVENT, s.phase); assertEquals(TutorialFlow.EVENT, s.event!!.event)
            assertEquals("event", s.step(0), "lesson keeps up with a player who left early")
            ok(s, Action.Choose(choice)); ok(s, Action.Continue)
            assertEquals(Phase.AT_NODE, s.phase); assertEquals(1, s.stats.legs)
            val r2 = s.map.routesFrom(s.caravan.node).getOrNull(i2) ?: continue
            ok(s, Action.Travel(r2.id))
            assertEquals(Phase.ENCOUNTER, s.phase); assertEquals("intent", s.step(0))
            var rounds = 0
            while (!s.encounter!!.finished) { ok(s, Action.Combat(CombatMove.STRIKE, guard.takeIf { g -> qafila.sim.Combat.guards(s).any { it.id == g } })); assertTrue(++rounds < 25) }
            assertTrue(s.caravan.leaderHealth >= 25, "fighting it out must be safe")
            ok(s, Action.Continue)
            assertEquals(Phase.AT_NODE, s.phase); assertEquals(2, s.stats.legs); assertEquals("done", s.step(0))
            paths++
        }
        println("TUTORIAL paths=$paths steps=${steps.size}")
        assertTrue(paths > 0)
    }

    @Test
    fun lessonStartsWhereEverythingCanBePractised() {
        for (i in 1..40) {
            val s = lesson("T$i")
            assertTrue(Engine.services(s).containsAll(TutorialFlow.startServices), "T$i")
            val m = Engine.market(s)!!
            assertTrue(Engine.hireCost(s, m.crewForHire.first()) + Engine.camelPrice(s, "baladi") < s.caravan.gold / 2)
        }
    }

    @Test
    fun ordinarySeasonsNeverSeeTheLessonEvent() {
        val s = qafila.bot.playSeason(RunConfig(9, "N", Difficulty.NORMAL, "peddler"), qafila.bot.makeBot(qafila.bot.BotKind.GREEDY, 9))
        assertFalse(TutorialFlow.EVENT in s.seenEvents)
    }
}
