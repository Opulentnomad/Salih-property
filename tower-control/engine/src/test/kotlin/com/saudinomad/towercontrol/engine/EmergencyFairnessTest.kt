package com.saudinomad.towercontrol.engine

import org.junit.Assert.assertTrue
import org.junit.Test

/** An emergency must always be savable: any class, any airport, from anywhere on the field. */
class EmergencyFairnessTest {
    private val spots = listOf(
        60.0 to 60.0, 500.0 to 60.0, 940.0 to 60.0, 60.0 to 880.0, 940.0 to 880.0,
        60.0 to 1700.0, 500.0 to 1700.0, 940.0 to 1700.0,
    )

    @Test
    fun loneEmergencyCanBeSavedEvenWithASlowReaction() {
        var total = 0
        val lost = ArrayList<String>()
        for (stage in Campaign.allStages) for (cls in stage.classWeights.keys) for ((x, y) in spots) for (late in listOf(false, true)) {
            val quiet = StageDef(
                stage.id, stage.airportId, 1, 1, emptyList(), classWeights = stage.classWeights, wind = stage.wind,
                goal = 1, scoreTarget = 1, speedFactor = stage.speedFactor, fuelFactor = stage.fuelFactor,
            )
            val airport = Campaign.airport(stage.airportId)
            val e = GameEngine(SessionConfig(GameMode.CAMPAIGN, airport, quiet)).also { it.autoComplete = false }
            val a = e.spawnForTest(cls, x, y, Geo.headingOf(airport.centerX - x, airport.centerY - y), emergency = !late)
            if (late) {
                // Declared in flight, after most of the fuel is already gone.
                a.fuel = a.fuelMax * 0.35
                a.emergencyDeclareAt = 0.0
            }
            val bot = AutoPilot(e)
            while (e.landings == 0 && e.strikes.isEmpty() && e.tick < 200 * 60) {
                e.step()
                if (e.time > REACTION) bot.update()
            }
            total++
            if (e.landings == 0) lost += "${stage.id}/$cls from ($x, $y) late=$late strike=${e.strikes.size} t=${e.time.toInt()} at ${a.x.toInt()},${a.y.toInt()} ${a.pathKind}"
        }
        println("EMERGENCY lost ${lost.size} of $total: ${lost.take(10)}")
        assertTrue("lost ${lost.size} of $total", lost.isEmpty())
    }

    private companion object {
        const val REACTION = 4.0
    }
}
