package com.saudinomad.towercontrol.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The sky grows to fill any screen; every shape must stay as fair as the base field. */
class ScreenShapesTest {
    private class Shape(val name: String, val padX: Double, val padY: Double) {
        fun apply(e: GameEngine) = e.setBounds(-padX, -padY, Balance.FIELD_W + padX, Balance.FIELD_H + padY)
    }

    private val shapes = listOf(
        Shape("phone", 0.0, 110.0), Shape("cover", 0.0, 290.0), Shape("unfolded", 305.0, 0.0), Shape("landscape", 790.0, 0.0),
    )

    @Test
    fun everyRegularStageIsPlayableOnEveryScreenShape() {
        val plays = 6
        val jobs = shapes.flatMap { sh -> Campaign.allStages.filter { !it.hajj }.map { sh to it } }
        val table = jobs.parallelStream().map { (sh, s) ->
            Triple(sh.name, s.id, (0 until plays).count { k ->
                val e = GameEngine(SessionConfig(GameMode.CAMPAIGN, Campaign.airport(s.airportId), s))
                sh.apply(e)
                val bot = AutoPilot(e, 15 + 2 * k)
                while (!e.complete && !e.gameOver && e.tick < 900 * 60) {
                    e.step()
                    bot.update()
                }
                e.result().completed
            })
        }.toList()
        for ((name, rows) in table.groupBy { it.first }) {
            println("SHAPE $name ${rows.sumOf { it.third }}/${rows.size * plays} weak=${rows.filter { it.third < plays - 1 }.map { it.second + ":" + it.third }}")
        }
        for ((name, id, w) in table) assertTrue("$name $id $w/$plays", w >= plays / 3)
        for ((name, rows) in table.groupBy { it.first }) assertTrue(name, rows.sumOf { it.third } >= rows.size * plays * 19 / 20)
    }

    @Test
    fun arrivalsEnterAndDeparturesLeaveAtTheRealScreenEdge() {
        val s = Campaign.stage("jeddah_4")!!
        val e = GameEngine(SessionConfig(GameMode.CAMPAIGN, Campaign.JEDDAH, s))
        assertTrue(shapes[2].apply(e))
        assertFalse("same bounds change nothing", shapes[2].apply(e))
        assertEquals(Balance.FIELD_W + 305 - 28, e.exits.first { it.label == "E" }.x, 1e-6)
        val bot = AutoPilot(e)
        val seen = HashSet<Int>()
        while (!e.complete && !e.gameOver) {
            e.step()
            bot.update()
            for (a in e.aircraft) if (a.active && a.role == Role.ARRIVAL && seen.add(a.id)) {
                assertTrue(a.spawnX < e.minX || a.spawnX > e.maxX || a.spawnY < e.minY || a.spawnY > e.maxY)
            }
        }
        assertTrue(e.departures > 0)
    }

    @Test
    fun foldingAndUnfoldingMidGameKeepsTheShiftPlayable() {
        val s = Campaign.stage("jeddah_3")!!
        val e = GameEngine(SessionConfig(GameMode.CAMPAIGN, Campaign.JEDDAH, s))
        val bot = AutoPilot(e)
        var k = 0
        while (!e.complete && !e.gameOver) {
            if (e.tick % (25 * 60) == 0L) {
                shapes[1 + k++ % 2].apply(e)
                for (a in e.aircraft) if (a.active && a.inside) {
                    assertTrue(a.x in e.minX..e.maxX && a.y in e.minY..e.maxY)
                    for (i in 0 until a.path.count) assertTrue(a.path.xs[i] in e.minX..e.maxX && a.path.ys[i] in e.minY..e.maxY)
                }
            }
            e.step()
            bot.update()
        }
        assertTrue(e.complete)
        assertTrue("${e.movements}/${s.goal}", e.movements >= s.goal - 2)
    }
}
