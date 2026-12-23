package com.saudinomad.towercontrol.engine

/** Shared fixtures: a quiet one-runway airport and a stage with no scheduled traffic. */
object TestSupport {
    /** Vertical runway: end A (bottom) lands heading 360 ("36"), end B (top) heading 180 ("18"). */
    val airport = AirportDef(
        id = "test",
        backdrop = Backdrop.MADINAH,
        runways = listOf(RunwayDef("18/36", 500.0, 900.0, 0.0, 400.0, long = true)),
        helipads = listOf(HelipadDef(800.0, 400.0)),
        exits = listOf(ExitFix("N", 500.0, 20.0)),
    )

    fun stage(
        wind: Wind = Wind(0.0, 0.0),
        phases: List<Phase> = emptyList(),
        seed: Long = 42,
        closures: List<Closure> = emptyList(),
    ) = StageDef(
        id = "test_stage", airportId = "test", number = 1, seed = seed, phases = phases,
        classWeights = mapOf(AircraftClass.JET to 1), wind = wind, goal = 1, scoreTarget = 100,
        closures = closures,
    )

    fun engine(
        wind: Wind = Wind(0.0, 0.0),
        upgrades: Upgrades = Upgrades(),
        airport: AirportDef = this.airport,
        closures: List<Closure> = emptyList(),
    ) = GameEngine(SessionConfig(GameMode.CAMPAIGN, airport, stage(wind, closures = closures), upgrades)).also {
        it.autoComplete = false
    }

    fun runSeconds(e: GameEngine, seconds: Double, each: () -> Unit = {}) {
        val n = (seconds * Balance.TICK_HZ).toInt()
        repeat(n) {
            e.step()
            each()
        }
    }

    /** Straight-line path from (x0,y0) to (x1,y1). */
    fun line(x0: Double, y0: Double, x1: Double, y1: Double, vararg more: Double): PathBuffer {
        val p = PathBuffer()
        p.addRaw(x0, y0)
        p.addDrawn(x1, y1)
        var i = 0
        while (i + 1 < more.size) {
            p.addDrawn(more[i], more[i + 1])
            i += 2
        }
        return p
    }

    fun drain(e: GameEngine): List<GameEvent> = ArrayList<GameEvent>().also { e.drainEvents(it) }
}
