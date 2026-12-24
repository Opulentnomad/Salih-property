package com.saudinomad.towercontrol.engine

import org.junit.Assert.assertTrue
import org.junit.Test

/** Plays every stage with 12 different traffic seeds, so balance never hinges on one lucky run. */
class BalanceSweepTest {
    private fun wins(s: StageDef): Int = (0 until SEEDS).count { k ->
        val variant = StageDef(
            s.id, s.airportId, s.number, s.seed + k * 7717L, s.phases, s.departureShare, s.classWeights, s.emergencyChance,
            s.wind, s.windShifts, s.fog, s.night, s.closures, s.goal, s.scoreTarget, s.speedFactor, s.fuelFactor, s.tutorial, s.hajj,
        )
        val e = GameEngine(SessionConfig(GameMode.CAMPAIGN, Campaign.airport(s.airportId), variant))
        val bot = AutoPilot(e)
        while (!e.complete && !e.gameOver && e.tick < 900 * 60) {
            e.step()
            bot.update()
        }
        e.result().completed
    }

    @Test
    fun simpleBotWinsEveryRegularStageAtLeastHalfTheTime() {
        val table = Campaign.allStages.parallelStream().map { it to wins(it) }.toList()
        println(table.joinToString("\n") { (s, w) -> "%-13s %2d/%d".format(s.id, w, SEEDS) })
        for ((s, w) in table) if (!s.hajj) assertTrue("${s.id}: $w/$SEEDS", w >= SEEDS / 2)
    }

    private companion object {
        const val SEEDS = 12
    }
}
