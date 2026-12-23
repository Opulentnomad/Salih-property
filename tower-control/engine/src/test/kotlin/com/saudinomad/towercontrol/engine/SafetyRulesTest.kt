package com.saudinomad.towercontrol.engine

import com.saudinomad.towercontrol.engine.TestSupport.drain
import com.saudinomad.towercontrol.engine.TestSupport.line
import com.saudinomad.towercontrol.engine.TestSupport.runSeconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SafetyRulesTest {

    /** Runs until the first strike; returns (first warning time, strike time). */
    private fun headOn(e: GameEngine): Pair<Double?, Double?> {
        var warnAt: Double? = null
        var strikeAt: Double? = null
        repeat(10 * Balance.TICK_HZ) {
            e.step()
            for (ev in drain(e)) {
                if (ev is GameEvent.Warning && ev.kind == WarningKind.SEPARATION && warnAt == null) warnAt = e.time
                if (ev is GameEvent.Strike && strikeAt == null) strikeAt = e.time
            }
        }
        return warnAt to strikeAt
    }

    @Test
    fun separationStrikeOnlyAfterWarningGrace() {
        val e = TestSupport.engine()
        e.spawnForTest(AircraftClass.JET, 500.0, 300.0, 180.0, "Falcon 1")
        e.spawnForTest(AircraftClass.JET, 500.0, 700.0, 0.0, "Nasr 2")
        val (warn, strike) = headOn(e)
        assertNotNull(warn)
        assertNotNull(strike)
        assertTrue("warned only ${strike!! - warn!!}s before strike", strike - warn >= Balance.GRACE_SECONDS - 1e-9)
        assertEquals(1, e.strikes.size)
        assertEquals(StrikeCause.SEPARATION, e.strikes[0].cause)
        assertEquals(1, e.diverted)
    }

    @Test
    fun fixingTheConflictDuringGraceAvoidsTheStrike() {
        val e = TestSupport.engine()
        val a = e.spawnForTest(AircraftClass.JET, 500.0, 300.0, 180.0, "Falcon 1")
        e.spawnForTest(AircraftClass.JET, 500.0, 700.0, 0.0, "Nasr 2")
        var fixed = false
        repeat(12 * Balance.TICK_HZ) {
            e.step()
            val warned = drain(e).any { it is GameEvent.Warning }
            if (warned && !fixed) {
                fixed = true
                e.assignPath(a.slot, line(a.x, a.y, a.x + 60, a.y + 30, 900.0, a.y + 80))
            }
        }
        assertTrue(fixed)
        assertTrue(e.strikes.isEmpty())
    }

    @Test
    fun fuelRunsOutWarnsThenStrikesAndDiverts() {
        val e = TestSupport.engine()
        val a = e.spawnForTest(AircraftClass.JET, 500.0, 1500.0, 0.0)
        a.fuel = a.fuelMax * 0.16
        var warnAt = -1.0
        var strikeAt = -1.0
        repeat(30 * Balance.TICK_HZ) {
            e.step()
            for (ev in drain(e)) {
                if (ev is GameEvent.Warning && ev.kind == WarningKind.FUEL && warnAt < 0) warnAt = e.time
                if (ev is GameEvent.Strike && strikeAt < 0) strikeAt = e.time
            }
        }
        assertTrue(warnAt > 0)
        assertEquals(StrikeCause.FUEL, e.strikes.single().cause)
        val emptyAt = a.fuelMax * 0.16
        assertEquals(emptyAt + Balance.GRACE_SECONDS, strikeAt, 0.05)
        assertEquals(1, e.diverted)
    }

    @Test
    fun reserveFuelUpgradeExtendsGrace() {
        val e = TestSupport.engine(upgrades = Upgrades(reserveFuel = 2))
        val a = e.spawnForTest(AircraftClass.JET, 500.0, 1500.0, 0.0)
        a.fuel = 2.0
        var strikeAt = -1.0
        repeat(20 * Balance.TICK_HZ) {
            e.step()
            if (strikeAt < 0 && drain(e).any { it is GameEvent.Strike }) strikeAt = e.time
        }
        assertEquals(2.0 + Balance.GRACE_SECONDS + 2 * Balance.UPG_RESERVE_GRACE_PER_LEVEL, strikeAt, 0.05)
    }

    @Test
    fun emergencyDrainsFasterAndIsCapped() {
        val e = TestSupport.engine()
        val a = e.spawnForTest(AircraftClass.JET, 500.0, 1500.0, 0.0, emergency = true)
        assertTrue(a.emergency)
        assertTrue(a.fuel <= a.fuelMax * Balance.EMERGENCY_FUEL_CAP + 1e-9)
        val before = a.fuel
        runSeconds(e, 2.0)
        assertEquals(before - 2.0 * Balance.EMERGENCY_FUEL_DRAIN, a.fuel, 0.05)
    }

    private fun setUpOccupiedRunway(secondStartY: Double): GameEngine {
        val e = TestSupport.engine()
        val first = e.spawnForTest(AircraftClass.JET, 500.0, 1150.0, 0.0, "Falcon 1")
        e.assignPath(first.slot, line(500.0, 1150.0, 500.0, 1095.0))
        val second = e.spawnForTest(AircraftClass.JET, 500.0, secondStartY, 0.0, "Nasr 2")
        e.assignPath(second.slot, line(500.0, secondStartY, 500.0, 1095.0))
        return e
    }

    @Test
    fun landingOnOccupiedRunwayAfterLongWarningIsAStrikeAndGoAround() {
        val e = setUpOccupiedRunway(1230.0)
        val events = ArrayList<GameEvent>()
        repeat(8 * Balance.TICK_HZ) {
            e.step()
            e.drainEvents(events)
        }
        assertEquals(StrikeCause.OCCUPIED_RUNWAY, e.strikes.single().cause)
        assertTrue(events.any { it is GameEvent.GoAround && it.callsign == "Nasr 2" })
        val warn = events.indexOfFirst { it is GameEvent.Warning && it.kind == WarningKind.RUNWAY }
        val strike = events.indexOfFirst { it is GameEvent.Strike }
        assertTrue(warn in 0 until strike)
    }

    @Test
    fun suddenOccupancyWithoutEnoughWarningIsGoAroundWithoutStrike() {
        val e = setUpOccupiedRunway(1185.0)
        val events = ArrayList<GameEvent>()
        repeat(8 * Balance.TICK_HZ) {
            e.step()
            e.drainEvents(events)
        }
        assertTrue(e.strikes.isEmpty())
        assertTrue(events.any { it is GameEvent.GoAround && it.callsign == "Nasr 2" })
    }

    @Test
    fun drawingOntoAnOccupiedRunwayIsRed() {
        val e = TestSupport.engine()
        val first = e.spawnForTest(AircraftClass.JET, 500.0, 1150.0, 0.0)
        e.assignPath(first.slot, line(500.0, 1150.0, 500.0, 1095.0))
        runSeconds(e, 1.6) // first is now rolling out
        val second = e.spawnForTest(AircraftClass.LIGHT, 500.0, 1160.0, 0.0)
        val v = PathVerdict()
        e.evaluate(second.slot, line(500.0, 1160.0, 500.0, 1095.0), v)
        assertEquals(PathReason.RUNWAY_OCCUPIED, v.reason)
        assertEquals(Verdict.INVALID, v.status)
    }

    @Test
    fun closedRunwayIsRedAndAnnounced() {
        val e = TestSupport.engine(closures = listOf(Closure(0, 12.0, 40.0)))
        val events = ArrayList<GameEvent>()
        val a = e.spawnForTest(AircraftClass.JET, 500.0, 1500.0, 0.0)
        repeat(13 * Balance.TICK_HZ) {
            e.step()
            e.drainEvents(events)
            if (a.y < 1300) a.y = 1500.0 // keep it out of the way
        }
        assertTrue(events.any { it is GameEvent.ClosureNotice })
        assertTrue(events.any { it is GameEvent.RunwayClosed })
        val v = PathVerdict()
        e.evaluate(a.slot, line(a.x, a.y, 500.0, 1095.0), v)
        assertEquals(PathReason.RUNWAY_CLOSED, v.reason)
    }

    @Test
    fun gameOverOnlyOnFourthStrike() {
        val e = TestSupport.engine()
        repeat(4) { i ->
            val a = e.spawnForTest(AircraftClass.LIGHT, 100.0 + i * 200, 1500.0, 0.0)
            a.fuel = 0.5
        }
        var strikesWhenOver = -1
        repeat(6 * Balance.TICK_HZ) {
            e.step()
            if (e.gameOver && strikesWhenOver < 0) strikesWhenOver = e.strikes.size
        }
        assertTrue(e.gameOver)
        assertEquals(Balance.MAX_STRIKES_TOLERATED + 1, strikesWhenOver)
    }

    @Test
    fun threeStrikesDoNotEndTheRun() {
        val e = TestSupport.engine()
        repeat(3) { i ->
            val a = e.spawnForTest(AircraftClass.LIGHT, 100.0 + i * 300, 1500.0, 0.0)
            a.fuel = 0.5
        }
        runSeconds(e, 6.0)
        assertEquals(3, e.strikes.size)
        assertFalse(e.gameOver)
    }
}
