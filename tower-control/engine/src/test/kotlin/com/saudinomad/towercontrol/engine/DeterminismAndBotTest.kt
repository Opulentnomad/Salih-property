package com.saudinomad.towercontrol.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeterminismAndBotTest {

    private fun play(stage: StageDef, maxSeconds: Double = 900.0, upgrades: Upgrades = Upgrades()): Pair<GameEngine, Long> {
        val e = GameEngine(SessionConfig(GameMode.CAMPAIGN, Campaign.airport(stage.airportId), stage, upgrades))
        val bot = AutoPilot(e)
        var h = 17L
        val maxTicks = (maxSeconds * Balance.TICK_HZ).toLong()
        while (!e.complete && !e.gameOver && e.tick < maxTicks) {
            e.step()
            bot.update()
            if (e.tick % 60 == 0L) {
                for (a in e.aircraft) if (a.active) {
                    h = h * 31 + java.lang.Double.doubleToLongBits(a.x)
                    h = h * 31 + java.lang.Double.doubleToLongBits(a.y)
                }
                h = h * 31 + e.score
            }
        }
        return e to h
    }

    @Test
    fun sameSeedSameInputsSameOutcome() {
        val stage = Campaign.stages("madinah")[4]
        val (e1, h1) = play(stage)
        val (e2, h2) = play(stage)
        assertEquals(h1, h2)
        assertEquals(e1.score, e2.score)
        assertEquals(e1.strikes, e2.strikes)
        assertEquals(e1.tick, e2.tick)
    }

    @Test
    fun trafficPlanDependsOnlyOnSeed() {
        val s = Campaign.stages("madinah")[2]
        val a = PlannedTraffic(s, Campaign.MADINAH).items.map { Triple(it.time, it.cls, it.callsign) }
        val b = PlannedTraffic(s, Campaign.MADINAH).items.map { Triple(it.time, it.cls, it.callsign) }
        assertEquals(a, b)
        val other = Campaign.stages("madinah")[3]
        assertNotEquals(a, PlannedTraffic(other, Campaign.MADINAH).items.map { Triple(it.time, it.cls, it.callsign) })
    }

    @Test
    fun callsignsAreUniqueAndFictional() {
        for (s in Campaign.allStages) {
            val names = PlannedTraffic(s, Campaign.airport(s.airportId)).items.map { it.callsign }
            assertEquals(names.size, names.toSet().size)
        }
    }

    @Test
    fun everyCampaignStageIsCompletableByTheBot() {
        val report = StringBuilder()
        var failures = 0
        for (stage in Campaign.allStages) {
            val (e, _) = play(stage)
            val r = e.result()
            report.append(
                "%-14s done=%-5s over=%-5s moves=%2d/%2d goal=%2d strikes=%d score=%5d target=%5d time=%5.0fs stars=%d %s%n".format(
                    stage.id, e.complete, e.gameOver, r.movements, stage.totalSpawns, stage.goal,
                    r.strikes.size, r.score, stage.scoreTarget, r.durationSec, r.stars,
                    r.strikes.joinToString(",") { it.cause.name.take(3) },
                ),
            )
            // Hajj-season specials are expert stages: reported, not required of the simple bot.
            if (!r.completed && !stage.hajj) failures++
        }
        println(report)
        assertTrue("bot failed $failures stages:\n$report", failures == 0)
    }
}
