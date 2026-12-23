package com.saudinomad.towercontrol.engine

import kotlin.math.abs
import kotlin.math.min

/**
 * Classifies a drawn path (vector / runway landing / helipad landing / departure) and
 * grades it VALID (green), MARGINAL (amber) or INVALID (red) with a reason.
 * Runs on every new path point while the player draws, so it must stay cheap.
 */
internal class PathValidator(private val e: GameEngine) {

    fun evaluate(a: Aircraft, p: PathBuffer, out: PathVerdict) {
        out.clear()
        if (p.count < 2) {
            out.kind = if (a.role == Role.DEPARTURE && a.state != AcState.AIRBORNE) PathKind.DEPART else PathKind.VECTOR
            out.set(Verdict.VALID, PathReason.VECTOR)
            return
        }
        if (a.role == Role.DEPARTURE && (a.state == AcState.HOLDING || a.state == AcState.LINEUP)) {
            evaluateDeparture(a, p, out)
        } else {
            evaluateAirborne(a, p, out)
        }
        if (crossesNoFly(p)) out.worsen(Verdict.INVALID, PathReason.NO_FLY_ZONE)
    }

    private fun crossesNoFly(p: PathBuffer): Boolean {
        val zones = e.airport.noFly
        if (zones.isEmpty()) return false
        for (z in zones) {
            for (i in 1 until p.count) {
                if (Geo.segmentHitsCircle(p.xs[i - 1], p.ys[i - 1], p.xs[i], p.ys[i], z.x, z.y, z.r)) return true
            }
        }
        return false
    }

    private fun evaluateAirborne(a: Aircraft, p: PathBuffer, out: PathVerdict) {
        val lx = p.lastX
        val ly = p.lastY
        // Helipad landing?
        val pads = e.airport.helipads
        for (i in pads.indices) {
            if (Geo.dist2(lx, ly, pads[i].x, pads[i].y) <= Balance.HELIPAD_CAPTURE * Balance.HELIPAD_CAPTURE) {
                evaluatePad(a, p, i, out)
                return
            }
        }
        // Runway landing? Decided by where the path ends.
        val runways = e.airport.runways
        for (r in runways.indices) {
            if (inCapture(runways[r], lx, ly)) {
                evaluateRunway(a, p, r, out)
                return
            }
        }
        // Plain vector (or an airborne departure routed to its exit).
        if (a.role == Role.DEPARTURE && a.exitIndex >= 0) {
            val ex = e.airport.exits[a.exitIndex]
            if (Geo.dist2(lx, ly, ex.x, ex.y) <= Balance.EXIT_CAPTURE * Balance.EXIT_CAPTURE) {
                out.kind = PathKind.DEPART
                out.set(Verdict.VALID, PathReason.OK)
                return
            }
        }
        out.kind = PathKind.VECTOR
        out.set(Verdict.VALID, PathReason.VECTOR)
    }

    private fun localU(rw: RunwayDef, x: Double, y: Double) =
        (x - rw.ax) * Geo.dirX(rw.headingA) + (y - rw.ay) * Geo.dirY(rw.headingA)

    private fun localV(rw: RunwayDef, x: Double, y: Double) =
        (x - rw.ax) * Geo.dirX(rw.headingA + 90.0) + (y - rw.ay) * Geo.dirY(rw.headingA + 90.0)

    fun inCapture(rw: RunwayDef, x: Double, y: Double): Boolean {
        val u = localU(rw, x, y)
        if (u < -Balance.RUNWAY_CAPTURE_BEFORE || u > rw.length + Balance.RUNWAY_CAPTURE_BEFORE) return false
        return abs(localV(rw, x, y)) <= Balance.RUNWAY_CAPTURE_HALF_WIDTH
    }

    private fun evaluateRunway(a: Aircraft, p: PathBuffer, r: Int, out: PathVerdict) {
        val rw = e.airport.runways[r]
        out.kind = PathKind.LAND_RUNWAY
        out.runway = r
        // Entry = start of the final stretch of the path inside the capture area.
        var entry = p.count - 1
        while (entry > 0 && inCapture(rw, p.xs[entry - 1], p.ys[entry - 1])) entry--
        val approach = if (entry == 0) {
            a.heading
        } else {
            val s1 = p.cum[entry]
            p.chordHeading(s1 - Balance.APPROACH_CHORD, s1)
        }
        val diffA = Geo.absAngleDiff(approach, rw.headingA)
        val diffB = Geo.absAngleDiff(approach, rw.headingB)
        val end = if (diffA <= diffB) 0 else 1
        val diff = min(diffA, diffB)
        val h = rw.heading(end)
        out.end = end
        out.angleError = diff
        out.entryIndex = entry

        val uEntry = localU(rw, p.xs[entry], p.ys[entry])
        val along = if (end == 0) uEntry else rw.length - uEntry
        val uTouch = Geo.clamp(along, 0.0, rw.length * 0.3)
        out.touchX = rw.thresholdX(end) + Geo.dirX(h) * uTouch
        out.touchY = rw.thresholdY(end) + Geo.dirY(h) * uTouch
        val before = if (entry == 0) 0.0 else p.cum[entry - 1]
        val lastX = if (entry == 0) a.x else p.xs[entry - 1]
        val lastY = if (entry == 0) a.y else p.ys[entry - 1]
        out.eta = (before + Geo.dist(lastX, lastY, out.touchX, out.touchY)) / maxOf(1.0, a.speed)

        out.set(Verdict.VALID, PathReason.OK)
        // Class rules first: they are the most useful explanation.
        if (a.cls == AircraftClass.HELI) out.worsen(Verdict.INVALID, PathReason.HELI_NEEDS_PAD)
        if (a.spec.needsLongRunway && !rw.long) out.worsen(Verdict.INVALID, PathReason.NEEDS_LONG_RUNWAY)
        // Geometry.
        if (along > rw.length * Balance.RUNWAY_JOIN_FRACTION) out.worsen(Verdict.INVALID, PathReason.JOIN_AT_THRESHOLD)
        val tol = e.approachTolerance(a, r, end)
        if (diff > tol) {
            out.worsen(Verdict.INVALID, PathReason.WRONG_ANGLE)
        } else if (diff > tol - Balance.APPROACH_MARGINAL_BAND) {
            out.worsen(Verdict.MARGINAL, PathReason.MARGINAL_ANGLE)
        }
        // Wind.
        val tail = e.wind.tailwind(h)
        if (tail > Balance.TAILWIND_LIMIT) {
            if (a.cls == AircraftClass.HEAVY) {
                out.worsen(Verdict.INVALID, PathReason.TAILWIND_HEAVY)
            } else {
                out.worsen(Verdict.MARGINAL, PathReason.TAILWIND_LONG_ROLLOUT)
            }
        }
        if (e.wind.crosswind(h) > a.spec.crosswindLimit) out.worsen(Verdict.MARGINAL, PathReason.CROSSWIND)
        // Availability at the estimated time of arrival.
        if (e.closed[r] || closedAt(r, e.time + out.eta)) out.worsen(Verdict.INVALID, PathReason.RUNWAY_CLOSED)
        val occ = e.runwayBlockedFor(r)
        if (!e.closed[r] && occ > out.eta - 0.5) out.worsen(Verdict.INVALID, PathReason.RUNWAY_OCCUPIED)
        if (entry > 0 && p.cum[entry] >= 2 * Balance.APPROACH_CHORD) {
            val s1 = p.cum[entry]
            val h0 = p.chordHeading(s1 - 2 * Balance.APPROACH_CHORD, s1 - Balance.APPROACH_CHORD)
            val h1 = p.chordHeading(s1 - Balance.APPROACH_CHORD, s1)
            if (Geo.absAngleDiff(h0, h1) > Balance.SHORT_FINAL_TURN) out.worsen(Verdict.MARGINAL, PathReason.SHORT_FINAL)
        }
        if (sequenceTight(a, r, out.eta)) out.worsen(Verdict.MARGINAL, PathReason.SEQUENCE_TIGHT)
    }

    private fun closedAt(r: Int, t: Double): Boolean {
        for (c in e.stage.closures) if (c.runway == r && t >= c.fromSec - 0.5 && t <= c.toSec) return true
        return false
    }

    private fun sequenceTight(a: Aircraft, r: Int, eta: Double): Boolean {
        val cross = e.crossing[r]
        for (o in e.aircraft) {
            if (!o.active || o === a) continue
            val sameOrCrossing = o.targetRunway == r || cross.any { it == o.targetRunway }
            if (o.state == AcState.AIRBORNE && o.pathKind == PathKind.LAND_RUNWAY && sameOrCrossing) {
                val eo = e.etaToPathEnd(o)
                val need = (if (eo <= eta) o.spec.rollout else a.spec.rollout) + 0.6
                if (abs(eo - eta) < need) return true
            }
            if (o.state == AcState.LINEUP && (o.holdRunway == r || cross.any { it == o.holdRunway })) {
                if (eta < o.spec.takeoff + GameEngine.TAXI_IN + 3.0) return true
            }
        }
        return false
    }

    private fun evaluatePad(a: Aircraft, p: PathBuffer, pad: Int, out: PathVerdict) {
        out.kind = PathKind.LAND_PAD
        out.pad = pad
        out.eta = p.length / maxOf(1.0, a.speed)
        out.set(Verdict.VALID, PathReason.OK)
        if (a.cls != AircraftClass.HELI) {
            out.worsen(Verdict.INVALID, PathReason.PAD_FOR_HELI_ONLY)
            return
        }
        if (e.padOccupied[pad] > out.eta - 0.3) out.worsen(Verdict.INVALID, PathReason.PAD_OCCUPIED)
        for (o in e.aircraft) {
            if (!o.active || o === a || o.state != AcState.AIRBORNE || o.pathKind != PathKind.LAND_PAD || o.targetPad != pad) continue
            if (abs(e.etaToPathEnd(o) - out.eta) < Balance.PAD_OCCUPANCY + 0.5) out.worsen(Verdict.MARGINAL, PathReason.SEQUENCE_TIGHT)
        }
    }

    private fun evaluateDeparture(a: Aircraft, p: PathBuffer, out: PathVerdict) {
        out.kind = PathKind.DEPART
        val r = a.holdRunway
        val rw = e.airport.runways[r]
        val h = rw.heading(a.holdEnd)
        out.runway = r
        out.end = a.holdEnd
        out.set(Verdict.VALID, PathReason.OK)
        val len = p.length
        if (len < 40.0) {
            out.worsen(Verdict.INVALID, PathReason.DEPART_ALONG_RUNWAY)
        } else {
            val initial = p.chordHeading(0.0, min(110.0, len))
            if (Geo.absAngleDiff(initial, h) > Balance.DEPARTURE_ALIGN_TOLERANCE) out.worsen(Verdict.INVALID, PathReason.DEPART_ALONG_RUNWAY)
        }
        val ex = e.airport.exits[a.exitIndex]
        if (Geo.dist2(p.lastX, p.lastY, ex.x, ex.y) > Balance.EXIT_CAPTURE * Balance.EXIT_CAPTURE) {
            out.worsen(Verdict.INVALID, PathReason.DEPART_TO_EXIT)
        }
        if (e.closed[r]) out.worsen(Verdict.INVALID, PathReason.RUNWAY_CLOSED)
        if (a.cls == AircraftClass.HEAVY && e.wind.tailwind(h) > Balance.TAILWIND_LIMIT) out.worsen(Verdict.INVALID, PathReason.TAILWIND_HEAVY)
        if (e.runwayBlockedFor(r) > 0 || landingDueOn(r, a.spec.takeoff + GameEngine.TAXI_IN + 2.0)) {
            out.worsen(Verdict.MARGINAL, PathReason.DEPART_TRAFFIC_ON_FINAL)
        }
    }

    private fun landingDueOn(r: Int, within: Double): Boolean {
        val cross = e.crossing[r]
        for (o in e.aircraft) {
            if (!o.active || o.state != AcState.AIRBORNE || o.pathKind != PathKind.LAND_RUNWAY) continue
            if (o.targetRunway != r && cross.none { it == o.targetRunway }) continue
            if (e.etaToPathEnd(o) < within) return true
        }
        return false
    }
}
