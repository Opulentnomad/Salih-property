package com.saudinomad.towercontrol.engine

import com.saudinomad.towercontrol.engine.TestSupport.line
import com.saudinomad.towercontrol.engine.TestSupport.runSeconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PathFollowingTest {

    @Test
    fun jetFollowsStraightApproachAndLands() {
        val e = TestSupport.engine()
        val a = e.spawnForTest(AircraftClass.JET, 500.0, 1400.0, 0.0)
        assertEquals(Verdict.VALID, e.assignPath(a.slot, line(500.0, 1400.0, 500.0, 1095.0)))
        assertEquals(PathKind.LAND_RUNWAY, a.pathKind)
        runSeconds(e, 10.0)
        assertEquals(1, e.landings)
        assertTrue(e.drainedLanding())
    }

    private fun GameEngine.drainedLanding() = TestSupport.drain(this).any { it is GameEvent.Landed }

    @Test
    fun turnRateNeverExceedsClassTurnRadius() {
        for (cls in listOf(AircraftClass.JET, AircraftClass.LIGHT, AircraftClass.HEAVY)) {
            val e = TestSupport.engine()
            val a = e.spawnForTest(cls, 200.0, 800.0, 90.0)
            // Hard 90-degree corner: east, then north.
            e.assignPath(a.slot, line(200.0, 800.0, 450.0, 800.0, 450.0, 200.0))
            val maxRate = a.speed / a.spec.turnRadius / Geo.DEG // deg/s
            var prev = a.heading
            var maxStep = 0.0
            runSeconds(e, 9.0) {
                maxStep = maxOf(maxStep, Geo.absAngleDiff(prev, a.heading))
                prev = a.heading
            }
            assertTrue("$cls turned ${maxStep * 60} deg/s > $maxRate", maxStep <= maxRate * Balance.DT + 1e-9)
            // After the corner it settles onto the northbound leg.
            assertTrue("$cls ended at x=${a.x}", abs(a.x - 450.0) < 25.0)
        }
    }

    @Test
    fun widerTurnRadiusMeansWiderOvershoot() {
        fun overshoot(cls: AircraftClass): Double {
            val e = TestSupport.engine()
            val a = e.spawnForTest(cls, 200.0, 800.0, 90.0)
            e.assignPath(a.slot, line(200.0, 800.0, 450.0, 800.0, 450.0, 200.0))
            var maxX = 0.0
            runSeconds(e, 12.0) { maxX = maxOf(maxX, a.x) }
            return maxX - 450.0
        }
        val light = overshoot(AircraftClass.LIGHT)
        val heavy = overshoot(AircraftClass.HEAVY)
        assertTrue("light $light heavy $heavy", heavy > light)
    }

    @Test
    fun helicopterTurnsAlmostInPlace() {
        val e = TestSupport.engine()
        val a = e.spawnForTest(AircraftClass.HELI, 300.0, 300.0, 90.0)
        e.assignPath(a.slot, line(300.0, 300.0, 280.0, 300.0, 280.0, 600.0)) // reverse then south
        var maxX = 0.0
        runSeconds(e, 4.0) { maxX = maxOf(maxX, a.x) }
        assertTrue("heli wandered to x=$maxX", maxX < 320.0)
    }

    @Test
    fun aircraftWithoutPathTurnsBackAtFieldEdge() {
        val e = TestSupport.engine()
        val a = e.spawnForTest(AircraftClass.JET, 500.0, 200.0, 0.0)
        runSeconds(e, 20.0)
        assertTrue(a.y > -10 && a.x in -10.0..1010.0)
    }

    @Test
    fun redrawingReplacesOldPath() {
        val e = TestSupport.engine()
        val a = e.spawnForTest(AircraftClass.JET, 300.0, 300.0, 90.0)
        e.assignPath(a.slot, line(300.0, 300.0, 700.0, 300.0))
        e.assignPath(a.slot, line(300.0, 300.0, 300.0, 700.0))
        assertEquals(700.0, a.path.lastY, 1e-6)
        assertEquals(300.0, a.path.lastX, 1e-6)
    }
}
