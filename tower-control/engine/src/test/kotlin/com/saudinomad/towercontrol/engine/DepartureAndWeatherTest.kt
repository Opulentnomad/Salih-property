package com.saudinomad.towercontrol.engine

import com.saudinomad.towercontrol.engine.TestSupport.drain
import com.saudinomad.towercontrol.engine.TestSupport.line
import com.saudinomad.towercontrol.engine.TestSupport.runSeconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DepartureAndWeatherTest {
    private val v = PathVerdict()

    private fun departureRoute(a: Aircraft) = line(a.x, a.y, 500.0, 1000.0, 500.0, 500.0, 500.0, 40.0)

    @Test
    fun departureTakesOffAndLeavesViaItsExit() {
        val e = TestSupport.engine()
        val d = e.spawnForTest(AircraftClass.JET, 0.0, 0.0, 0.0, "Najm 610", role = Role.DEPARTURE)
        assertEquals(AcState.HOLDING, d.state)
        assertEquals(Verdict.VALID, e.assignPath(d.slot, departureRoute(d)))
        var rolled = false
        var departed = false
        repeat(40 * 60) {
            e.step()
            if (d.state == AcState.TAKEOFF_ROLL) rolled = true
            if (drain(e).any { it is GameEvent.Departed }) departed = true
        }
        assertTrue(rolled)
        assertTrue(departed)
        assertEquals(1, e.departures)
    }

    @Test
    fun departureMustGoAlongRunwayAndToItsExit() {
        val e = TestSupport.engine()
        val d = e.spawnForTest(AircraftClass.JET, 0.0, 0.0, 0.0, role = Role.DEPARTURE)
        e.evaluate(d.slot, line(d.x, d.y, d.x + 300, d.y + 200, 500.0, 40.0), v) // sideways first
        assertEquals(PathReason.DEPART_ALONG_RUNWAY, v.reason)
        e.evaluate(d.slot, line(d.x, d.y, 500.0, 900.0, 900.0, 900.0), v) // never reaches exit N
        assertEquals(PathReason.DEPART_TO_EXIT, v.reason)
        assertEquals(Verdict.INVALID, v.status)
    }

    @Test
    fun departureHoldsWhileLandingIsAboutToArrive() {
        val e = TestSupport.engine()
        val lander = e.spawnForTest(AircraftClass.JET, 500.0, 1180.0, 0.0, "Falcon 1")
        e.assignPath(lander.slot, line(500.0, 1180.0, 500.0, 1095.0)) // ~2 s out
        val d = e.spawnForTest(AircraftClass.JET, 0.0, 0.0, 0.0, "Najm 610", role = Role.DEPARTURE)
        e.evaluate(d.slot, departureRoute(d), v)
        assertEquals(Verdict.MARGINAL, v.status)
        assertEquals(PathReason.DEPART_TRAFFIC_ON_FINAL, v.reason)
        e.assignPath(d.slot, departureRoute(d))
        runSeconds(e, 1.0)
        assertEquals(AcState.LINEUP, d.state) // waits: landing due
        runSeconds(e, 6.0)
        assertTrue(d.state == AcState.TAKEOFF_ROLL || d.state == AcState.AIRBORNE)
        assertTrue(e.strikes.isEmpty())
    }

    @Test
    fun rollingDepartureBlocksLandingAndWarnsIt() {
        val e = TestSupport.engine()
        val d = e.spawnForTest(AircraftClass.HEAVY, 0.0, 0.0, 0.0, "Jamal 700", role = Role.DEPARTURE)
        e.assignPath(d.slot, departureRoute(d))
        runSeconds(e, 0.5)
        assertEquals(AcState.TAKEOFF_ROLL, d.state)
        assertTrue(e.runwayBlockedFor(0) > 0)
        val lander = e.spawnForTest(AircraftClass.LIGHT, 500.0, 1200.0, 0.0, "Sparrow 9")
        e.evaluate(lander.slot, line(500.0, 1200.0, 500.0, 1095.0), v)
        assertEquals(PathReason.RUNWAY_OCCUPIED, v.reason)
        // Force the conflict anyway (aircraft already committed before the roll).
        lander.path.clear()
        lander.path.addRaw(500.0, 1200.0)
        lander.path.addDrawn(500.0, 1095.0)
        lander.pathKind = PathKind.LAND_RUNWAY
        lander.targetRunway = 0
        lander.targetEnd = 0
        val events = ArrayList<GameEvent>()
        repeat(6 * 60) {
            e.step()
            e.drainEvents(events)
        }
        assertTrue(events.any { it is GameEvent.Warning && it.kind == WarningKind.RUNWAY })
        assertTrue(events.any { it is GameEvent.GoAround && it.callsign == "Sparrow 9" })
    }

    @Test
    fun impatientDepartureIsCancelledWithoutStrike() {
        val e = TestSupport.engine()
        val d = e.spawnForTest(AircraftClass.JET, 0.0, 0.0, 0.0, role = Role.DEPARTURE)
        d.fuel = 1.0
        val events = ArrayList<GameEvent>()
        repeat(5 * 60) {
            e.step()
            e.drainEvents(events)
        }
        assertTrue(events.any { it is GameEvent.Cancelled })
        assertTrue(e.strikes.isEmpty())
        assertEquals(1, e.cancelled)
    }

    @Test
    fun fogSpawnsTrafficInsideVisibility() {
        val stage = StageDef(
            "fog", "test", 1, 99, listOf(Phase(4, 3.0, 4)), classWeights = mapOf(AircraftClass.JET to 1),
            wind = Wind(0.0, 0.0), fog = listOf(FogKey(0.0, 450.0)), goal = 1, scoreTarget = 1,
        )
        val e = GameEngine(SessionConfig(GameMode.CAMPAIGN, TestSupport.airport, stage))
        runSeconds(e, 14.0)
        val spawned = e.aircraft.filter { it.active }
        assertTrue(spawned.isNotEmpty())
        for (a in spawned) {
            val d = Geo.dist(a.spawnX, a.spawnY, TestSupport.airport.centerX, TestSupport.airport.centerY)
            assertTrue("spawned at $d", d <= 450.0)
        }
        assertEquals(450.0, e.visibility, 1e-9)
    }

    @Test
    fun windShiftIsAnnouncedThenApplied() {
        val stage = StageDef(
            "w", "test", 1, 5, emptyList(), classWeights = mapOf(AircraftClass.JET to 1),
            wind = Wind(0.0, 8.0), windShifts = listOf(WindShift(20.0, Wind(180.0, 12.0))), goal = 1, scoreTarget = 1,
        )
        val e = GameEngine(SessionConfig(GameMode.CAMPAIGN, TestSupport.airport, stage)).also { it.autoComplete = false }
        val events = ArrayList<GameEvent>()
        repeat(21 * 60) {
            e.step()
            e.drainEvents(events)
        }
        val notice = events.indexOfFirst { it is GameEvent.WindShiftNotice }
        val applied = events.indexOfFirst { it is GameEvent.WindShifted }
        assertTrue(notice in 0 until applied)
        assertEquals(180.0, e.wind.fromDeg, 1e-9)
    }

    @Test
    fun crossingRunwaysBlockEachOther() {
        val e = GameEngine(SessionConfig(GameMode.CAMPAIGN, Campaign.RIYADH, Campaign.stages("riyadh")[0])).also { it.autoComplete = false }
        assertTrue(e.crossing[0].contains(1))
        assertTrue(e.crossing[1].contains(0))
    }
}
