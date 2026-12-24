package com.saudinomad.towercontrol.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModesTest {
    private fun plan(s: StageDef) =
        PlannedTraffic(s, Campaign.airport(s.airportId)).items.map { listOf(it.time, it.cls, it.role, it.callsign, it.edgeU, it.emergencyDelay) }

    @Test
    fun dailyIsIdenticalForTheSameDate() {
        val a = Modes.dailyStage("2026-12-24")
        val b = Modes.dailyStage("2026-12-24")
        assertEquals(a.airportId, b.airportId)
        assertEquals(a.wind, b.wind)
        assertEquals(a.seed, b.seed)
        assertEquals(plan(a), plan(b))
    }

    @Test
    fun dailyDiffersBetweenDates() {
        val days = (1..20).map { Modes.dailyStage("2027-01-%02d".format(it)) }
        assertTrue(days.map { it.seed }.toSet().size == 20)
        assertTrue("several airports over 20 days", days.map { it.airportId }.toSet().size >= 3)
        assertNotEquals(plan(days[0]), plan(days[1]))
    }

    @Test
    fun dailySeedIsAPureFunctionOfTheDateText() {
        // Golden value: if this changes, every player's daily challenge changes too.
        assertEquals(Modes.dailySeed("2026-12-24"), Rng.hash("tower-control-daily-2026-12-24"))
    }

    @Test
    fun dailyRunIsPlayable() {
        val s = Modes.dailyStage("2026-12-24")
        val e = GameEngine(SessionConfig(GameMode.DAILY, Campaign.airport(s.airportId), s))
        val bot = AutoPilot(e)
        while (!e.complete && !e.gameOver && e.tick < 900 * 60) {
            e.step()
            bot.update()
        }
        assertTrue(e.complete || e.gameOver)
    }

    @Test
    fun endlessEscalatesAndEndsOnlyByStrikes() {
        val s = Modes.endlessStage("madinah", 7)
        val src = EndlessTraffic(s, Campaign.MADINAH)
        val items = (0 until 120).map { src.peek()!!.also { src.pop() } }
        val early = items[5].time - items[4].time
        val late = items[119].time - items[118].time
        assertTrue("intervals shrink: $early -> $late", late < early)
        assertTrue(items.last().maxActive > items.first().maxActive)
        val e = GameEngine(SessionConfig(GameMode.ENDLESS, Campaign.MADINAH, s))
        repeat(120 * 60) { e.step() }
        assertTrue(!e.complete)
    }

    @Test
    fun endlessLeaderboardKeepsBestAndRecordsUpgradeLevel() {
        var save = SaveData(upgrades = Upgrades(1, 2, 0))
        var rank: Int? = null
        for (sc in listOf(500, 1500, 900)) {
            val r = Progression.recordEndless(save, result(sc, GameMode.ENDLESS), "2026-12-24")
            save = r.first
            rank = r.second
        }
        assertEquals(listOf(1500, 900, 500), save.endless.map { it.score })
        assertEquals(2, rank)
        assertEquals(3, save.endless[0].upgradeLevel)
        assertEquals("madinah", save.endless[0].airportId)
    }

    @Test
    fun dailyStreakCountsConsecutiveDays() {
        var s = SaveData()
        s = Progression.recordDaily(s, result(800, GameMode.DAILY), "2026-12-22", "2026-12-21")
        s = Progression.recordDaily(s, result(600, GameMode.DAILY), "2026-12-23", "2026-12-22")
        s = Progression.recordDaily(s, result(900, GameMode.DAILY), "2026-12-23", "2026-12-22") // replay same day
        assertEquals(2, s.dailyStreak)
        assertEquals(900, s.dailyBest["2026-12-23"])
        s = Progression.recordDaily(s, result(100, GameMode.DAILY), "2026-12-26", "2026-12-25") // gap
        assertEquals(1, s.dailyStreak)
        assertEquals(2, s.dailyBestStreak)
    }

    @Test
    fun v2SaveMigratesToV3() {
        val v2 = """{"version":2,"stages":{"taif_1":{"best":1000,"stars":3,"done":true,"plays":1}},
            "upgrades":{"reserveFuel":1,"radar":0,"lighting":2},"points":5,"pointsEarned":9}"""
        val s = SaveCodec.decode(v2)
        assertEquals(3, s.version)
        assertEquals(Upgrades(1, 0, 2), s.upgrades)
        assertEquals(5, s.points)
        assertTrue(s.endless.isEmpty())
        assertEquals(0, s.dailyStreak)
    }

    private fun result(score: Int, mode: GameMode) = StageResult(
        "x", "madinah", mode, true, false, score, 5, 5, 5, 0, 0, 0, 0, 0, 5, emptyList(), 0, 0, 100.0, 1, 100,
    )
}
