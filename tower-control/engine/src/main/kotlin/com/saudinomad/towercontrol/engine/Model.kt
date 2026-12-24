package com.saudinomad.towercontrol.engine

import kotlin.math.roundToInt

/**
 * Five airplane sizes, close to real-life proportions, plus the helicopter:
 * SUPER (very large, four engines), HEAVY (large wide-body), JET (medium airliner),
 * REGIONAL (small twin turboprop), LIGHT (very small, single propeller).
 */
enum class AircraftClass { JET, LIGHT, HEAVY, HELI, REGIONAL, SUPER }

enum class Role { ARRIVAL, DEPARTURE }

enum class AcState {
    /** Airborne and under the player's control. */
    AIRBORNE,
    /** Landed, rolling out along the runway (runway occupied). */
    ROLLOUT,
    /** Helicopter settled on a helipad (pad occupied). */
    ON_PAD,
    /** Departure waiting at the runway entry for a route. */
    HOLDING,
    /** Departure has a route and is waiting for the runway to be free. */
    LINEUP,
    /** Departure accelerating along the runway (runway occupied). */
    TAKEOFF_ROLL,
    /** Failed: leaving the radar (fades out). */
    DIVERTING,
    /** Finished successfully: fading out (vacated runway / left via exit). */
    FINISHED,
}

enum class PathKind { NONE, VECTOR, LAND_RUNWAY, LAND_PAD, DEPART }

enum class StrikeCause { SEPARATION, FUEL, OCCUPIED_RUNWAY }

/** Why a drawn path is marginal/invalid. Localised by the app. */
enum class PathReason {
    OK,
    VECTOR,
    WRONG_ANGLE,
    MARGINAL_ANGLE,
    JOIN_AT_THRESHOLD,
    SHORT_FINAL,
    RUNWAY_OCCUPIED,
    RUNWAY_CLOSED,
    SEQUENCE_TIGHT,
    NEEDS_LONG_RUNWAY,
    TAILWIND_HEAVY,
    TAILWIND_LONG_ROLLOUT,
    CROSSWIND,
    HELI_NEEDS_PAD,
    PAD_FOR_HELI_ONLY,
    PAD_OCCUPIED,
    NO_FLY_ZONE,
    DEPART_ALONG_RUNWAY,
    DEPART_TO_EXIT,
    DEPART_TRAFFIC_ON_FINAL,
}

enum class Verdict { VALID, MARGINAL, INVALID }

enum class Backdrop { MADINAH, TAIF, ABHA, JEDDAH, DAMMAM, RIYADH }

enum class GameMode { CAMPAIGN, ENDLESS, DAILY }

/** Wind as reported: direction the wind blows FROM, in degrees, and speed in knots. */
data class Wind(val fromDeg: Double, val knots: Double) {
    /** Headwind component for an aircraft moving along [headingDeg] (negative = tailwind). */
    fun headwind(headingDeg: Double): Double = knots * kotlin.math.cos(Geo.angleDiff(headingDeg, fromDeg) * Geo.DEG)
    fun crosswind(headingDeg: Double): Double = kotlin.math.abs(knots * kotlin.math.sin(Geo.angleDiff(headingDeg, fromDeg) * Geo.DEG))
    fun tailwind(headingDeg: Double): Double = (-headwind(headingDeg)).coerceAtLeast(0.0)
}

class RunwayDef(
    val id: String,
    val cx: Double,
    val cy: Double,
    /** Landing heading when landing at end A (A is the threshold you reach first). */
    val headingA: Double,
    val length: Double,
    val long: Boolean,
    suffixA: String = "",
    suffixB: String = "",
    val width: Double = 30.0,
) {
    val headingB: Double = Geo.norm360(headingA + 180.0)
    val ax: Double = cx - Geo.dirX(headingA) * length / 2
    val ay: Double = cy - Geo.dirY(headingA) * length / 2
    val bx: Double = cx + Geo.dirX(headingA) * length / 2
    val by: Double = cy + Geo.dirY(headingA) * length / 2
    val nameA: String = number(headingA) + suffixA
    val nameB: String = number(headingB) + suffixB

    fun thresholdX(end: Int) = if (end == 0) ax else bx
    fun thresholdY(end: Int) = if (end == 0) ay else by
    fun heading(end: Int) = if (end == 0) headingA else headingB
    fun name(end: Int) = if (end == 0) nameA else nameB

    companion object {
        fun number(heading: Double): String {
            var n = (heading / 10.0).roundToInt() % 36
            if (n == 0) n = 36
            return n.toString().padStart(2, '0')
        }
    }
}

data class HelipadDef(val x: Double, val y: Double)

/** Departure exit point on the screen edge. [label] is a Latin letter, as on real charts. */
data class ExitFix(val label: String, val x: Double, val y: Double)

/** Circular no-fly area (mountains around Taif and similar). */
data class NoFlyZone(val x: Double, val y: Double, val r: Double)

class AirportDef(
    val id: String,
    val backdrop: Backdrop,
    val runways: List<RunwayDef>,
    val helipads: List<HelipadDef> = emptyList(),
    val exits: List<ExitFix> = emptyList(),
    val noFly: List<NoFlyZone> = emptyList(),
    /** Center of the radar scope (and of fog visibility). */
    val centerX: Double = Balance.FIELD_W / 2,
    val centerY: Double = Balance.FIELD_H / 2,
) {
    /** Human-readable runway list for logs and the HUD (Latin digits, as in real ATC). */
    val runwayNames: String get() = runways.joinToString(", ") { it.id }
}

/** One traffic phase: [count] spawns roughly every [interval] seconds, at most [maxActive] aircraft at once. */
data class Phase(val count: Int, val interval: Double, val maxActive: Int)

data class WindShift(val atSec: Double, val wind: Wind)

data class Closure(val runway: Int, val fromSec: Double, val toSec: Double)

/** Fog keyframe: visibility radius (world units) at a given time; linear in between. */
data class FogKey(val atSec: Double, val radius: Double)

class StageDef(
    val id: String,
    val airportId: String,
    /** 1..5 for campaign stages, 6 for the Hajj-season special stage, 0 for generated stages. */
    val number: Int,
    val seed: Long,
    val phases: List<Phase>,
    /** Fraction of spawns that are departures (only used if the airport has exits). */
    val departureShare: Double = 0.0,
    val classWeights: Map<AircraftClass, Int>,
    val emergencyChance: Double = 0.0,
    val wind: Wind,
    val windShifts: List<WindShift> = emptyList(),
    val fog: List<FogKey> = emptyList(),
    val night: Boolean = false,
    val closures: List<Closure> = emptyList(),
    val goal: Int,
    val scoreTarget: Int,
    val speedFactor: Double = 1.0,
    val fuelFactor: Double = 1.0,
    val tutorial: Boolean = false,
    val hajj: Boolean = false,
) {
    val totalSpawns: Int get() = phases.sumOf { it.count }
}
