package com.saudinomad.towercontrol.engine

/**
 * Data-driven campaign: airports and their stages. Adding a stage = adding data here.
 * Each airport introduces exactly one new element (see README "Campaign").
 */
object Campaign {
    private val J = AircraftClass.JET
    private val L = AircraftClass.LIGHT
    private val H = AircraftClass.HEAVY
    private val C = AircraftClass.HELI
    private val R = AircraftClass.REGIONAL
    private val S = AircraftClass.SUPER

    /** Compact stage builder: goal defaults to ~80% of the planned traffic. */
    private fun st(
        airport: String,
        n: Int,
        phases: List<Phase>,
        weights: Map<AircraftClass, Int>,
        wind: Wind,
        goalShare: Double = 0.8,
        departures: Double = 0.0,
        emergencies: Double = 0.0,
        shifts: List<WindShift> = emptyList(),
        fog: List<FogKey> = emptyList(),
        night: Boolean = false,
        closures: List<Closure> = emptyList(),
        speed: Double = 1.0,
        fuel: Double = 1.0,
        hajj: Boolean = false,
        seedShift: Long = 0,
    ): StageDef {
        val id = if (hajj) "${airport}_hajj" else "${airport}_$n"
        val spawns = phases.sumOf { it.count }
        return StageDef(
            id = id, airportId = airport, number = n, seed = Rng.hash(id) + seedShift, phases = phases,
            departureShare = departures, classWeights = weights, emergencyChance = emergencies,
            wind = wind, windShifts = shifts, fog = fog, night = night, closures = closures,
            goal = maxOf(1, (spawns * goalShare).toInt()), scoreTarget = target(spawns, 100.0),
            speedFactor = speed, fuelFactor = fuel, hajj = hajj,
        )
    }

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
            classWeights = mapOf(J to 4, R to 3, L to 2), wind = Wind(350.0, 9.0),
            goal = 8, scoreTarget = target(9, 93.0), speedFactor = 0.9, fuelFactor = 1.2,
        ),
        StageDef(
            id = "madinah_3", airportId = "madinah", number = 3, seed = Rng.hash("madinah_3"),
            phases = listOf(Phase(3, 10.0, 3), Phase(5, 6.5, 5), Phase(0, 10.0, 0), Phase(2, 7.0, 4)),
            classWeights = mapOf(J to 4, R to 2, L to 2, H to 2), wind = Wind(160.0, 7.0), night = true,
            goal = 8, scoreTarget = target(10, 93.0), speedFactor = 0.95, fuelFactor = 1.15,
        ),
        StageDef(
            id = "madinah_4", airportId = "madinah", number = 4, seed = Rng.hash("madinah_4"),
            phases = listOf(Phase(3, 9.0, 3), Phase(5, 6.0, 5), Phase(0, 10.0, 0), Phase(4, 6.0, 5)),
            classWeights = mapOf(J to 4, R to 2, L to 2, H to 2), emergencyChance = 0.1, wind = Wind(330.0, 11.0),
            goal = 9, scoreTarget = target(12, 93.0),
        ),
        StageDef(
            id = "madinah_5", airportId = "madinah", number = 5, seed = Rng.hash("madinah_5"),
            phases = listOf(Phase(3, 8.0, 3), Phase(6, 5.5, 6), Phase(0, 9.0, 0), Phase(5, 5.5, 6)),
            classWeights = mapOf(J to 4, R to 2, L to 1, H to 2, S to 2), emergencyChance = 0.12, wind = Wind(185.0, 8.0),
            goal = 11, scoreTarget = target(14, 94.0),
        ),
    )

    private fun madinahHajj() = st(
        "madinah", 6, listOf(Phase(4, 6.5, 4), Phase(7, 5.2, 5), Phase(0, 10.0, 0), Phase(7, 5.2, 5)),
        mapOf(J to 4, R to 1, H to 3, S to 3), Wind(345.0, 9.0), goalShare = 0.78, emergencies = 0.08, fuel = 1.25, hajj = true,
    )

    // --- Taif: crosswinds and mountain no-fly zones --------------------------------------
    val TAIF = AirportDef(
        id = "taif",
        backdrop = Backdrop.TAIF,
        runways = listOf(RunwayDef("16/34", cx = 500.0, cy = 980.0, headingA = 340.0, length = 470.0, long = true)),
        noFly = listOf(
            NoFlyZone(165.0, 560.0, 105.0), NoFlyZone(830.0, 1330.0, 115.0),
            NoFlyZone(190.0, 1470.0, 85.0), NoFlyZone(845.0, 400.0, 90.0),
        ),
        centerX = 500.0, centerY = 980.0,
    )

    private fun taif() = listOf(
        st("taif", 1, listOf(Phase(3, 11.0, 3), Phase(5, 8.0, 4)), mapOf(J to 4, R to 3, L to 2), Wind(260.0, 12.0), fuel = 1.15),
        st("taif", 2, listOf(Phase(3, 10.0, 3), Phase(5, 7.0, 4), Phase(0, 10.0, 0), Phase(2, 7.0, 4)), mapOf(J to 4, R to 3, L to 2), Wind(70.0, 14.0), fuel = 1.1),
        st("taif", 3, listOf(Phase(3, 9.0, 3), Phase(6, 6.5, 5), Phase(0, 10.0, 0), Phase(2, 6.5, 4)), mapOf(J to 4, R to 3, L to 3), Wind(250.0, 16.0), emergencies = 0.08),
        st("taif", 4, listOf(Phase(3, 8.5, 3), Phase(6, 6.0, 5), Phase(0, 9.0, 0), Phase(3, 6.0, 5)), mapOf(J to 4, R to 3, L to 2, H to 1), Wind(300.0, 15.0), emergencies = 0.1, fuel = 1.15, night = true),
        st("taif", 5, listOf(Phase(4, 8.0, 4), Phase(7, 5.5, 6), Phase(0, 9.0, 0), Phase(3, 5.5, 5)), mapOf(J to 4, R to 3, L to 2, H to 2), Wind(100.0, 17.0), emergencies = 0.1),
    )

    // --- Abha: fog shrinks the radar picture ---------------------------------------------
    val ABHA = AirportDef(
        id = "abha",
        backdrop = Backdrop.ABHA,
        runways = listOf(RunwayDef("13/31", cx = 500.0, cy = 900.0, headingA = 310.0, length = 460.0, long = true)),
        centerX = 500.0, centerY = 900.0,
    )

    private fun fog(vararg k: Pair<Double, Double>) = k.map { FogKey(it.first, it.second) }

    private fun abha() = listOf(
        st("abha", 1, listOf(Phase(3, 11.0, 3), Phase(5, 8.0, 4)), mapOf(J to 4, R to 3, L to 2), Wind(300.0, 8.0),
            fog = fog(0.0 to 720.0, 60.0 to 620.0, 120.0 to 680.0), fuel = 1.15),
        st("abha", 2, listOf(Phase(3, 10.0, 3), Phase(5, 7.5, 4), Phase(0, 9.0, 0), Phase(2, 7.0, 4)), mapOf(J to 4, R to 3, L to 2), Wind(120.0, 9.0),
            fog = fog(0.0 to 640.0, 70.0 to 540.0, 130.0 to 600.0), fuel = 1.1),
        st("abha", 3, listOf(Phase(3, 9.0, 3), Phase(6, 7.0, 5), Phase(0, 9.0, 0), Phase(2, 6.5, 4)), mapOf(J to 4, R to 3, L to 3), Wind(310.0, 10.0),
            fog = fog(0.0 to 600.0, 80.0 to 480.0, 140.0 to 560.0), night = true, emergencies = 0.08),
        st("abha", 4, listOf(Phase(3, 8.5, 3), Phase(6, 6.5, 5), Phase(0, 9.0, 0), Phase(3, 6.0, 5)), mapOf(J to 4, R to 3, L to 2, H to 1), Wind(290.0, 11.0),
            fog = fog(0.0 to 560.0, 60.0 to 460.0, 150.0 to 520.0), emergencies = 0.1),
        st("abha", 5, listOf(Phase(4, 8.0, 4), Phase(7, 6.0, 6), Phase(0, 9.0, 0), Phase(3, 5.5, 5)), mapOf(J to 4, R to 3, L to 2, H to 2), Wind(130.0, 12.0),
            fog = fog(0.0 to 540.0, 70.0 to 440.0, 160.0 to 500.0), night = true, emergencies = 0.1),
    )

    // --- Jeddah: two runways, cargo heavies, departures, sea backdrop -------------------
    val JEDDAH = AirportDef(
        id = "jeddah",
        backdrop = Backdrop.JEDDAH,
        runways = listOf(
            RunwayDef("16R/34L", cx = 400.0, cy = 960.0, headingA = 340.0, length = 540.0, long = true, suffixA = "L", suffixB = "R"),
            RunwayDef("16L/34R", cx = 660.0, cy = 980.0, headingA = 340.0, length = 400.0, long = false, suffixA = "R", suffixB = "L"),
        ),
        exits = listOf(ExitFix("N", 560.0, 28.0), ExitFix("E", 972.0, 640.0), ExitFix("S", 640.0, 1732.0)),
        centerX = 530.0, centerY = 960.0,
    )

    private fun jeddah() = listOf(
        st("jeddah", 1, listOf(Phase(3, 10.0, 3), Phase(5, 8.0, 4), Phase(0, 8.0, 0), Phase(2, 8.0, 4)), mapOf(J to 5, R to 2, L to 1, H to 2), Wind(330.0, 9.0),
            departures = 0.3, fuel = 1.15),
        st("jeddah", 2, listOf(Phase(4, 9.0, 4), Phase(6, 7.0, 5), Phase(0, 9.0, 0), Phase(2, 7.0, 4)), mapOf(J to 5, R to 2, H to 3, S to 1), Wind(160.0, 10.0),
            departures = 0.35, fuel = 1.1),
        st("jeddah", 3, listOf(Phase(4, 8.5, 4), Phase(7, 6.5, 6), Phase(0, 9.0, 0), Phase(3, 6.5, 5)), mapOf(J to 5, R to 2, L to 1, H to 3, S to 1), Wind(340.0, 11.0),
            departures = 0.38, seedShift = 7717, emergencies = 0.06, night = true),
        st("jeddah", 4, listOf(Phase(4, 8.0, 4), Phase(7, 6.0, 6), Phase(0, 9.0, 0), Phase(4, 6.0, 6)), mapOf(J to 5, R to 2, L to 1, H to 3, S to 2), Wind(320.0, 12.0),
            departures = 0.4, emergencies = 0.08),
        st("jeddah", 5, listOf(Phase(4, 7.5, 5), Phase(8, 5.5, 7), Phase(0, 8.0, 0), Phase(4, 5.5, 6)), mapOf(J to 5, R to 2, L to 1, H to 3, S to 2), Wind(150.0, 12.0),
            departures = 0.4, emergencies = 0.08),
    )

    private fun jeddahHajj() = st(
        "jeddah", 6, listOf(Phase(5, 6.0, 5), Phase(8, 4.8, 7), Phase(0, 9.0, 0), Phase(7, 4.8, 7)),
        mapOf(J to 4, R to 1, H to 4, S to 3), Wind(330.0, 10.0), goalShare = 0.78, departures = 0.35, emergencies = 0.1, fuel = 1.1, hajj = true,
    )

    // --- Dammam: helicopters, helipads, more emergencies ---------------------------------
    val DAMMAM = AirportDef(
        id = "dammam",
        backdrop = Backdrop.DAMMAM,
        runways = listOf(RunwayDef("16/34", cx = 520.0, cy = 980.0, headingA = 340.0, length = 520.0, long = true)),
        helipads = listOf(HelipadDef(220.0, 640.0), HelipadDef(260.0, 1300.0)),
        exits = listOf(ExitFix("N", 520.0, 28.0), ExitFix("W", 28.0, 980.0)),
        centerX = 520.0, centerY = 960.0,
    )

    private fun dammam() = listOf(
        st("dammam", 1, listOf(Phase(3, 10.0, 3), Phase(5, 8.0, 4), Phase(0, 8.0, 0), Phase(2, 8.0, 4)), mapOf(J to 4, R to 2, L to 1, C to 3), Wind(320.0, 10.0),
            departures = 0.2, emergencies = 0.15, fuel = 1.15),
        st("dammam", 2, listOf(Phase(4, 9.0, 4), Phase(6, 7.0, 5), Phase(0, 9.0, 0), Phase(2, 7.0, 4)), mapOf(J to 4, R to 2, L to 1, H to 1, C to 3), Wind(150.0, 11.0),
            departures = 0.25, emergencies = 0.18, fuel = 1.1),
        st("dammam", 3, listOf(Phase(4, 8.5, 4), Phase(7, 6.5, 6), Phase(0, 9.0, 0), Phase(3, 6.5, 5)), mapOf(J to 4, R to 2, L to 1, H to 2, C to 3), Wind(340.0, 12.0),
            departures = 0.25, emergencies = 0.2, night = true),
        st("dammam", 4, listOf(Phase(4, 8.0, 4), Phase(7, 6.0, 6), Phase(0, 9.0, 0), Phase(4, 6.0, 6)), mapOf(J to 4, R to 2, L to 1, H to 2, S to 1, C to 4), Wind(310.0, 13.0),
            departures = 0.3, emergencies = 0.22),
        st("dammam", 5, listOf(Phase(5, 7.5, 5), Phase(8, 6.0, 6), Phase(0, 8.0, 0), Phase(4, 5.5, 6)), mapOf(J to 4, R to 2, L to 1, H to 2, S to 1, C to 4), Wind(160.0, 13.0),
            departures = 0.3, emergencies = 0.22, fuel = 1.15, seedShift = 15434),
    )

    // --- Riyadh: everything combined, crossing runways, shifting wind --------------------
    val RIYADH = AirportDef(
        id = "riyadh",
        backdrop = Backdrop.RIYADH,
        runways = listOf(
            RunwayDef("15/33", cx = 520.0, cy = 920.0, headingA = 330.0, length = 540.0, long = true),
            RunwayDef("03/21", cx = 470.0, cy = 1000.0, headingA = 30.0, length = 400.0, long = false),
        ),
        helipads = listOf(HelipadDef(830.0, 1380.0)),
        exits = listOf(ExitFix("N", 500.0, 28.0), ExitFix("E", 972.0, 820.0), ExitFix("S", 500.0, 1732.0), ExitFix("W", 28.0, 700.0)),
        centerX = 500.0, centerY = 960.0,
    )

    private fun riyadh() = listOf(
        st("riyadh", 1, listOf(Phase(4, 9.0, 4), Phase(6, 7.5, 5), Phase(0, 9.0, 0), Phase(2, 7.0, 4)), mapOf(J to 4, R to 2, L to 1, H to 2, S to 1, C to 1), Wind(330.0, 10.0),
            departures = 0.3, emergencies = 0.1, shifts = listOf(WindShift(75.0, Wind(20.0, 12.0))), fuel = 1.1),
        st("riyadh", 2, listOf(Phase(4, 8.5, 4), Phase(7, 7.0, 6), Phase(0, 9.0, 0), Phase(3, 6.5, 5)), mapOf(J to 4, R to 2, L to 1, H to 2, S to 1, C to 2), Wind(30.0, 11.0),
            departures = 0.32, emergencies = 0.12, shifts = listOf(WindShift(70.0, Wind(150.0, 12.0)))),
        st("riyadh", 3, listOf(Phase(4, 8.0, 4), Phase(7, 6.5, 6), Phase(0, 9.0, 0), Phase(4, 6.0, 6)), mapOf(J to 4, R to 2, L to 1, H to 2, S to 2, C to 2), Wind(150.0, 12.0),
            departures = 0.35, emergencies = 0.12, night = true, closures = listOf(Closure(1, 60.0, 110.0)),
            shifts = listOf(WindShift(95.0, Wind(330.0, 12.0)))),
        st("riyadh", 4, listOf(Phase(5, 7.5, 5), Phase(8, 6.0, 7), Phase(0, 8.0, 0), Phase(4, 5.5, 6)), mapOf(J to 4, R to 2, L to 1, H to 2, S to 2, C to 2), Wind(330.0, 13.0),
            departures = 0.35, emergencies = 0.14, closures = listOf(Closure(0, 80.0, 120.0)),
            shifts = listOf(WindShift(55.0, Wind(30.0, 13.0)), WindShift(125.0, Wind(330.0, 11.0)))),
        st("riyadh", 5, listOf(Phase(5, 7.0, 5), Phase(9, 5.2, 8), Phase(0, 8.0, 0), Phase(5, 5.0, 7)), mapOf(J to 4, R to 2, L to 1, H to 2, S to 2, C to 2), Wind(210.0, 13.0),
            departures = 0.38, seedShift = 7717, emergencies = 0.15, night = true, closures = listOf(Closure(1, 70.0, 115.0)),
            shifts = listOf(WindShift(60.0, Wind(150.0, 14.0)), WindShift(130.0, Wind(330.0, 12.0)))),
    )

    val airports: List<AirportDef> = listOf(MADINAH, TAIF, ABHA, JEDDAH, DAMMAM, RIYADH)

    private val stagesByAirport: Map<String, List<StageDef>> = mapOf(
        "madinah" to madinah() + madinahHajj(),
        "taif" to taif(),
        "abha" to abha(),
        "jeddah" to jeddah() + jeddahHajj(),
        "dammam" to dammam(),
        "riyadh" to riyadh(),
    )

    fun airport(id: String): AirportDef = airports.first { it.id == id }

    /** Regular campaign stages (1..5) of an airport. */
    fun stages(airportId: String): List<StageDef> = stagesByAirport[airportId].orEmpty().filter { !it.hajj }

    fun hajjStage(airportId: String): StageDef? = stagesByAirport[airportId].orEmpty().firstOrNull { it.hajj }

    fun stage(id: String): StageDef? = stagesByAirport.values.flatten().firstOrNull { it.id == id }

    val allStages: List<StageDef> get() = stagesByAirport.values.flatten()
}
