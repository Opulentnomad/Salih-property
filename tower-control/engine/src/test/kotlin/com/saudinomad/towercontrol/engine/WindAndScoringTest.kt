package com.saudinomad.towercontrol.engine

import com.saudinomad.towercontrol.engine.TestSupport.line
import com.saudinomad.towercontrol.engine.TestSupport.runSeconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WindAndScoringTest {
    private val v = PathVerdict()

    @Test
    fun windComponents() {
        val w = Wind(0.0, 10.0) // from the north
        assertEquals(10.0, w.headwind(0.0), 1e-9)   // flying north into it
        assertEquals(10.0, w.tailwind(180.0), 1e-9) // flying south with it
        assertEquals(10.0, w.crosswind(90.0), 1e-9)
        assertEquals(0.0, w.tailwind(0.0), 1e-9)
    }

    @Test
    fun strongTailwindRefusedForHeavyMarginalForJet() {
        val e = TestSupport.engine(wind = Wind(180.0, 10.0)) // tailwind for landing heading 0
        val heavy = e.spawnForTest(AircraftClass.HEAVY, 500.0, 1450.0, 0.0)
        e.evaluate(heavy.slot, line(500.0, 1450.0, 500.0, 1095.0), v)
        assertEquals(Verdict.INVALID, v.status)
        assertEquals(PathReason.TAILWIND_HEAVY, v.reason)
        val jet = e.spawnForTest(AircraftClass.JET, 300.0, 1450.0, 0.0)
        e.evaluate(jet.slot, line(300.0, 1450.0, 500.0, 1300.0, 500.0, 1095.0), v)
        assertEquals(Verdict.MARGINAL, v.status)
        assertEquals(PathReason.TAILWIND_LONG_ROLLOUT, v.reason)
    }

    @Test
    fun tailwindLandingKeepsRunwayLonger() {
        fun rollout(wind: Wind): Double {
            val e = TestSupport.engine(wind = wind)
            val a = e.spawnForTest(AircraftClass.JET, 500.0, 1150.0, 0.0)
            e.assignPath(a.slot, line(500.0, 1150.0, 500.0, 1095.0))
            runSeconds(e, 1.5)
            assertEquals(AcState.ROLLOUT, a.state)
            return a.phaseDuration
        }
        val calm = rollout(Wind(0.0, 8.0))
        val tail = rollout(Wind(180.0, 8.0))
        assertEquals(Balance.spec(AircraftClass.JET).rollout, calm, 1e-9)
        assertEquals(calm * Balance.TAILWIND_ROLLOUT_FACTOR, tail, 1e-9)
    }

    @Test
    fun crosswindNarrowsApproachTolerance() {
        val calm = TestSupport.engine()
        val windy = TestSupport.engine(wind = Wind(90.0, 20.0))
        val a1 = calm.spawnForTest(AircraftClass.JET, 500.0, 1400.0, 0.0)
        val a2 = windy.spawnForTest(AircraftClass.JET, 500.0, 1400.0, 0.0)
        assertTrue(windy.approachTolerance(a2, 0, 0) < calm.approachTolerance(a1, 0, 0) - 5)
    }

    @Test
    fun lightingUpgradeOnlyHelpsInFogOrNight() {
        val day = TestSupport.engine(upgrades = Upgrades(lighting = 3))
        val a = day.spawnForTest(AircraftClass.JET, 500.0, 1400.0, 0.0)
        assertEquals(Balance.APPROACH_TOLERANCE, day.approachTolerance(a, 0, 0), 1e-9)
        val nightStage = StageDef(
            "n", "test", 1, 1, emptyList(), classWeights = mapOf(AircraftClass.JET to 1),
            wind = Wind(0.0, 0.0), night = true, goal = 1, scoreTarget = 1,
        )
        val night = GameEngine(SessionConfig(GameMode.CAMPAIGN, TestSupport.airport, nightStage, Upgrades(lighting = 3)))
        val b = night.spawnForTest(AircraftClass.JET, 500.0, 1400.0, 0.0)
        assertEquals(
            Balance.APPROACH_TOLERANCE + 3 * Balance.UPG_LIGHTING_TOLERANCE_PER_LEVEL,
            night.approachTolerance(b, 0, 0), 1e-9,
        )
    }

    @Test
    fun comboMultiplierGrowsAndStrikeResetsIt() {
        val e = TestSupport.engine()
        val pts = ArrayList<Int>()
        repeat(3) { i ->
            val a = e.spawnForTest(AircraftClass.JET, 500.0, 1160.0, 0.0, "Falcon ${i + 1}")
            e.assignPath(a.slot, line(500.0, 1160.0, 500.0, 1095.0))
            repeat(6 * Balance.TICK_HZ) {
                e.step()
                TestSupport.drain(e).filterIsInstance<GameEvent.Landed>().forEach { pts += it.points }
            }
        }
        assertEquals(listOf(100, 125, 150), pts)
        assertEquals(3, e.combo)
        val doomed = e.spawnForTest(AircraftClass.LIGHT, 200.0, 1500.0, 0.0)
        doomed.fuel = 0.1
        runSeconds(e, 3.0)
        assertEquals(0, e.combo)
        assertEquals(3, e.bestCombo)
    }

    @Test
    fun emergencyPriorityBonus() {
        val e = TestSupport.engine()
        val a = e.spawnForTest(AircraftClass.JET, 500.0, 1160.0, 0.0, emergency = true)
        e.assignPath(a.slot, line(500.0, 1160.0, 500.0, 1095.0))
        var bonus = -1
        repeat(4 * Balance.TICK_HZ) {
            e.step()
            TestSupport.drain(e).filterIsInstance<GameEvent.Landed>().forEach { bonus = it.priorityBonus }
        }
        assertEquals(Balance.PRIORITY_BONUS_FIRST, bonus)
    }

    @Test
    fun starsRequireCompletion() {
        val stage = StageDef(
            "s", "test", 1, 7, listOf(Phase(1, 1.0, 1)), classWeights = mapOf(AircraftClass.JET to 1),
            wind = Wind(0.0, 0.0), goal = 1, scoreTarget = 50,
        )
        val e = GameEngine(SessionConfig(GameMode.CAMPAIGN, TestSupport.airport, stage))
        val bot = AutoPilot(e)
        var guard = 0
        while (!e.complete && guard++ < 200 * 60) {
            e.step()
            bot.update()
        }
        val r = e.result()
        assertTrue(r.completed)
        assertEquals(0b111, r.starBits)
        assertEquals(3, r.stars)
    }
}
