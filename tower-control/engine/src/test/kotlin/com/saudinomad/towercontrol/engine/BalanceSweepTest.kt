package com.saudinomad.towercontrol.engine

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Plays every stage exactly as the player gets it (same traffic), 12 times with a bot that thinks
 * at a different pace each time, so the result reflects the stage and not one lucky run.
 */
class BalanceSweepTest {
    private fun wins(s: StageDef): Int = (0 until PLAYS).count { k ->
        val e = GameEngine(SessionConfig(GameMode.CAMPAIGN, Campaign.airport(s.airportId), s))
        val bot = AutoPilot(e, cadenceTicks = 14 + k)
        while (!e.complete && !e.gameOver && e.tick < 900 * 60) {
            e.step()
            bot.update()
        }
        e.result().completed
    }

    @Test
    fun simpleBotWinsNearlyAlwaysAndRelaxedIsNoHarder() {
        val table = Campaign.allStages.parallelStream().map { Triple(it, wins(it), wins(Modes.relaxed(it))) }.toList()
        println(table.joinToString("\n") { (s, n, r) -> "%-13s normal %2d/%d relaxed %2d/%d".format(s.id, n, PLAYS, r, PLAYS) })
        for ((s, n, r) in table) {
            if (!s.hajj) assertTrue("${s.id}: $n/$PLAYS", n >= PLAYS * 3 / 4)
            assertTrue("${s.id} relaxed: $r/$PLAYS", r >= PLAYS * 5 / 6)
        }
        assertTrue(table.sumOf { it.third } >= table.sumOf { it.second })
    }

    private companion object {
        const val PLAYS = 12
    }
}
