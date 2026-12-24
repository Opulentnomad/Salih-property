package com.saudinomad.towercontrol.engine

data class StrikeRecord(val cause: StrikeCause, val callsign: String, val timeSec: Double, val other: String? = null)

enum class WarningKind { SEPARATION, FUEL, RUNWAY }

enum class GoAroundReason { RUNWAY_OCCUPIED, UNSTABLE, CLOSED }

/** Things the UI reacts to (sound, haptics, banners). Rare, so allocation is fine. */
sealed class GameEvent {
    data class Spawned(val callsign: String, val role: Role, val emergency: Boolean) : GameEvent()
    data class Landed(val callsign: String, val points: Int, val priorityBonus: Int, val x: Double, val y: Double) : GameEvent()
    data class Departed(val callsign: String, val points: Int, val x: Double, val y: Double) : GameEvent()
    data class Strike(val record: StrikeRecord, val strikes: Int) : GameEvent()
    data class Warning(val kind: WarningKind, val callsign: String) : GameEvent()
    data class GoAround(val callsign: String, val reason: GoAroundReason) : GameEvent()
    data class Emergency(val callsign: String) : GameEvent()
    data class WindShiftNotice(val wind: Wind, val inSec: Int) : GameEvent()
    data class WindShifted(val wind: Wind) : GameEvent()
    data class ClosureNotice(val runway: String, val inSec: Int) : GameEvent()
    data class RunwayClosed(val runway: String) : GameEvent()
    data class RunwayReopened(val runway: String) : GameEvent()
    data class Cancelled(val callsign: String) : GameEvent()
    data class TutorialStep(val step: Int) : GameEvent()
    data object StageComplete : GameEvent()
    data object GameOver : GameEvent()
}

@kotlinx.serialization.Serializable
data class Upgrades(val reserveFuel: Int = 0, val radar: Int = 0, val lighting: Int = 0) {
    val total get() = reserveFuel + radar + lighting
}

class SessionConfig(
    val mode: GameMode,
    val airport: AirportDef,
    val stage: StageDef,
    val upgrades: Upgrades = Upgrades(),
)

/** Final outcome of a run, shown on the results screen and saved. */
data class StageResult(
    val stageId: String,
    val airportId: String,
    val mode: GameMode,
    val completed: Boolean,
    val gameOver: Boolean,
    val score: Int,
    val movements: Int,
    val goal: Int,
    val landings: Int,
    val departures: Int,
    val landingPoints: Int,
    val departurePoints: Int,
    val comboBonus: Int,
    val priorityBonus: Int,
    val bestCombo: Int,
    val strikes: List<StrikeRecord>,
    val diverted: Int,
    val cancelled: Int,
    val durationSec: Double,
    /** Bit 0: goal met, bit 1: zero strikes, bit 2: score target reached. */
    val starBits: Int,
    val scoreTarget: Int,
) {
    val stars get() = Integer.bitCount(starBits)
}
