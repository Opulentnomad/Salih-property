package com.saudinomad.towercontrol.engine

/**
 * Endless and daily-challenge stage generation. Both are pure functions of their inputs,
 * so the daily run is identical for every player on the same date, fully offline.
 */
object Modes {
    /** Endless stage for an airport. [seed] varies per run; escalation lives in [EndlessTraffic]. */
    fun endlessStage(airportId: String, seed: Long): StageDef {
        val last = Campaign.stages(airportId).last()
        return StageDef(
            id = "${airportId}_endless", airportId = airportId, number = 0, seed = seed,
            phases = emptyList(), departureShare = last.departureShare, classWeights = last.classWeights,
            emergencyChance = 0.06, wind = last.wind,
            fog = if (last.fog.isNotEmpty()) listOf(FogKey(0.0, 560.0)) else emptyList(),
            night = false, goal = 0, scoreTarget = 0,
        )
    }

    fun dailySeed(dateKey: String): Long = Rng.hash("tower-control-daily-$dateKey")

    /**
     * Today's challenge from a date key such as "2026-12-24". Uses only integer RNG draws and
     * arithmetic (no floating-point trig), so every device builds exactly the same stage.
     */
    fun dailyStage(dateKey: String): StageDef {
        val rng = Rng(dailySeed(dateKey))
        val airport = Campaign.airports[rng.nextInt(Campaign.airports.size)]
        val ref = Campaign.stages(airport.id)[2 + rng.nextInt(2)] // stage 3 or 4 as the template
        val windFrom = (rng.nextInt(36) * 10).toDouble()
        val windKt = (6 + rng.nextInt(9)).toDouble()
        val calm = 3 + rng.nextInt(2)
        val peak = 6 + rng.nextInt(3)
        val tail = 3 + rng.nextInt(3)
        val phases = listOf(
            Phase(calm, 9.0, calm),
            Phase(peak, 6.0 + rng.nextInt(3) * 0.5, 5 + rng.nextInt(2)),
            Phase(0, 9.0, 0),
            Phase(tail, 6.0, 5),
        )
        val spawns = calm + peak + tail
        return StageDef(
            id = "daily_$dateKey", airportId = airport.id, number = 0, seed = rng.nextLong(), phases = phases,
            departureShare = ref.departureShare, classWeights = ref.classWeights, emergencyChance = 0.1,
            wind = Wind(windFrom, windKt), fog = ref.fog, night = rng.nextInt(10) < 3,
            closures = ref.closures, windShifts = ref.windShifts,
            goal = (spawns * 0.8).toInt(), scoreTarget = Campaign.target(spawns, 100.0),
        )
    }
}
