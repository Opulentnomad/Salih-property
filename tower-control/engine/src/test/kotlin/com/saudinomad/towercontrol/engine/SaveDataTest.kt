package com.saudinomad.towercontrol.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveDataTest {

    @Test
    fun roundTrip() {
        val s = SaveData(
            settings = Settings(language = "ar", sound = false, haptics = true, reduceFlashing = true),
            stages = mapOf("madinah_1" to StageRecord(best = 900, stars = 0b101, done = true, plays = 3)),
        )
        assertEquals(s, SaveCodec.decode(SaveCodec.encode(s)))
    }

    @Test
    fun blankFileGivesDefaults() {
        assertEquals(SaveData(), SaveCodec.decode(""))
    }

    @Test
    fun unknownFieldsFromNewerBuildsAreIgnored() {
        val text = """{"version":1,"settings":{"language":"en","futureThing":7},"stages":{},"brandNew":[1,2]}"""
        val s = SaveCodec.decode(text)
        assertEquals("en", s.settings.language)
    }

    @Test
    fun fileWithoutVersionIsTreatedAsV1() {
        val text = """{"stages":{"madinah_2":{"best":1200,"stars":3,"done":true}}}"""
        val s = SaveCodec.decode(text)
        assertEquals(1200, s.stages.getValue("madinah_2").best)
        assertEquals(SaveCodec.CURRENT_VERSION, s.version)
    }

    @Test
    fun resultsMergeWithoutLosingStars() {
        val first = result("madinah_1", score = 800, bits = 0b101)
        val (s1, new1) = Progression.applyResult(SaveData(), first)
        assertEquals(2, new1)
        val worse = result("madinah_1", score = 300, bits = 0b011)
        val (s2, new2) = Progression.applyResult(s1, worse)
        assertEquals(1, new2)
        val rec = s2.stages.getValue("madinah_1")
        assertEquals(800, rec.best)
        assertEquals(0b111, rec.stars)
        assertEquals(2, rec.plays)
    }

    @Test
    fun stagesUnlockInOrder() {
        val stages = Campaign.stages("madinah")
        var save = SaveData()
        assertTrue(Progression.stageUnlocked(save, stages[0]))
        assertFalse(Progression.stageUnlocked(save, stages[1]))
        save = Progression.applyResult(save, result(stages[0].id, 500, 1)).first
        assertTrue(Progression.stageUnlocked(save, stages[1]))
    }

    private fun result(id: String, score: Int, bits: Int) = StageResult(
        stageId = id, airportId = "madinah", mode = GameMode.CAMPAIGN, completed = bits and 1 == 1, gameOver = false,
        score = score, movements = 5, goal = 5, landings = 5, departures = 0, landingPoints = 0, departurePoints = 0,
        comboBonus = 0, priorityBonus = 0, bestCombo = 5, strikes = emptyList(), diverted = 0, cancelled = 0,
        durationSec = 100.0, starBits = bits, scoreTarget = 500,
    )
}
