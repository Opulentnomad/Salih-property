package com.saudinomad.towercontrol.engine

/**
 * Per-class tuning. Units: world units (field is 1000 x 1760) and seconds.
 */
data class ClassSpec(
    /** Cruise speed in world units per second. */
    val speed: Double,
    /** Minimum turn radius in world units (turn rate = speed / radius). */
    val turnRadius: Double,
    /** Pure-pursuit look-ahead distance along the path. */
    val lookahead: Double,
    /** Fuel endurance in seconds (stage fuelFactor applies). */
    val fuel: Double,
    /** Visual/separation radius. */
    val radius: Double,
    val landingPoints: Int,
    val departurePoints: Int,
    /** Runway rollout time after touchdown (seconds). */
    val rollout: Double,
    /** Takeoff roll time (seconds). */
    val takeoff: Double,
    /** Crosswind (knots) above which approaches are marked marginal. */
    val crosswindLimit: Double,
    val needsLongRunway: Boolean,
    /** Multiplier on crosswind drift. */
    val driftFactor: Double,
    /** Size category: 1 very small, 2 small, 3 medium, 4 large, 5 very large. */
    val size: Int,
)

/**
 * ALL balance numbers live here (plus the stage data in [Airports]). Change a number here,
 * run `./gradlew :engine:test` — the bot-play tests tell you if stages are still completable.
 */
object Balance {
    const val TICK_HZ = 60
    const val DT = 1.0 / TICK_HZ

    const val FIELD_W = 1000.0
    const val FIELD_H = 1760.0
    /** Aircraft that are inside the field turn back when this close to an edge. */
    const val EDGE_MARGIN = 46.0
    /** Arrivals spawn this far outside the field edge. */
    const val SPAWN_OUTSIDE = 34.0
    const val MAX_AIRCRAFT = 24

    val CLASS = mapOf(
        AircraftClass.JET to ClassSpec(
            speed = 40.0, turnRadius = 46.0, lookahead = 30.0, fuel = 100.0, radius = 24.0,
            landingPoints = 100, departurePoints = 100, rollout = 3.0, takeoff = 3.2,
            crosswindLimit = 20.0, needsLongRunway = false, driftFactor = 1.0, size = 3,
        ),
        AircraftClass.LIGHT to ClassSpec(
            speed = 29.0, turnRadius = 28.0, lookahead = 22.0, fuel = 78.0, radius = 15.0,
            landingPoints = 80, departurePoints = 80, rollout = 2.0, takeoff = 2.4,
            crosswindLimit = 12.0, needsLongRunway = false, driftFactor = 1.5, size = 1,
        ),
        AircraftClass.HEAVY to ClassSpec(
            speed = 35.0, turnRadius = 70.0, lookahead = 42.0, fuel = 118.0, radius = 31.0,
            landingPoints = 150, departurePoints = 140, rollout = 4.4, takeoff = 4.6,
            crosswindLimit = 25.0, needsLongRunway = true, driftFactor = 0.7, size = 4,
        ),
        AircraftClass.HELI to ClassSpec(
            speed = 25.0, turnRadius = 5.0, lookahead = 12.0, fuel = 84.0, radius = 20.0,
            landingPoints = 90, departurePoints = 90, rollout = 2.0, takeoff = 1.5,
            crosswindLimit = 30.0, needsLongRunway = false, driftFactor = 0.8, size = 2,
        ),
        AircraftClass.REGIONAL to ClassSpec(
            speed = 34.0, turnRadius = 36.0, lookahead = 26.0, fuel = 90.0, radius = 19.5,
            landingPoints = 90, departurePoints = 90, rollout = 2.4, takeoff = 2.7,
            crosswindLimit = 16.0, needsLongRunway = false, driftFactor = 1.2, size = 2,
        ),
        AircraftClass.SUPER to ClassSpec(
            speed = 37.0, turnRadius = 82.0, lookahead = 48.0, fuel = 130.0, radius = 39.0,
            landingPoints = 200, departurePoints = 190, rollout = 5.2, takeoff = 5.4,
            crosswindLimit = 25.0, needsLongRunway = true, driftFactor = 0.6, size = 5,
        ),
    )

    fun spec(c: AircraftClass): ClassSpec = CLASS.getValue(c)

    // --- Strikes and warnings ---------------------------------------------------------
    /** Strikes the player can absorb; the next one (the 4th) is game over. */
    const val MAX_STRIKES_TOLERATED = 3
    /** Minimum warning time before any strike is recorded. */
    const val GRACE_SECONDS = 1.5
    /** Separation minimum = radiusA + radiusB + this margin. */
    const val SEP_MARGIN = 14.0
    /** Wake turbulence: extra separation per size step between a bigger and a smaller aircraft. */
    const val WAKE_PER_SIZE_STEP = 4.0

    /** Minimum separation for a pair of aircraft classes. */
    fun separation(a: ClassSpec, b: ClassSpec): Double {
        val steps = if (a.size > b.size) a.size - b.size else b.size - a.size
        return a.radius + b.radius + SEP_MARGIN + steps * WAKE_PER_SIZE_STEP
    }

    /** Caution (amber) distance beyond the separation minimum. */
    const val SEP_CAUTION_EXTRA = 34.0
    /** Conflict prediction horizon (seconds) on current velocities. */
    const val SEP_LOOKAHEAD = 2.4
    /** Runway-occupied warning horizon (seconds before touchdown). */
    const val RUNWAY_WARN_HORIZON = 5.0
    /** Low-fuel (amber) threshold as a fraction of the tank. */
    const val FUEL_CAUTION = 0.30
    /** Low-fuel (red) threshold as a fraction of the tank. */
    const val FUEL_WARNING = 0.14

    // --- Approaches ------------------------------------------------------------------
    const val APPROACH_TOLERANCE = 25.0
    /** Within this many degrees of the tolerance edge an approach is shown amber. */
    const val APPROACH_MARGINAL_BAND = 7.0
    /** Extra slack at touchdown (turn radius can leave a few degrees of error). */
    const val TOUCHDOWN_SLACK = 15.0
    /** Half-width of the runway capture area for drawn approaches. */
    const val RUNWAY_CAPTURE_HALF_WIDTH = 38.0
    /** How far before the threshold the capture area starts. */
    const val RUNWAY_CAPTURE_BEFORE = 36.0
    /** A path must enter the capture area within this fraction of the runway length. */
    const val RUNWAY_JOIN_FRACTION = 0.42
    /** Chord length used to measure the approach direction. */
    const val APPROACH_CHORD = 70.0
    const val SHORT_FINAL_TURN = 50.0
    const val HELIPAD_CAPTURE = 38.0
    const val PAD_OCCUPANCY = 2.2
    /** Tailwind above this is "strong": longer rollout; heavies refuse it. */
    const val TAILWIND_LIMIT = 5.0
    const val TAILWIND_ROLLOUT_FACTOR = 1.5
    /** Crosswind beyond this starts reducing approach tolerance. */
    const val CROSSWIND_FREE = 8.0
    const val CROSSWIND_PENALTY_PER_KT = 0.6
    const val CROSSWIND_PENALTY_MAX = 8.0
    /** Wind drift (world units per second per knot). */
    const val DRIFT_PER_KNOT = 0.32

    // --- Departures ------------------------------------------------------------------
    const val DEPARTURE_PATIENCE = 48.0
    const val DEPARTURE_ALIGN_TOLERANCE = 35.0
    const val EXIT_CAPTURE = 60.0
    /** A departure will not start its roll if a landing is due within this many seconds. */
    const val DEPARTURE_HOLD_FOR_LANDING = 3.0
    const val MAX_WAITING_PER_RUNWAY_END = 2

    // --- Scoring ---------------------------------------------------------------------
    const val COMBO_STEP = 0.25
    const val COMBO_MAX_STEPS = 8
    const val EMERGENCY_FUEL_DRAIN = 1.6
    const val EMERGENCY_FUEL_CAP = 0.55
    /**
     * An emergency always leaves enough time to land: the flying time of a sensible route to a
     * usable runway times this factor, plus fixed seconds for noticing it and drawing the path.
     */
    const val EMERGENCY_ROUTE_FACTOR = 1.35
    const val EMERGENCY_REACTION = 24.0

    // --- Overall difficulty (tuned from playtest feedback) ----------------------------
    /** Applies to every aircraft's fuel. */
    const val FUEL_SCALE = 1.2
    /** Applies to the time between spawns in planned traffic. */
    const val SPAWN_INTERVAL_SCALE = 1.15
    /** "Relaxed" difficulty, campaign only: slower, thinner traffic with more fuel. */
    const val RELAXED_SPEED = 0.85
    const val RELAXED_FUEL = 1.3
    const val RELAXED_INTERVAL = 1.25
    const val PRIORITY_BONUS_FIRST = 200
    const val PRIORITY_BONUS_LATE = 75

    // --- Events / announcements -------------------------------------------------------
    /** An arrival is announced at the field edge this long before it appears. */
    const val INCOMING_NOTICE = 3.0
    const val WIND_SHIFT_NOTICE = 8.0
    const val CLOSURE_NOTICE = 10.0

    // --- Upgrades (3 lines x 3 levels; deliberately modest) ---------------------------
    /** Extra grace before a fuel diversion, per Reserve-fuel level (seconds). */
    const val UPG_RESERVE_GRACE_PER_LEVEL = 2.0
    /** Extra caution distance per Wider-radar level (world units). */
    const val UPG_RADAR_DISTANCE_PER_LEVEL = 8.0
    /** Extra conflict look-ahead per Wider-radar level (seconds). */
    const val UPG_RADAR_LOOKAHEAD_PER_LEVEL = 0.3
    /** Extra approach tolerance per Runway-lighting level in fog/night stages (degrees). */
    const val UPG_LIGHTING_TOLERANCE_PER_LEVEL = 3.0
    /** Cost (progression points) of level 1, 2, 3 of each upgrade line. */
    val UPGRADE_COSTS = intArrayOf(2, 4, 6)
    const val UPGRADE_MAX_LEVEL = 3
}
