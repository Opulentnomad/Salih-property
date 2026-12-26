package com.saudinomad.towercontrol.engine

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Deterministic air-traffic simulation. Advance it with [step] at a fixed 60 Hz;
 * feed player input with [pick] / [beginDraw] / [extendDraw] / [commitDraw] between steps.
 * Same seed + same inputs at the same ticks = same traffic and same outcome.
 *
 * The engine allocates nothing per tick in steady state (events excepted, which are rare).
 */
class GameEngine(val config: SessionConfig) {
    val airport: AirportDef = config.airport
    val stage: StageDef = config.stage
    val upgrades: Upgrades = config.upgrades
    val traffic: TrafficSource =
        if (config.mode == GameMode.ENDLESS) EndlessTraffic(stage, airport) else PlannedTraffic(stage, airport)

    private val rng = Rng(stage.seed xor 0x7F4A7C15L)

    val aircraft = Array(Balance.MAX_AIRCRAFT) { Aircraft(it) }
    private val pairTimer = DoubleArray(Balance.MAX_AIRCRAFT * Balance.MAX_AIRCRAFT)
    private val pairCaution = BooleanArray(Balance.MAX_AIRCRAFT * Balance.MAX_AIRCRAFT)

    // --- Time --------------------------------------------------------------------------
    var tick = 0L
        private set
    val time: Double get() = tick * Balance.DT

    // --- Weather and runways -----------------------------------------------------------
    var wind: Wind = stage.wind
        private set
    private var windIndex = 0
    private var windNoticeIndex = 0
    /** Upcoming wind (after a notice) for the HUD, or null. */
    var pendingWind: Wind? = null
        private set
    val runwayCount = airport.runways.size
    val closed = BooleanArray(runwayCount)
    private val closureNoticed = BooleanArray(stage.closures.size)
    private val closureStarted = BooleanArray(stage.closures.size)
    private val closureEnded = BooleanArray(stage.closures.size)
    /** Remaining occupancy (seconds) of each runway by rollouts / takeoffs on it. */
    val runwayOccupied = DoubleArray(runwayCount)
    val padOccupied = DoubleArray(airport.helipads.size)
    /** crossing[r] = runways whose surface intersects runway r. */
    val crossing: Array<IntArray> = Array(runwayCount) { r ->
        val a = airport.runways[r]
        (0 until runwayCount).filter { o ->
            o != r && airport.runways[o].let { b -> Geo.segmentsIntersect(a.ax, a.ay, a.bx, a.by, b.ax, b.ay, b.bx, b.by) }
        }.toIntArray()
    }
    /** Hold-short point side for each runway end (+1 right of heading, -1 left). */
    private val holdSide: Array<IntArray> = Array(runwayCount) { r -> IntArray(2) { e -> chooseHoldSide(r, e) } }

    var visibility: Double = Double.MAX_VALUE
        private set

    // --- Score -------------------------------------------------------------------------
    var score = 0
        private set
    var combo = 0
        private set
    var bestCombo = 0
        private set
    var landings = 0
        private set
    var departures = 0
        private set
    val movements get() = landings + departures
    var landingPoints = 0
        private set
    var departurePoints = 0
        private set
    var comboBonus = 0
        private set
    var priorityBonus = 0
        private set
    var diverted = 0
        private set
    var cancelled = 0
        private set
    val strikes = ArrayList<StrikeRecord>()
    var gameOver = false
        private set
    var complete = false
        private set
    private var nextId = 1
    private var spawnRetryAt = 0.0

    // --- Tutorial ----------------------------------------------------------------------
    /** 0 land the first aircraft, 1 wind, 2 separation, 3 fuel, 4 done. -1 when not a tutorial. */
    var tutorialStep = if (stage.tutorial) 0 else -1
        private set
    private var tutorialStepAt = 0.0

    // --- Events ------------------------------------------------------------------------
    private val events = ArrayList<GameEvent>()

    /** Moves pending events into [out] (the caller reuses its list). */
    fun drainEvents(out: MutableList<GameEvent>) {
        out.addAll(events)
        events.clear()
    }

    // --- Drawing -----------------------------------------------------------------------
    val drawPath = PathBuffer()
    var drawingSlot = -1
        private set
    val verdict = PathVerdict()
    private val validator = PathValidator(this)

    // ====================================================================================
    // Simulation
    // ====================================================================================

    fun step() {
        if (gameOver || complete) return
        tick++
        val dt = Balance.DT
        updateSchedule()
        updateSpawning()
        for (a in aircraft) {
            if (!a.active) continue
            a.px = a.x
            a.py = a.y
            a.ph = a.heading
            updateAircraft(a, dt)
        }
        updateOccupancy()
        updateRunwayWarnings(dt)
        updateSeparation(dt)
        updateQueues(dt)
        updateTutorial()
        checkCompletion()
    }

    private fun updateSchedule() {
        val t = time
        // Wind shifts (announced in advance).
        val shifts = stage.windShifts
        while (windNoticeIndex < shifts.size && t >= shifts[windNoticeIndex].atSec - Balance.WIND_SHIFT_NOTICE) {
            val s = shifts[windNoticeIndex]
            pendingWind = s.wind
            events += GameEvent.WindShiftNotice(s.wind, Balance.WIND_SHIFT_NOTICE.toInt())
            windNoticeIndex++
        }
        while (windIndex < shifts.size && t >= shifts[windIndex].atSec) {
            wind = shifts[windIndex].wind
            pendingWind = null
            events += GameEvent.WindShifted(wind)
            windIndex++
        }
        // Runway closures.
        for (i in stage.closures.indices) {
            val c = stage.closures[i]
            val name = airport.runways[c.runway].id
            if (!closureNoticed[i] && t >= c.fromSec - Balance.CLOSURE_NOTICE) {
                closureNoticed[i] = true
                events += GameEvent.ClosureNotice(name, Balance.CLOSURE_NOTICE.toInt())
            }
            if (!closureStarted[i] && t >= c.fromSec) {
                closureStarted[i] = true
                closed[c.runway] = true
                events += GameEvent.RunwayClosed(name)
            }
            if (!closureEnded[i] && t >= c.toSec) {
                closureEnded[i] = true
                closed[c.runway] = false
                events += GameEvent.RunwayReopened(name)
            }
        }
        // Fog.
        val fog = stage.fog
        visibility = if (fog.isEmpty()) {
            Double.MAX_VALUE
        } else if (t <= fog.first().atSec) {
            fog.first().radius
        } else if (t >= fog.last().atSec) {
            fog.last().radius
        } else {
            var v = fog.last().radius
            for (i in 0 until fog.size - 1) {
                val k0 = fog[i]
                val k1 = fog[i + 1]
                if (t >= k0.atSec && t <= k1.atSec) {
                    val f = (t - k0.atSec) / (k1.atSec - k0.atSec)
                    v = k0.radius + (k1.radius - k0.radius) * f
                    break
                }
            }
            v
        }
    }

    val activeCount: Int
        get() {
            var n = 0
            for (a in aircraft) if (a.active && a.state != AcState.DIVERTING && a.state != AcState.FINISHED) n++
            return n
        }

    /** Seconds the traffic plan was held back (tutorial pauses), so spawns don't burst afterwards. */
    private var holdOffset = 0.0

    private fun updateSpawning() {
        // Tutorial: one aircraft until it lands, then a pause while the wind hint shows.
        if ((tutorialStep == 0 && nextId > 1) || tutorialStep == 1) {
            holdOffset += Balance.DT
            return
        }
        val item = traffic.peek() ?: return
        val due = item.time + holdOffset
        if (activeCount >= item.maxActive) {
            incomingItem = null
            return
        }
        if (item.role == Role.DEPARTURE && airport.exits.isNotEmpty()) {
            if (time < due || time < spawnRetryAt) return
            if (spawn(item)) traffic.pop() else spawnRetryAt = time + 0.7
            return
        }
        // Arrivals are announced at their entry point before they appear, so nothing pops up unseen.
        if (time < due - Balance.INCOMING_NOTICE) return
        if (incomingItem !== item) {
            incomingItem = item
            incomingSince = time
            incomingFails = 0
            incomingU = item.edgeU
            for (attempt in 0 until 6) {
                val u = (item.edgeU + attempt * 0.173) % 1.0
                entryPoint(u)
                if (spawnIsSafe(tmpX, tmpY, tmpHeading, Balance.spec(item.cls))) {
                    incomingU = u
                    break
                }
            }
        }
        entryPoint(incomingU)
        incomingX = tmpX
        incomingY = tmpY
        if (time < due || time - incomingSince < Balance.INCOMING_NOTICE || time < spawnRetryAt) return
        if (spawn(item)) {
            traffic.pop()
            incomingItem = null
        } else {
            spawnRetryAt = time + 0.4
            // Entry stays blocked: announce another entry point instead.
            if (++incomingFails >= 5) incomingItem = null
        }
    }

    private var incomingItem: SpawnItem? = null
    private var incomingSince = 0.0
    private var incomingFails = 0
    private var incomingU = 0.0
    var incomingX = 0.0
        private set
    var incomingY = 0.0
        private set
    /** Class of the arrival about to enter at (incomingX, incomingY), or null. */
    val incomingClass: AircraftClass? get() = incomingItem?.cls

    private fun freeSlot(): Aircraft? = aircraft.firstOrNull { !it.active }

    private fun spawn(item: SpawnItem): Boolean {
        val a = freeSlot() ?: return false
        return if (item.role == Role.DEPARTURE) spawnDeparture(a, item) else spawnArrival(a, item)
    }

    private fun initCommon(a: Aircraft, item: SpawnItem) {
        a.reset()
        a.active = true
        a.id = nextId++
        a.callsign = item.callsign
        a.cls = item.cls
        a.role = item.role
        a.spec = Balance.spec(item.cls)
        a.fuelMax = a.spec.fuel * stage.fuelFactor * Balance.FUEL_SCALE * sizeFactor
        a.fuel = a.fuelMax
        a.spawnTime = time
        a.speed = a.spec.speed * stage.speedFactor
        if (item.emergencyDelay == 0.0) {
            declareEmergency(a)
        } else if (item.emergencyDelay > 0) {
            a.emergencyDeclareAt = time + item.emergencyDelay
        }
    }

    private fun spawnArrival(a: Aircraft, item: SpawnItem): Boolean {
        entryPoint(incomingU)
        val sx = tmpX
        val sy = tmpY
        val heading = tmpHeading
        if (!spawnIsSafe(sx, sy, heading, Balance.spec(item.cls))) return false
        a.x = sx; a.y = sy; a.heading = heading // before initCommon: an emergency on entry needs it
        initCommon(a, item)
        a.px = sx; a.py = sy; a.ph = heading
        a.spawnX = sx; a.spawnY = sy
        a.state = AcState.AIRBORNE
        a.inside = visibility < Double.MAX_VALUE
        events += GameEvent.Spawned(a.callsign, a.role, a.emergency)
        return true
    }

    private var tmpHeading = 0.0

    // --- Field bounds -------------------------------------------------------------------
    /** Playable area. The airport layout is fixed; the sky around it grows to fill the screen. */
    var minX = 0.0
        private set
    var minY = 0.0
        private set
    var maxX = Balance.FIELD_W
        private set
    var maxY = Balance.FIELD_H
        private set
    /** Longer flights on a bigger field get proportionally more fuel, so every screen is as fair. */
    private var sizeFactor = 1.0
    /** Exit points, moved out to the current field edge. */
    var exits: List<ExitFix> = airport.exits
        private set

    /**
     * Sets the playable area (never smaller than the base field). Safe during play, e.g. when a
     * foldable is opened: traffic, routes and fuel are adapted. Returns true if anything changed.
     */
    fun setBounds(left: Double, top: Double, right: Double, bottom: Double): Boolean {
        val l = min(0.0, left)
        val t = min(0.0, top)
        val r = max(Balance.FIELD_W, right)
        val b = max(Balance.FIELD_H, bottom)
        if (Geo.dist2(l, t, minX, minY) < 0.01 && Geo.dist2(r, b, maxX, maxY) < 0.01) return false
        minX = l; minY = t; maxX = r; maxY = b
        val factor = ((r - l) + (b - t)) / (Balance.FIELD_W + Balance.FIELD_H)
        val change = factor / sizeFactor
        sizeFactor = factor
        exits = airport.exits.map { ex ->
            ExitFix(
                ex.label,
                if (ex.x < 100) l + ex.x else if (ex.x > Balance.FIELD_W - 100) r - (Balance.FIELD_W - ex.x) else ex.x,
                if (ex.y < 100) t + ex.y else if (ex.y > Balance.FIELD_H - 100) b - (Balance.FIELD_H - ex.y) else ex.y,
            )
        }
        cancelDraw()
        incomingItem = null
        for (a in aircraft) {
            if (!a.active) continue
            if (a.state == AcState.AIRBORNE) {
                a.fuel *= change
                a.fuelMax *= change
                if (a.inside) {
                    a.x = Geo.clamp(a.x, l + 30, r - 30)
                    a.y = Geo.clamp(a.y, t + 30, b - 30)
                    a.px = a.x
                    a.py = a.y
                }
            }
            if (a.path.count > 0) refitPath(a)
        }
        return true
    }

    /** Pulls a route back inside the field and leads departures on to their moved exit. */
    private fun refitPath(a: Aircraft) {
        drawPath.clear()
        for (i in 0 until a.path.count) {
            drawPath.addRaw(Geo.clamp(a.path.xs[i], minX + 8, maxX - 8), Geo.clamp(a.path.ys[i], minY + 8, maxY - 8))
        }
        if (a.pathKind == PathKind.DEPART && a.exitIndex >= 0) drawPath.addDrawn(exits[a.exitIndex].x, exits[a.exitIndex].y)
        a.path.copyFrom(drawPath)
        drawPath.clear()
    }

    /** Writes the entry position and heading for edge parameter [u] into tmpX/tmpY/tmpHeading. */
    private fun entryPoint(u: Double) {
        val w = maxX - minX
        val h = maxY - minY
        if (visibility < Double.MAX_VALUE) {
            // In fog, traffic pops up at the edge of radar visibility: later and closer.
            val ang = u * 360.0
            val r = visibility * 0.92
            tmpX = Geo.clamp(airport.centerX + Geo.dirX(ang) * r, minX + 40.0, maxX - 40.0)
            tmpY = Geo.clamp(airport.centerY + Geo.dirY(ang) * r, minY + 40.0, maxY - 40.0)
        } else {
            val m = 110.0
            val top = w - 2 * m
            val side = h - 2 * m
            var s = u * (2 * top + 2 * side)
            if (s < top) {
                tmpX = minX + m + s; tmpY = minY - Balance.SPAWN_OUTSIDE
            } else {
                s -= top
                if (s < side) {
                    tmpX = maxX + Balance.SPAWN_OUTSIDE; tmpY = minY + m + s
                } else {
                    s -= side
                    if (s < top) {
                        tmpX = maxX - m - s; tmpY = maxY + Balance.SPAWN_OUTSIDE
                    } else {
                        s -= top
                        tmpX = minX - Balance.SPAWN_OUTSIDE; tmpY = maxY - m - s
                    }
                }
            }
        }
        // Aim roughly at the airport, with some spread.
        val hx = airport.centerX + (u * 977.0 % 1.0 - 0.5) * 360.0
        val hy = airport.centerY + (u * 613.0 % 1.0 - 0.5) * 460.0
        tmpHeading = Geo.headingOf(hx - tmpX, hy - tmpY)
    }

    private fun spawnIsSafe(x: Double, y: Double, heading: Double, spec: ClassSpec): Boolean {
        val speed = spec.speed * stage.speedFactor
        val vx = Geo.dirX(heading) * speed
        val vy = Geo.dirY(heading) * speed
        for (o in aircraft) {
            if (!o.active || o.state != AcState.AIRBORNE) continue
            val sep = Balance.separation(spec, o.spec)
            val dx = o.x - x
            val dy = o.y - y
            if (dx * dx + dy * dy < 240.0 * 240.0) return false
            val rvx = Geo.dirX(o.heading) * o.speed - vx
            val rvy = Geo.dirY(o.heading) * o.speed - vy
            val rv2 = rvx * rvx + rvy * rvy
            val tc = if (rv2 < 1e-6) 0.0 else Geo.clamp(-(dx * rvx + dy * rvy) / rv2, 0.0, 6.0)
            val cx = dx + rvx * tc
            val cy = dy + rvy * tc
            if (cx * cx + cy * cy < (sep + 50) * (sep + 50)) return false
        }
        return true
    }

    /** Runway end used for takeoff: the one most into the wind that the class may use. */
    fun activeEnd(cls: AircraftClass): Pair<Int, Int>? {
        var best: Pair<Int, Int>? = null
        var bestHead = -1e9
        for (r in 0 until runwayCount) {
            val rw = airport.runways[r]
            if (closed[r]) continue
            if (Balance.spec(cls).needsLongRunway && !rw.long) continue
            for (e in 0..1) {
                val hw = wind.headwind(rw.heading(e)) - waitingAt(r, e) * 4.0
                if (hw > bestHead) {
                    bestHead = hw
                    best = r to e
                }
            }
        }
        return best
    }

    private fun waitingAt(r: Int, e: Int): Int {
        var n = 0
        for (o in aircraft) {
            if (o.active && (o.state == AcState.HOLDING || o.state == AcState.LINEUP) && o.holdRunway == r && o.holdEnd == e) n++
        }
        return n
    }

    private fun spawnDeparture(a: Aircraft, item: SpawnItem): Boolean {
        if (airport.exits.isEmpty()) return spawnArrival(a, item)
        val (r, e) = activeEnd(item.cls) ?: return false
        if (waitingAt(r, e) >= Balance.MAX_WAITING_PER_RUNWAY_END) return false
        initCommon(a, item)
        a.state = AcState.HOLDING
        a.holdRunway = r
        a.holdEnd = e
        a.queueIndex = waitingAt(r, e) - 1 // already counted itself
        a.exitIndex = (item.exitU * airport.exits.size).toInt().coerceIn(0, airport.exits.size - 1)
        a.fuelMax = Balance.DEPARTURE_PATIENCE
        a.fuel = a.fuelMax
        a.speed = 0.0
        holdPoint(a)
        a.x = tmpX; a.y = tmpY
        a.heading = airport.runways[r].heading(e)
        a.px = a.x; a.py = a.y; a.ph = a.heading
        a.inside = true
        events += GameEvent.Spawned(a.callsign, a.role, false)
        return true
    }

    private var tmpX = 0.0
    private var tmpY = 0.0

    /** Writes the hold-short position of [a] (by queue index) into tmpX/tmpY. */
    private fun holdPoint(a: Aircraft) {
        val rw = airport.runways[a.holdRunway]
        val e = a.holdEnd
        val h = rw.heading(e)
        val side = holdSide[a.holdRunway][e]
        val rx = Geo.dirX(h + 90.0) * side
        val ry = Geo.dirY(h + 90.0) * side
        val back = 6.0 + a.queueIndex * 40.0
        tmpX = rw.thresholdX(e) + rx * 46.0 - Geo.dirX(h) * back
        tmpY = rw.thresholdY(e) + ry * 46.0 - Geo.dirY(h) * back
    }

    private fun chooseHoldSide(r: Int, e: Int): Int {
        val rw = airport.runways[r]
        val h = rw.heading(e)
        var best = 1
        var bestD = -1.0
        for (side in intArrayOf(1, -1)) {
            val x = rw.thresholdX(e) + Geo.dirX(h + 90.0) * side * 46.0
            val y = rw.thresholdY(e) + Geo.dirY(h + 90.0) * side * 46.0
            var d = 1e9
            for (o in airport.runways) {
                if (o === rw) continue
                d = min(d, sqrt(Geo.pointSegmentDist2(x, y, o.ax, o.ay, o.bx, o.by)))
            }
            for (p in airport.helipads) d = min(d, Geo.dist(x, y, p.x, p.y))
            // Prefer the side away from the field edge.
            d = min(d, min(min(x, Balance.FIELD_W - x), min(y, Balance.FIELD_H - y)) * 2)
            if (d > bestD) {
                bestD = d
                best = side
            }
        }
        return best
    }

    /** Rough flying distance from [a] to touchdown at the best end it may use now (longest if unsure). */
    private fun routeEstimate(a: Aircraft): Double {
        if (a.cls == AircraftClass.HELI) {
            var best = Double.MAX_VALUE
            for (p in airport.helipads) best = min(best, Geo.dist(a.x, a.y, p.x, p.y))
            return if (best == Double.MAX_VALUE) Balance.FIELD_H else best
        }
        var best = Double.MAX_VALUE
        for (r in 0 until runwayCount) {
            val rw = airport.runways[r]
            if (closed[r] || (a.spec.needsLongRunway && !rw.long)) continue
            for (e in 0..1) {
                val h = rw.heading(e)
                if (wind.tailwind(h) > Balance.TAILWIND_LIMIT) continue
                val final = 140.0 + a.spec.turnRadius * 1.6 + 120.0
                val fx = rw.thresholdX(e) - Geo.dirX(h) * final
                val fy = rw.thresholdY(e) - Geo.dirY(h) * final
                // Coming from the far side means going around the runway first.
                val ahead = (a.x - fx) * Geo.dirX(h) + (a.y - fy) * Geo.dirY(h)
                // Mountains can force a longer way in.
                val mountains = if (airport.noFly.isEmpty()) 0.0 else 400.0
                val detour = mountains + if (ahead > 0) 260.0 + a.spec.turnRadius * 2 else 0.0
                best = min(best, Geo.dist(a.x, a.y, fx, fy) + final + detour)
            }
        }
        return if (best == Double.MAX_VALUE) Balance.FIELD_H * 1.3 else best
    }

    private fun declareEmergency(a: Aircraft) {
        if (a.emergency) return
        a.emergency = true
        a.emergencyMovementMark = movements
        // Urgent, but never hopeless: guarantee time for the route from where it is right now.
        val needed = routeEstimate(a) / a.speed * Balance.EMERGENCY_ROUTE_FACTOR + Balance.EMERGENCY_REACTION
        a.fuel = max(min(a.fuel, a.fuelMax * Balance.EMERGENCY_FUEL_CAP), needed * Balance.EMERGENCY_FUEL_DRAIN)
        a.fuelMax = max(a.fuelMax, a.fuel)
        events += GameEvent.Emergency(a.callsign)
    }

    private fun updateAircraft(a: Aircraft, dt: Double) {
        when (a.state) {
            AcState.AIRBORNE -> updateAirborne(a, dt)
            AcState.ROLLOUT -> {
                a.phaseTime += dt
                val f = min(1.0, a.phaseTime / a.phaseDuration)
                val s = a.rollDistance * (1 - (1 - f) * (1 - f))
                a.x = a.rollX + Geo.dirX(a.rollHeading) * s
                a.y = a.rollY + Geo.dirY(a.rollHeading) * s
                a.speed = a.spec.speed * (1 - f)
                if (f >= 1.0) finish(a)
            }
            AcState.ON_PAD -> {
                a.phaseTime += dt
                a.heading += 30 * dt
                if (a.phaseTime >= a.phaseDuration) finish(a)
            }
            AcState.HOLDING -> {
                a.fuel -= dt
                if (a.fuel <= 0) {
                    a.fuel = 0.0
                    a.fuelGrace += dt
                    if (a.fuelGrace >= Balance.GRACE_SECONDS) {
                        cancelled++
                        combo = 0
                        events += GameEvent.Cancelled(a.callsign)
                        a.state = AcState.DIVERTING
                        a.fade = 0.0
                    }
                }
            }
            AcState.LINEUP -> {
                if (a.queueIndex == 0 && departureMayRoll(a)) startTakeoff(a)
            }
            AcState.TAKEOFF_ROLL -> updateTakeoff(a, dt)
            AcState.DIVERTING -> {
                a.fade += dt / 1.6
                if (a.holdRunway < 0 || a.role == Role.ARRIVAL) move(a, dt, false)
                if (a.fade >= 1) deactivate(a)
            }
            AcState.FINISHED -> {
                a.fade += dt / 0.6
                if (a.fade >= 1) deactivate(a)
            }
        }
    }

    private fun updateAirborne(a: Aircraft, dt: Double) {
        // Fuel.
        if (a.emergencyDeclareAt in 0.0..time && !a.emergency) declareEmergency(a)
        a.fuel -= dt * if (a.emergency) Balance.EMERGENCY_FUEL_DRAIN else 1.0
        val frac = a.fuelFraction
        val newLevel = when {
            a.fuel <= 0 -> 3
            frac <= Balance.FUEL_WARNING -> 2
            frac <= Balance.FUEL_CAUTION -> 1
            else -> 0
        }
        if (newLevel >= 2 && a.fuelLevel < 2) events += GameEvent.Warning(WarningKind.FUEL, a.callsign)
        a.fuelLevel = newLevel
        if (a.fuel <= 0) {
            a.fuel = 0.0
            a.fuelGrace += dt
            val grace = Balance.GRACE_SECONDS + upgrades.reserveFuel * Balance.UPG_RESERVE_GRACE_PER_LEVEL
            if (a.fuelGrace >= grace) {
                addStrike(StrikeCause.FUEL, a.callsign, null)
                divert(a)
                return
            }
        }
        if (a.goAroundTimer > 0) a.goAroundTimer -= dt

        // Steering.
        val turnRate = a.speed / a.spec.turnRadius / Geo.DEG // deg per second
        var desired = a.heading
        var steering = false
        if (a.pathKind != PathKind.NONE && a.path.count > 0) {
            steering = true
            desired = pursuitHeading(a)
        } else if (a.inside) {
            val m = Balance.EDGE_MARGIN
            if (a.x < minX + m || a.x > maxX - m || a.y < minY + m || a.y > maxY - m) {
                val toCenter = Geo.headingOf(airport.centerX - a.x, airport.centerY - a.y)
                if (Geo.absAngleDiff(a.heading, toCenter) > 50) {
                    desired = toCenter
                    steering = true
                }
            }
        }
        if (steering) {
            val diff = Geo.angleDiff(a.heading, desired)
            val maxTurn = turnRate * dt
            a.heading = Geo.norm360(a.heading + Geo.clamp(diff, -maxTurn, maxTurn))
        }
        move(a, dt, true)

        if (!a.inside) {
            val r = a.spec.radius
            if (a.x >= minX + r && a.x <= maxX - r && a.y >= minY + r && a.y <= maxY - r) a.inside = true
        }

        // Path end / landing.
        if (a.pathKind != PathKind.NONE && pathDone(a)) {
            when (a.pathKind) {
                PathKind.LAND_RUNWAY -> attemptTouchdown(a)
                PathKind.LAND_PAD -> attemptPadLanding(a)
                else -> {
                    a.pathKind = PathKind.NONE
                    a.path.clear()
                }
            }
        }
        if (a.state == AcState.AIRBORNE && a.role == Role.DEPARTURE && a.exitIndex >= 0) {
            val ex = exits[a.exitIndex]
            if (Geo.dist2(a.x, a.y, ex.x, ex.y) < Balance.EXIT_CAPTURE * Balance.EXIT_CAPTURE) completeDeparture(a)
        }
    }

    private fun move(a: Aircraft, dt: Double, withDrift: Boolean) {
        a.x += Geo.dirX(a.heading) * a.speed * dt
        a.y += Geo.dirY(a.heading) * a.speed * dt
        if (withDrift && wind.knots > 0) {
            val drift = wind.knots * Balance.DRIFT_PER_KNOT * a.spec.driftFactor * stage.speedFactor * dt
            val toward = wind.fromDeg + 180.0
            a.x += Geo.dirX(toward) * drift
            a.y += Geo.dirY(toward) * drift
        }
    }

    /** Pure pursuit: aim at a point [ClassSpec.lookahead] ahead along the path. */
    private fun pursuitHeading(a: Aircraft): Double {
        val p = a.path
        var k = a.pathK
        while (k < p.count - 1) {
            val dk = Geo.dist2(a.x, a.y, p.xs[k], p.ys[k])
            val dk1 = Geo.dist2(a.x, a.y, p.xs[k + 1], p.ys[k + 1])
            if (dk1 <= dk || dk < 12.0 * 12.0) k++ else break
        }
        a.pathK = k
        val targetArc = p.cum[k] + a.spec.lookahead
        val j = p.indexAtArc(targetArc, k)
        val tx = p.xs[j]
        val ty = p.ys[j]
        if (Geo.dist2(a.x, a.y, tx, ty) < 1.0) return a.heading
        return Geo.headingOf(tx - a.x, ty - a.y)
    }

    private fun pathDone(a: Aircraft): Boolean {
        val p = a.path
        if (p.count == 0) return true
        val lx = p.lastX
        val ly = p.lastY
        val d2 = Geo.dist2(a.x, a.y, lx, ly)
        val reach = if (a.pathKind == PathKind.LAND_RUNWAY || a.pathKind == PathKind.LAND_PAD) 14.0 else 18.0
        if (d2 < reach * reach) return true
        if (a.pathK >= p.count - 2) {
            // Past the final point (turn radius can prevent reaching it exactly).
            val dot = Geo.dirX(a.heading) * (lx - a.x) + Geo.dirY(a.heading) * (ly - a.y)
            if (dot < 0) return true
        }
        return false
    }

    fun approachTolerance(a: Aircraft, runway: Int, end: Int): Double {
        var tol = Balance.APPROACH_TOLERANCE
        if (stage.night || stage.fog.isNotEmpty()) tol += upgrades.lighting * Balance.UPG_LIGHTING_TOLERANCE_PER_LEVEL
        val xw = wind.crosswind(airport.runways[runway].heading(end))
        if (xw > Balance.CROSSWIND_FREE) {
            tol -= min(Balance.CROSSWIND_PENALTY_MAX, (xw - Balance.CROSSWIND_FREE) * Balance.CROSSWIND_PENALTY_PER_KT)
        }
        return tol
    }

    fun runwayBlockedFor(r: Int): Double {
        if (closed[r]) return Double.MAX_VALUE
        var occ = runwayOccupied[r]
        for (c in crossing[r]) occ = max(occ, if (closed[c]) 0.0 else runwayOccupied[c])
        return occ
    }

    private fun attemptTouchdown(a: Aircraft) {
        val r = a.targetRunway
        val e = a.targetEnd
        val rw = airport.runways[r]
        if (closed[r] || runwayBlockedFor(r) > 0) {
            if (a.runwayWarnTime >= Balance.GRACE_SECONDS) addStrike(StrikeCause.OCCUPIED_RUNWAY, a.callsign, null)
            goAround(a, if (closed[r]) GoAroundReason.CLOSED else GoAroundReason.RUNWAY_OCCUPIED)
            return
        }
        val diff = Geo.absAngleDiff(a.heading, rw.heading(e))
        if (diff > approachTolerance(a, r, e) + Balance.TOUCHDOWN_SLACK) {
            goAround(a, GoAroundReason.UNSTABLE)
            return
        }
        // Touch down: snap onto the centreline and roll out.
        val h = rw.heading(e)
        val tx = rw.thresholdX(e)
        val ty = rw.thresholdY(e)
        val along = ((a.x - tx) * Geo.dirX(h) + (a.y - ty) * Geo.dirY(h)).coerceIn(0.0, rw.length * 0.3)
        a.state = AcState.ROLLOUT
        a.rollHeading = h
        a.heading = h
        a.rollX = tx + Geo.dirX(h) * along
        a.rollY = ty + Geo.dirY(h) * along
        a.x = a.rollX
        a.y = a.rollY
        a.rollDistance = rw.length * 0.78 - along
        a.phaseTime = 0.0
        val tail = wind.tailwind(h) > Balance.TAILWIND_LIMIT
        a.phaseDuration = a.spec.rollout * if (tail) Balance.TAILWIND_ROLLOUT_FACTOR else 1.0
        a.path.clear()
        a.pathKind = PathKind.NONE
        runwayOccupied[r] = max(runwayOccupied[r], a.phaseDuration)
        scoreLanding(a)
    }

    private fun attemptPadLanding(a: Aircraft) {
        val p = a.targetPad
        if (padOccupied[p] > 0) {
            if (a.runwayWarnTime >= Balance.GRACE_SECONDS) addStrike(StrikeCause.OCCUPIED_RUNWAY, a.callsign, null)
            goAround(a, GoAroundReason.RUNWAY_OCCUPIED)
            return
        }
        val pad = airport.helipads[p]
        a.state = AcState.ON_PAD
        a.x = pad.x
        a.y = pad.y
        a.speed = 0.0
        a.phaseTime = 0.0
        a.phaseDuration = Balance.PAD_OCCUPANCY
        a.path.clear()
        a.pathKind = PathKind.NONE
        padOccupied[p] = Balance.PAD_OCCUPANCY
        scoreLanding(a)
    }

    private fun goAround(a: Aircraft, reason: GoAroundReason) {
        a.path.clear()
        a.pathKind = PathKind.NONE
        a.targetRunway = -1
        a.targetPad = -1
        a.goAroundTimer = 3.0
        a.runwayWarnTime = 0.0
        a.runwayWarn = false
        events += GameEvent.GoAround(a.callsign, reason)
    }

    private fun multiplier(): Double = 1.0 + Balance.COMBO_STEP * min(combo, Balance.COMBO_MAX_STEPS)

    private fun scoreLanding(a: Aircraft) {
        val base = a.spec.landingPoints
        val pts = (base * multiplier()).toInt()
        landingPoints += base
        comboBonus += pts - base
        var bonus = 0
        if (a.emergency) {
            bonus = if (movements == a.emergencyMovementMark) Balance.PRIORITY_BONUS_FIRST else Balance.PRIORITY_BONUS_LATE
            priorityBonus += bonus
        }
        score += pts + bonus
        landings++
        combo++
        bestCombo = max(bestCombo, combo)
        events += GameEvent.Landed(a.callsign, pts + bonus, bonus, a.x, a.y)
        if (tutorialStep == 0) setTutorial(1)
    }

    private fun completeDeparture(a: Aircraft) {
        val base = a.spec.departurePoints
        val pts = (base * multiplier()).toInt()
        departurePoints += base
        comboBonus += pts - base
        score += pts
        departures++
        combo++
        bestCombo = max(bestCombo, combo)
        a.state = AcState.FINISHED
        a.fade = 0.0
        events += GameEvent.Departed(a.callsign, pts, a.x, a.y)
    }

    private fun finish(a: Aircraft) {
        a.state = AcState.FINISHED
        a.fade = 0.0
    }

    private fun divert(a: Aircraft) {
        a.state = AcState.DIVERTING
        a.fade = 0.0
        a.path.clear()
        a.pathKind = PathKind.NONE
        diverted++
        if (drawingSlot == a.slot) cancelDraw()
    }

    private fun deactivate(a: Aircraft) {
        a.active = false
        val n = Balance.MAX_AIRCRAFT
        for (o in 0 until n) {
            pairTimer[a.slot * n + o] = 0.0
            pairTimer[o * n + a.slot] = 0.0
            pairCaution[a.slot * n + o] = false
            pairCaution[o * n + a.slot] = false
        }
        if (drawingSlot == a.slot) cancelDraw()
    }

    private fun addStrike(cause: StrikeCause, callsign: String, other: String?) {
        val rec = StrikeRecord(cause, callsign, time, other)
        strikes += rec
        combo = 0
        events += GameEvent.Strike(rec, strikes.size)
        if (strikes.size > Balance.MAX_STRIKES_TOLERATED) {
            gameOver = true
            events += GameEvent.GameOver
        }
    }

    // --- Departures ---------------------------------------------------------------------

    private fun departureMayRoll(a: Aircraft): Boolean {
        val r = a.holdRunway
        if (runwayBlockedFor(r) > 0) return false
        // Hold if a landing is about to arrive on this runway (or one crossing it).
        for (o in aircraft) {
            if (!o.active || o.state != AcState.AIRBORNE || o.pathKind != PathKind.LAND_RUNWAY) continue
            val tr = o.targetRunway
            if (tr != r && crossing[r].none { it == tr }) continue
            if (etaToPathEnd(o) < Balance.DEPARTURE_HOLD_FOR_LANDING) return false
        }
        // Do not start two rolls on crossing runways at once.
        return true
    }

    private fun startTakeoff(a: Aircraft) {
        val rw = airport.runways[a.holdRunway]
        a.state = AcState.TAKEOFF_ROLL
        a.phaseTime = 0.0
        a.phaseDuration = a.spec.takeoff + TAXI_IN
        a.rollX = a.x
        a.rollY = a.y
        a.rollHeading = rw.heading(a.holdEnd)
        a.rollDistance = rw.length * 0.72
        runwayOccupied[a.holdRunway] = a.phaseDuration
    }

    private fun updateTakeoff(a: Aircraft, dt: Double) {
        val rw = airport.runways[a.holdRunway]
        val e = a.holdEnd
        a.phaseTime += dt
        val tx = rw.thresholdX(e)
        val ty = rw.thresholdY(e)
        if (a.phaseTime < TAXI_IN) {
            val f = a.phaseTime / TAXI_IN
            a.x = a.rollX + (tx - a.rollX) * f
            a.y = a.rollY + (ty - a.rollY) * f
            val toward = Geo.headingOf(tx - a.rollX, ty - a.rollY)
            a.heading = Geo.norm360(toward + Geo.angleDiff(toward, a.rollHeading) * f)
            a.speed = 8.0
            return
        }
        val f = min(1.0, (a.phaseTime - TAXI_IN) / (a.phaseDuration - TAXI_IN))
        val s = a.rollDistance * f * f
        a.heading = a.rollHeading
        a.x = tx + Geo.dirX(a.rollHeading) * s
        a.y = ty + Geo.dirY(a.rollHeading) * s
        a.speed = a.spec.speed * stage.speedFactor * f
        if (f >= 1.0) {
            // Lift-off: continue along the drawn route.
            a.state = AcState.AIRBORNE
            a.speed = a.spec.speed * stage.speedFactor
            a.fuelMax = a.spec.fuel * stage.fuelFactor * Balance.FUEL_SCALE * sizeFactor
            a.fuel = a.fuelMax
            a.fuelGrace = 0.0
            a.pathK = 0
            a.holdRunway = -1
        }
    }

    private fun updateQueues(dt: Double) {
        for (a in aircraft) {
            if (!a.active || (a.state != AcState.HOLDING && a.state != AcState.LINEUP)) continue
            var q = 0
            for (o in aircraft) {
                if (o === a || !o.active) continue
                if ((o.state == AcState.HOLDING || o.state == AcState.LINEUP) &&
                    o.holdRunway == a.holdRunway && o.holdEnd == a.holdEnd && o.id < a.id
                ) q++
            }
            a.queueIndex = q
            holdPoint(a)
            val f = min(1.0, dt * 3.0)
            a.x += (tmpX - a.x) * f
            a.y += (tmpY - a.y) * f
        }
    }

    // --- Occupancy & warnings ----------------------------------------------------------

    private fun updateOccupancy() {
        for (r in 0 until runwayCount) runwayOccupied[r] = 0.0
        for (p in padOccupied.indices) padOccupied[p] = 0.0
        for (a in aircraft) {
            if (!a.active) continue
            when (a.state) {
                AcState.ROLLOUT -> {
                    val r = runwayOf(a)
                    if (r >= 0) runwayOccupied[r] = max(runwayOccupied[r], a.phaseDuration - a.phaseTime)
                }
                AcState.TAKEOFF_ROLL -> {
                    val r = a.holdRunway
                    if (r >= 0) runwayOccupied[r] = max(runwayOccupied[r], a.phaseDuration - a.phaseTime)
                }
                AcState.ON_PAD -> {
                    val p = a.targetPad
                    if (p >= 0) padOccupied[p] = max(padOccupied[p], a.phaseDuration - a.phaseTime)
                }
                else -> Unit
            }
        }
    }

    private fun runwayOf(a: Aircraft): Int = a.targetRunway

    fun etaToPathEnd(a: Aircraft): Double {
        val p = a.path
        if (p.count == 0 || a.speed <= 0) return Double.MAX_VALUE
        val k = a.pathK.coerceIn(0, p.count - 1)
        val remaining = p.length - p.cum[k] + Geo.dist(a.x, a.y, p.xs[k], p.ys[k])
        return remaining / a.speed
    }

    private fun updateRunwayWarnings(dt: Double) {
        for (a in aircraft) {
            if (!a.active || a.state != AcState.AIRBORNE) continue
            var warn = false
            if (a.pathKind == PathKind.LAND_RUNWAY) {
                val eta = etaToPathEnd(a)
                if (eta < Balance.RUNWAY_WARN_HORIZON && runwayBlockedFor(a.targetRunway) > eta - 0.3) warn = true
            } else if (a.pathKind == PathKind.LAND_PAD) {
                val eta = etaToPathEnd(a)
                if (eta < Balance.RUNWAY_WARN_HORIZON && padOccupied[a.targetPad] > eta - 0.3) warn = true
            }
            if (warn) {
                if (!a.runwayWarn) events += GameEvent.Warning(WarningKind.RUNWAY, a.callsign)
                a.runwayWarnTime += dt
            } else {
                a.runwayWarnTime = max(0.0, a.runwayWarnTime - dt)
            }
            a.runwayWarn = warn
        }
    }

    private fun updateSeparation(dt: Double) {
        for (a in aircraft) a.sepLevel = 0
        val n = Balance.MAX_AIRCRAFT
        val cautionExtra = Balance.SEP_CAUTION_EXTRA + upgrades.radar * Balance.UPG_RADAR_DISTANCE_PER_LEVEL
        val look = Balance.SEP_LOOKAHEAD + upgrades.radar * Balance.UPG_RADAR_LOOKAHEAD_PER_LEVEL
        for (i in 0 until n) {
            val a = aircraft[i]
            if (!a.active || a.state != AcState.AIRBORNE) continue
            for (j in i + 1 until n) {
                val b = aircraft[j]
                val idx = i * n + j
                if (!b.active || b.state != AcState.AIRBORNE) {
                    pairTimer[idx] = 0.0
                    pairCaution[idx] = false
                    continue
                }
                val sep = Balance.separation(a.spec, b.spec)
                val cautionDist = sep + cautionExtra
                val dx = b.x - a.x
                val dy = b.y - a.y
                val d2 = dx * dx + dy * dy
                var caution: Boolean
                var violation = false
                if (d2 > (cautionDist + 220) * (cautionDist + 220)) {
                    caution = false
                } else {
                    violation = d2 < sep * sep
                    val rvx = Geo.dirX(b.heading) * b.speed - Geo.dirX(a.heading) * a.speed
                    val rvy = Geo.dirY(b.heading) * b.speed - Geo.dirY(a.heading) * a.speed
                    val rv2 = rvx * rvx + rvy * rvy
                    val tc = if (rv2 < 1e-6) 0.0 else Geo.clamp(-(dx * rvx + dy * rvy) / rv2, 0.0, look)
                    val cx = dx + rvx * tc
                    val cy = dy + rvy * tc
                    caution = violation || d2 < cautionDist * cautionDist || (cx * cx + cy * cy < sep * sep)
                }
                if (caution) {
                    if (!pairCaution[idx]) events += GameEvent.Warning(WarningKind.SEPARATION, a.callsign)
                    pairTimer[idx] += dt
                    val lvl = if (violation) 2 else 1
                    a.sepLevel = max(a.sepLevel, lvl)
                    b.sepLevel = max(b.sepLevel, lvl)
                    if (tutorialStep == 2 && tutorialSepShown < 0) tutorialSepShown = time
                } else {
                    pairTimer[idx] = max(0.0, pairTimer[idx] - 2 * dt)
                }
                pairCaution[idx] = caution
                if (violation && pairTimer[idx] >= Balance.GRACE_SECONDS) {
                    pairTimer[idx] = 0.0
                    pairCaution[idx] = false
                    // Divert one aircraft: keep emergencies; otherwise the later arrival diverts.
                    val loser = when {
                        a.emergency && !b.emergency -> b
                        b.emergency && !a.emergency -> a
                        a.spawnTime > b.spawnTime -> a
                        else -> b
                    }
                    val other = if (loser === a) b else a
                    addStrike(StrikeCause.SEPARATION, loser.callsign, other.callsign)
                    divert(loser)
                    if (loser === a) break
                }
            }
        }
    }

    /** Current conflict timer for a pair (0 if none), exposed for rendering link lines. */
    fun pairAlert(i: Int, j: Int): Double {
        val n = Balance.MAX_AIRCRAFT
        return if (i < j) pairTimer[i * n + j] else pairTimer[j * n + i]
    }

    fun pairInCaution(i: Int, j: Int): Boolean {
        val n = Balance.MAX_AIRCRAFT
        return if (i < j) pairCaution[i * n + j] else pairCaution[j * n + i]
    }

    // --- Tutorial ----------------------------------------------------------------------
    private var tutorialSepShown = -1.0

    private fun setTutorial(step: Int) {
        tutorialStep = step
        tutorialStepAt = time
        events += GameEvent.TutorialStep(step)
    }

    private fun updateTutorial() {
        when (tutorialStep) {
            1 -> if (time - tutorialStepAt > 6.0) setTutorial(2)
            2 -> if ((tutorialSepShown >= 0 && time - tutorialSepShown > 5.0) || time - tutorialStepAt > 24.0) setTutorial(3)
            3 -> if (time - tutorialStepAt > 7.0) setTutorial(4)
        }
    }

    // --- Completion ----------------------------------------------------------------------

    /** Tests that place aircraft by hand switch this off so an empty plan never "completes". */
    internal var autoComplete = true

    private fun checkCompletion() {
        if (gameOver || complete || traffic.endless || !autoComplete) return
        if (traffic.peek() != null) return
        for (a in aircraft) if (a.active) return
        complete = true
        events += GameEvent.StageComplete
    }

    fun result(): StageResult {
        val completedOk = complete && !gameOver && movements >= stage.goal
        var bits = 0
        if (completedOk) {
            bits = bits or 1
            if (strikes.isEmpty()) bits = bits or 2
            if (score >= stage.scoreTarget) bits = bits or 4
        }
        return StageResult(
            stageId = stage.id,
            airportId = airport.id,
            mode = config.mode,
            completed = completedOk,
            gameOver = gameOver,
            score = score,
            movements = movements,
            goal = stage.goal,
            landings = landings,
            departures = departures,
            landingPoints = landingPoints,
            departurePoints = departurePoints,
            comboBonus = comboBonus,
            priorityBonus = priorityBonus,
            bestCombo = bestCombo,
            strikes = strikes.toList(),
            diverted = diverted,
            cancelled = cancelled,
            durationSec = time,
            starBits = bits,
            scoreTarget = stage.scoreTarget,
        )
    }

    // ====================================================================================
    // Input
    // ====================================================================================

    /** Nearest selectable aircraft within [radius] world units of (x, y), or -1. */
    fun pick(x: Double, y: Double, radius: Double): Int {
        var best = -1
        var bestD = Double.MAX_VALUE
        for (a in aircraft) {
            if (!a.selectable) continue
            val r = max(radius, a.spec.radius + 10)
            val d2 = Geo.dist2(a.x, a.y, x, y)
            if (d2 <= r * r && d2 < bestD) {
                bestD = d2
                best = a.slot
            }
        }
        return best
    }

    fun beginDraw(slot: Int): Boolean {
        if (slot !in aircraft.indices) return false
        val a = aircraft[slot]
        if (!a.selectable || gameOver || complete) return false
        drawingSlot = slot
        drawPath.clear()
        drawPath.addRaw(a.x, a.y)
        validator.evaluate(a, drawPath, verdict)
        return true
    }

    fun extendDraw(x: Double, y: Double) {
        if (drawingSlot < 0) return
        val cx = Geo.clamp(x, minX + 8.0, maxX - 8.0)
        val cy = Geo.clamp(y, minY + 8.0, maxY - 8.0)
        val before = drawPath.count
        drawPath.addDrawn(cx, cy)
        if (drawPath.count != before) validator.evaluate(aircraft[drawingSlot], drawPath, verdict)
    }

    /**
     * Ends the drag. Valid/marginal paths replace the aircraft's route; invalid ones are
     * discarded and the aircraft keeps its previous route (a release is never punished).
     * Returns the verdict, or null if nothing was being drawn.
     */
    fun commitDraw(): Verdict? {
        val slot = drawingSlot
        if (slot < 0) return null
        drawingSlot = -1
        val a = aircraft[slot]
        if (!a.selectable) return null
        validator.evaluate(a, drawPath, verdict)
        if (verdict.status == Verdict.INVALID || drawPath.count < 3) {
            return if (drawPath.count < 3) null else Verdict.INVALID
        }
        applyVerdict(a)
        return verdict.status
    }

    fun cancelDraw() {
        drawingSlot = -1
        drawPath.clear()
    }

    /** Assigns a ready-made path (used by the bot and by tests); returns the verdict. */
    fun assignPath(slot: Int, path: PathBuffer): Verdict {
        val a = aircraft[slot]
        validator.evaluate(a, path, verdict)
        if (verdict.status != Verdict.INVALID) {
            drawPath.copyFrom(path)
            applyVerdict(a)
        }
        return verdict.status
    }

    /** Validates without applying (bot planning). */
    fun evaluate(slot: Int, path: PathBuffer, out: PathVerdict) = validator.evaluate(aircraft[slot], path, out)

    private fun applyVerdict(a: Aircraft) {
        val v = verdict
        when (v.kind) {
            PathKind.LAND_RUNWAY -> {
                a.path.copyFrom(drawPath, v.entryIndex - 1)
                a.path.addRaw(v.touchX, v.touchY)
                a.targetRunway = v.runway
                a.targetEnd = v.end
                a.targetPad = -1
            }
            PathKind.LAND_PAD -> {
                a.path.copyFrom(drawPath)
                val pad = airport.helipads[v.pad]
                a.path.addRaw(pad.x, pad.y)
                a.targetPad = v.pad
                a.targetRunway = -1
            }
            else -> {
                a.path.copyFrom(drawPath)
                a.targetRunway = -1
                a.targetPad = -1
            }
        }
        a.pathKind = v.kind
        a.pathK = 0
        a.runwayWarnTime = 0.0
        a.goAroundTimer = 0.0
        if (a.state == AcState.HOLDING && v.kind == PathKind.DEPART) a.state = AcState.LINEUP
    }

    /** Test hook: places an aircraft directly (bypasses the traffic plan). */
    internal fun spawnForTest(
        cls: AircraftClass,
        x: Double,
        y: Double,
        heading: Double,
        callsign: String = "Test ${nextId}",
        role: Role = Role.ARRIVAL,
        emergency: Boolean = false,
    ): Aircraft {
        val a = freeSlot() ?: error("no free slot")
        val item = SpawnItem(time, cls, role, if (emergency) 0.0 else -1.0, 0.0, callsign, 99, 0.0)
        if (role == Role.DEPARTURE) {
            check(spawnDeparture(a, item))
            return a
        }
        a.x = x; a.y = y; a.heading = heading
        initCommon(a, item)
        a.px = x; a.py = y; a.ph = heading
        a.inside = true
        return a
    }

    companion object {
        const val TAXI_IN = 0.9
    }
}

/** Result of validating a drawn path. Mutable and reused to avoid allocation while drawing. */
class PathVerdict {
    var status = Verdict.VALID
    var reason = PathReason.VECTOR
    var kind = PathKind.VECTOR
    var runway = -1
    var end = 0
    var pad = -1
    var entryIndex = 0
    var touchX = 0.0
    var touchY = 0.0
    var eta = 0.0
    var angleError = 0.0

    fun set(status: Verdict, reason: PathReason) {
        this.status = status
        this.reason = reason
    }

    /** Escalates only (VALID < MARGINAL < INVALID); keeps the most serious reason. */
    fun worsen(status: Verdict, reason: PathReason) {
        if (status.ordinal > this.status.ordinal) {
            this.status = status
            this.reason = reason
        }
    }

    fun clear() {
        status = Verdict.VALID
        reason = PathReason.VECTOR
        kind = PathKind.VECTOR
        runway = -1
        end = 0
        pad = -1
        entryIndex = 0
        eta = 0.0
        angleError = 0.0
    }
}
