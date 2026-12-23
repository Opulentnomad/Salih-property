package com.saudinomad.towercontrol.engine

import com.saudinomad.towercontrol.engine.TestSupport.line
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.tan

class ApproachValidationTest {
    private val v = PathVerdict()

    private fun approachAt(angleOff: Double, cls: AircraftClass = AircraftClass.JET, wind: Wind = Wind(0.0, 0.0)): PathVerdict {
        val e = TestSupport.engine(wind = wind)
        val dx = tan(angleOff * Geo.DEG) * 300.0
        val a = e.spawnForTest(cls, 500.0 - dx, 1400.0, angleOff)
        e.evaluate(a.slot, line(500.0 - dx, 1400.0, 500.0, 1100.0, 500.0, 1090.0), v)
        return v
    }

    @Test
    fun alignedApproachIsValid() {
        val r = approachAt(0.0)
        assertEquals(PathKind.LAND_RUNWAY, r.kind)
        assertEquals(Verdict.VALID, r.status)
        assertEquals(0, r.end)
    }

    @Test
    fun nearToleranceIsMarginal() {
        val r = approachAt(21.0)
        assertEquals(Verdict.MARGINAL, r.status)
        assertEquals(PathReason.MARGINAL_ANGLE, r.reason)
    }

    @Test
    fun beyondToleranceIsInvalid() {
        val r = approachAt(40.0)
        assertEquals(Verdict.INVALID, r.status)
        assertEquals(PathReason.WRONG_ANGLE, r.reason)
    }

    @Test
    fun oppositeEndIsChosenFromApproachDirection() {
        val e = TestSupport.engine()
        val a = e.spawnForTest(AircraftClass.JET, 500.0, 300.0, 180.0)
        e.evaluate(a.slot, line(500.0, 300.0, 500.0, 705.0), v)
        assertEquals(Verdict.VALID, v.status)
        assertEquals(1, v.end)
    }

    @Test
    fun crossingTheRunwayIsJustAVector() {
        val e = TestSupport.engine()
        val a = e.spawnForTest(AircraftClass.JET, 200.0, 900.0, 90.0)
        e.evaluate(a.slot, line(200.0, 900.0, 800.0, 900.0), v)
        assertEquals(PathKind.VECTOR, v.kind)
        assertEquals(Verdict.VALID, v.status)
    }

    @Test
    fun endingMidRunwayFromTheSideIsInvalid() {
        val e = TestSupport.engine()
        val a = e.spawnForTest(AircraftClass.JET, 200.0, 900.0, 90.0)
        e.evaluate(a.slot, line(200.0, 900.0, 500.0, 900.0), v)
        assertEquals(PathKind.LAND_RUNWAY, v.kind)
        assertEquals(Verdict.INVALID, v.status)
    }

    @Test
    fun heavyNeedsLongRunway() {
        val short = AirportDef("s", Backdrop.MADINAH, listOf(RunwayDef("18/36", 500.0, 900.0, 0.0, 300.0, long = false)))
        val e = TestSupport.engine(airport = short)
        val a = e.spawnForTest(AircraftClass.HEAVY, 500.0, 1400.0, 0.0)
        e.evaluate(a.slot, line(500.0, 1400.0, 500.0, 1045.0), v)
        assertEquals(PathReason.NEEDS_LONG_RUNWAY, v.reason)
        assertEquals(Verdict.INVALID, v.status)
    }

    @Test
    fun invalidReleaseKeepsPreviousPath() {
        val e = TestSupport.engine()
        val a = e.spawnForTest(AircraftClass.JET, 300.0, 1300.0, 90.0)
        e.assignPath(a.slot, line(300.0, 1300.0, 700.0, 1300.0))
        val before = a.path.lastX
        // Draw a perpendicular "landing" onto the middle of the runway: invalid.
        e.beginDraw(a.slot)
        for (i in 1..40) e.extendDraw(300.0 + i * 5.0, 1300.0 - i * 10.0)
        e.extendDraw(500.0, 900.0)
        assertEquals(Verdict.INVALID, e.commitDraw())
        assertEquals(before, a.path.lastX, 1e-9)
        assertEquals(PathKind.VECTOR, a.pathKind)
    }

    @Test
    fun tapWithoutDragChangesNothing() {
        val e = TestSupport.engine()
        val a = e.spawnForTest(AircraftClass.JET, 300.0, 1300.0, 90.0)
        e.beginDraw(a.slot)
        assertNull(e.commitDraw())
        assertEquals(PathKind.NONE, a.pathKind)
    }

    @Test
    fun helicopterMustUseHelipadAndPadIsForHelicopters() {
        val e = TestSupport.engine()
        val heli = e.spawnForTest(AircraftClass.HELI, 500.0, 1400.0, 0.0)
        e.evaluate(heli.slot, line(500.0, 1400.0, 500.0, 1095.0), v)
        assertEquals(PathReason.HELI_NEEDS_PAD, v.reason)
        e.evaluate(heli.slot, line(500.0, 1400.0, 800.0, 400.0), v)
        assertEquals(PathKind.LAND_PAD, v.kind)
        assertEquals(Verdict.VALID, v.status)
        val jet = e.spawnForTest(AircraftClass.JET, 800.0, 900.0, 0.0)
        e.evaluate(jet.slot, line(800.0, 900.0, 800.0, 400.0), v)
        assertEquals(PathReason.PAD_FOR_HELI_ONLY, v.reason)
    }

    @Test
    fun noFlyZoneInvalidatesPath() {
        val mountains = AirportDef(
            "m", Backdrop.TAIF, TestSupport.airport.runways, noFly = listOf(NoFlyZone(300.0, 500.0, 80.0)),
        )
        val e = TestSupport.engine(airport = mountains)
        val a = e.spawnForTest(AircraftClass.JET, 100.0, 500.0, 90.0)
        e.evaluate(a.slot, line(100.0, 500.0, 600.0, 500.0), v)
        assertEquals(PathReason.NO_FLY_ZONE, v.reason)
        assertEquals(Verdict.INVALID, v.status)
        e.evaluate(a.slot, line(100.0, 500.0, 300.0, 300.0, 600.0, 300.0), v)
        assertEquals(Verdict.VALID, v.status)
    }
}
