package com.saudinomad.towercontrol.engine

/**
 * Data-driven campaign: airports and their stages. Adding a stage = adding data here.
 * Each airport introduces exactly one new element (see README "Campaign").
 */
object Campaign {
    private val J = AircraftClass.JET
    private val L = AircraftClass.LIGHT

    /** Rough score target: [share] of a flawless run of [spawns] movements worth [avg] points. */
    fun target(spawns: Int, avg: Double, share: Double = 0.72): Int {
        var sum = 0.0
        for (i in 0 until spawns) sum += avg * (1 + Balance.COMBO_STEP * minOf(i, Balance.COMBO_MAX_STEPS))
        return ((sum * share) / 50.0).toInt() * 50
    }

    // --- Madinah: basics, one runway, calm traffic, interactive tutorial ---------------
    val MADINAH = AirportDef(
        id = "madinah",
        backdrop = Backdrop.MADINAH,
        runways = listOf(RunwayDef("17/35", cx = 500.0, cy = 960.0, headingA = 350.0, length = 480.0, long = true)),
        centerX = 500.0,
        centerY = 930.0,
    )

    private fun madinah(): List<StageDef> = listOf(
        StageDef(
            id = "madinah_1", airportId = "madinah", number = 1, seed = Rng.hash("madinah_1"),
            phases = listOf(Phase(1, 4.0, 1), Phase(2, 10.0, 2), Phase(3, 12.0, 3)),
            classWeights = mapOf(J to 6, L to 2), wind = Wind(340.0, 6.0),
            goal = 5, scoreTarget = target(6, 95.0, 0.7), speedFactor = 0.85, fuelFactor = 1.3, tutorial = true,
        ),
        StageDef(
            id = "madinah_2", airportId = "madinah", number = 2, seed = Rng.hash("madinah_2"),
            phases = listOf(Phase(3, 11.0, 3), Phase(4, 7.5, 4), Phase(0, 12.0, 0), Phase(2, 7.0, 4)),
            classWeights = mapOf(J to 6, L to 3), wind = Wind(350.0, 9.0),
            goal = 8, scoreTarget = target(9, 93.0), speedFactor = 0.9, fuelFactor = 1.2,
        ),
        StageDef(
            id = "madinah_3", airportId = "madinah", number = 3, seed = Rng.hash("madinah_3"),
            phases = listOf(Phase(3, 10.0, 3), Phase(5, 6.5, 5), Phase(0, 10.0, 0), Phase(2, 7.0, 4)),
            classWeights = mapOf(J to 6, L to 3), wind = Wind(160.0, 7.0), night = true,
            goal = 8, scoreTarget = target(10, 93.0), speedFactor = 0.95, fuelFactor = 1.15,
        ),
        StageDef(
            id = "madinah_4", airportId = "madinah", number = 4, seed = Rng.hash("madinah_4"),
            phases = listOf(Phase(3, 9.0, 3), Phase(5, 6.0, 5), Phase(0, 10.0, 0), Phase(4, 6.0, 5)),
            classWeights = mapOf(J to 6, L to 3), emergencyChance = 0.1, wind = Wind(330.0, 11.0),
            goal = 9, scoreTarget = target(12, 93.0),
        ),
        StageDef(
            id = "madinah_5", airportId = "madinah", number = 5, seed = Rng.hash("madinah_5"),
            phases = listOf(Phase(3, 8.0, 3), Phase(6, 5.5, 6), Phase(0, 9.0, 0), Phase(5, 5.5, 6)),
            classWeights = mapOf(J to 7, L to 3), emergencyChance = 0.12, wind = Wind(185.0, 8.0),
            goal = 11, scoreTarget = target(14, 94.0),
        ),
    )

    val airports: List<AirportDef> = listOf(MADINAH)

    private val stagesByAirport: Map<String, List<StageDef>> = mapOf(
        "madinah" to madinah(),
    )

    fun airport(id: String): AirportDef = airports.first { it.id == id }

    /** Regular campaign stages (1..5) of an airport. */
    fun stages(airportId: String): List<StageDef> = stagesByAirport[airportId].orEmpty().filter { !it.hajj }

    fun hajjStage(airportId: String): StageDef? = stagesByAirport[airportId].orEmpty().firstOrNull { it.hajj }

    fun stage(id: String): StageDef? = stagesByAirport.values.flatten().firstOrNull { it.id == id }

    val allStages: List<StageDef> get() = stagesByAirport.values.flatten()
}
