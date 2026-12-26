package com.saudinomad.towercontrol.engine

/**
 * A simple controller bot. Used by tests to check that stages are playable, by the
 * tutorial to suggest a "ghost" path, and by UI smoke tests. It is not meant to be good.
 */
class AutoPilot(private val engine: GameEngine, private val cadenceTicks: Int = 20) {
    private val scratch = PathBuffer()
    private val verdict = PathVerdict()
    private var lastTick = -1000L
    private val avoidUntil = DoubleArray(Balance.MAX_AIRCRAFT)
    private val holdFix = IntArray(Balance.MAX_AIRCRAFT) { -1 }
    private val order = ArrayList<Aircraft>(Balance.MAX_AIRCRAFT)
    private val fixes = arrayOf(
        doubleArrayOf(230.0, 330.0), doubleArrayOf(770.0, 330.0), doubleArrayOf(230.0, 1430.0),
        doubleArrayOf(770.0, 1430.0), doubleArrayOf(170.0, 880.0), doubleArrayOf(830.0, 880.0),
    )

    /** Call once per engine tick; plans three times a second. */
    fun update() {
        if (engine.tick - lastTick < cadenceTicks) return
        lastTick = engine.tick
        avoidConflicts()
        // Most urgent first: emergencies and low fuel get the runway.
        order.clear()
        for (a in engine.aircraft) if (a.active) order += a
        order.sortBy { if (it.emergency) -1.0 else it.fuelFraction }
        for (a in order) {
            if (a.state != AcState.AIRBORNE) holdFix[a.slot] = -1
            if (avoidUntil[a.slot] > engine.time) continue
            if (a.state == AcState.AIRBORNE && a.role == Role.ARRIVAL &&
                (a.pathKind == PathKind.NONE || a.pathKind == PathKind.VECTOR) && a.goAroundTimer <= 0
            ) {
                if (!planLanding(a, assign = true)) holdingPattern(a)
            } else if (a.state == AcState.HOLDING) {
                planDeparture(a)
            } else if (a.state == AcState.AIRBORNE && a.role == Role.DEPARTURE && a.pathKind == PathKind.NONE) {
                routeToExit(a)
            }
        }
    }

    private fun avoidConflicts() {
        val ac = engine.aircraft
        for (i in ac.indices) for (j in i + 1 until ac.size) {
            val a = ac[i]
            val b = ac[j]
            if (!a.active || !b.active || !a.airborne || !b.airborne) continue
            if (!engine.pairInCaution(i, j)) continue
            val y = chooseYielder(a, b)
            val other = if (y === a) b else a
            if (avoidUntil[y.slot] > engine.time) continue
            // Turn away from the other aircraft.
            val bearing = Geo.headingOf(other.x - y.x, other.y - y.y)
            val side = if (Geo.angleDiff(bearing, y.heading) >= 0) 1.0 else -1.0
            val h = y.heading + side * 80.0
            scratch.clear()
            scratch.addRaw(y.x, y.y)
            scratch.addDrawn(
                Geo.clamp(y.x + Geo.dirX(h) * 240, engine.minX + 60.0, engine.maxX - 60),
                Geo.clamp(y.y + Geo.dirY(h) * 240, engine.minY + 60.0, engine.maxY - 60),
            )
            engine.assignPath(y.slot, scratch)
            avoidUntil[y.slot] = engine.time + 3.5
            holdFix[y.slot] = -1
        }
    }

    private fun chooseYielder(a: Aircraft, b: Aircraft): Aircraft {
        val aLand = a.pathKind == PathKind.LAND_RUNWAY || a.pathKind == PathKind.LAND_PAD
        val bLand = b.pathKind == PathKind.LAND_RUNWAY || b.pathKind == PathKind.LAND_PAD
        return when {
            aLand && !bLand -> b
            bLand && !aLand -> a
            aLand && bLand -> if (engine.etaToPathEnd(a) > engine.etaToPathEnd(b)) a else b
            a.emergency != b.emergency -> if (a.emergency) b else a
            else -> if (a.id > b.id) a else b
        }
    }

    /** Builds (and optionally assigns) the best landing path for [a]. Result stays in [out]. */
    fun planLanding(a: Aircraft, assign: Boolean, out: PathBuffer = scratch): Boolean {
        val airport = engine.airport
        if (a.cls == AircraftClass.HELI) {
            for (p in airport.helipads.indices.sortedBy { Geo.dist2(a.x, a.y, airport.helipads[it].x, airport.helipads[it].y) }) {
                out.clear()
                out.addRaw(a.x, a.y)
                val pad = airport.helipads[p]
                out.addDrawn(pad.x, pad.y)
                engine.evaluate(a.slot, out, verdict)
                if (verdict.status == Verdict.VALID) {
                    if (assign) engine.assignPath(a.slot, out)
                    return true
                }
            }
            return false
        }
        // Candidate runway ends, most headwind first.
        val ends = ArrayList<Pair<Int, Int>>()
        for (r in airport.runways.indices) for (e in 0..1) ends += r to e
        ends.sortByDescending { (r, e) -> engine.wind.headwind(airport.runways[r].heading(e)) }
        for ((r, e) in ends) {
            for (variant in 0 until 5) {
                buildApproach(a, r, e, out, variant)
                engine.evaluate(a.slot, out, verdict)
                if (verdict.kind != PathKind.LAND_RUNWAY) continue
                if (acceptable(verdict) && !spacedOut(a, r, verdict.eta)) break
                // Detours only help when the geometry was the problem.
                if (!acceptable(verdict)) {
                    if (verdict.reason == PathReason.NO_FLY_ZONE || verdict.reason == PathReason.WRONG_ANGLE ||
                        verdict.reason == PathReason.JOIN_AT_THRESHOLD || verdict.reason == PathReason.SHORT_FINAL
                    ) continue else break
                }
                if (assign) engine.assignPath(a.slot, out)
                return true
            }
        }
        return false
    }

    /** Green, or amber only for weather (what a sensible player would accept). */
    private fun acceptable(v: PathVerdict) = v.status == Verdict.VALID ||
        (v.status == Verdict.MARGINAL && (v.reason == PathReason.CROSSWIND || v.reason == PathReason.TAILWIND_LONG_ROLLOUT))

    /** Extra spacing on top of the validator's rule, so the bot keeps a tidy sequence. */
    private fun spacedOut(a: Aircraft, r: Int, eta: Double): Boolean {
        for (o in engine.aircraft) {
            if (!o.active || o === a || o.state != AcState.AIRBORNE || o.pathKind != PathKind.LAND_RUNWAY) continue
            if (o.targetRunway != r && engine.crossing[r].none { it == o.targetRunway }) continue
            val margin = if (a.emergency || a.fuelFraction < 0.4) 1.0 else 3.0
            if (kotlin.math.abs(engine.etaToPathEnd(o) - eta) < maxOf(o.spec.rollout, a.spec.rollout) + margin) return false
        }
        return true
    }

    private fun buildApproach(a: Aircraft, r: Int, e: Int, out: PathBuffer, variant: Int = 0) {
        val rw = engine.airport.runways[r]
        val h = rw.heading(e)
        val tx = rw.thresholdX(e)
        val ty = rw.thresholdY(e)
        val d = 140.0 + a.spec.turnRadius * 1.6
        val fx = tx - Geo.dirX(h) * d
        val fy = ty - Geo.dirY(h) * d
        val f2x = tx - Geo.dirX(h) * (d + 120)
        val f2y = ty - Geo.dirY(h) * (d + 120)
        out.clear()
        out.addRaw(a.x, a.y)
        // If the aircraft is ahead of the far fix (or a detour is requested), swing out sideways first.
        val ahead = (a.x - tx) * Geo.dirX(h) + (a.y - ty) * Geo.dirY(h)
        if (ahead > -d || variant > 0) {
            var side = if ((a.x - tx) * Geo.dirX(h + 90) + (a.y - ty) * Geo.dirY(h + 90) >= 0) 1.0 else -1.0
            if (variant == 2 || variant == 4) side = -side
            val off = if (variant >= 3) 320.0 else 160.0
            val sx = Geo.clamp(f2x + Geo.dirX(h + 90) * side * off, engine.minX + 40.0, engine.maxX - 40)
            val sy = Geo.clamp(f2y + Geo.dirY(h + 90) * side * off, engine.minY + 40.0, engine.maxY - 40)
            out.addDrawn(sx, sy)
        }
        out.addDrawn(Geo.clamp(f2x, engine.minX + 20.0, engine.maxX - 20), Geo.clamp(f2y, engine.minY + 20.0, engine.maxY - 20))
        out.addDrawn(fx, fy)
        out.addDrawn(tx + Geo.dirX(h) * 12, ty + Geo.dirY(h) * 12)
    }

    private fun holdingPattern(a: Aircraft) {
        if ((a.pathKind == PathKind.VECTOR && holdFix[a.slot] >= 0) || !a.inside) return
        // Orbit a holding fix that no other aircraft is using.
        var best = -1
        var bestD = Double.MAX_VALUE
        for (f in fixes.indices) {
            if (holdFix.any { it == f }) continue
            val d = Geo.dist2(a.x, a.y, fixes[f][0], fixes[f][1])
            if (d < bestD) {
                bestD = d
                best = f
            }
        }
        if (best < 0) return
        holdFix[a.slot] = best
        val cx = fixes[best][0]
        val cy = fixes[best][1]
        scratch.clear()
        scratch.addRaw(a.x, a.y)
        val start = Geo.headingOf(a.x - cx, a.y - cy)
        for (lap in 0 until 3) for (i in 0..23) {
            val ang = start + i * 15.0
            scratch.addDrawn(cx + Geo.dirX(ang) * 105, cy + Geo.dirY(ang) * 105)
        }
        engine.assignPath(a.slot, scratch)
    }

    private fun planDeparture(a: Aircraft) {
        val rw = engine.airport.runways[a.holdRunway]
        val e = a.holdEnd
        val h = rw.heading(e)
        val tx = rw.thresholdX(e)
        val ty = rw.thresholdY(e)
        scratch.clear()
        scratch.addRaw(a.x, a.y)
        scratch.addDrawn(tx + Geo.dirX(h) * 60, ty + Geo.dirY(h) * 60)
        scratch.addDrawn(tx + Geo.dirX(h) * (rw.length + 140), ty + Geo.dirY(h) * (rw.length + 140))
        val ex = engine.exits[a.exitIndex]
        scratch.addDrawn(ex.x, ex.y)
        engine.evaluate(a.slot, scratch, verdict)
        if (verdict.status == Verdict.VALID) engine.assignPath(a.slot, scratch)
    }

    private fun routeToExit(a: Aircraft) {
        val ex = engine.exits[a.exitIndex]
        scratch.clear()
        scratch.addRaw(a.x, a.y)
        scratch.addDrawn(ex.x, ex.y)
        engine.assignPath(a.slot, scratch)
    }
}
