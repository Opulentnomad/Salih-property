package com.saudinomad.towercontrol.engine

/** Mutable aircraft entity. Instances live in a fixed pool inside [GameEngine]. */
class Aircraft(val slot: Int) {
    var active = false
    var id = 0
    var callsign = ""
    var cls = AircraftClass.JET
    var role = Role.ARRIVAL
    var spec: ClassSpec = Balance.spec(AircraftClass.JET)
    var state = AcState.AIRBORNE

    var x = 0.0
    var y = 0.0
    var heading = 0.0
    var speed = 0.0
    /** Previous-tick pose for render interpolation. */
    var px = 0.0
    var py = 0.0
    var ph = 0.0

    var fuel = 0.0
    var fuelMax = 1.0
    /** Seconds spent with an empty tank (grace before diversion). */
    var fuelGrace = 0.0

    var emergency = false
    var emergencyDeclareAt = -1.0
    /** Movements counter value when the emergency was declared (priority bonus). */
    var emergencyMovementMark = 0

    val path = PathBuffer()
    var pathK = 0
    var pathKind = PathKind.NONE
    var targetRunway = -1
    var targetEnd = 0
    var targetPad = -1
    var exitIndex = -1

    /** True once the aircraft has fully entered the field. */
    var inside = false
    var spawnTime = 0.0
    var spawnX = 0.0
    var spawnY = 0.0
    /** Ground phase timer (rollout, takeoff roll, pad). */
    var phaseTime = 0.0
    var phaseDuration = 0.0
    /** Ground roll start point and direction. */
    var rollX = 0.0
    var rollY = 0.0
    var rollHeading = 0.0
    var rollDistance = 0.0
    var fade = 0.0
    var goAroundTimer = 0.0
    var runwayWarnTime = 0.0
    /** Order in the queue at a hold point (0 = first). */
    var queueIndex = 0
    var holdRunway = -1
    var holdEnd = 0

    // Warning flags recomputed every tick (read by the renderer).
    /** 0 none, 1 caution, 2 violation. */
    var sepLevel = 0
    var runwayWarn = false
    var fuelLevel = 0 // 0 ok, 1 caution, 2 warning, 3 empty

    val airborne get() = state == AcState.AIRBORNE
    val selectable get() = active && (state == AcState.AIRBORNE || state == AcState.HOLDING || state == AcState.LINEUP)
    val fuelFraction get() = if (fuelMax <= 0) 0.0 else (fuel / fuelMax).coerceIn(0.0, 1.0)

    fun reset() {
        active = false
        state = AcState.AIRBORNE
        path.clear()
        pathK = 0
        pathKind = PathKind.NONE
        targetRunway = -1
        targetPad = -1
        exitIndex = -1
        inside = false
        emergency = false
        emergencyDeclareAt = -1.0
        fuelGrace = 0.0
        fade = 0.0
        goAroundTimer = 0.0
        runwayWarnTime = 0.0
        sepLevel = 0
        runwayWarn = false
        fuelLevel = 0
        phaseTime = 0.0
        phaseDuration = 0.0
        queueIndex = 0
        holdRunway = -1
    }
}
