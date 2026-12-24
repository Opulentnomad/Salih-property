package com.saudinomad.towercontrol.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SizesAndIncomingTest {
    private val bySize = listOf(
        AircraftClass.LIGHT, AircraftClass.REGIONAL, AircraftClass.JET, AircraftClass.HEAVY, AircraftClass.SUPER,
    ).map { Balance.spec(it) }

    @Test
    fun fiveAirplaneSizesAreClearlyDistinct() {
        assertEquals(listOf(1, 2, 3, 4, 5), bySize.map { it.size })
        for ((small, big) in bySize.zipWithNext()) {
            assertTrue(big.radius >= small.radius * 1.2)
            assertTrue(big.turnRadius > small.turnRadius)
            assertTrue(big.rollout > small.rollout)
        }
    }

    @Test
    fun biggerNeighboursNeedMoreSpace() {
        val (light, _, jet, _, sup) = bySize
        val plain = light.radius + sup.radius + Balance.SEP_MARGIN
        assertEquals(plain + 4 * Balance.WAKE_PER_SIZE_STEP, Balance.separation(light, sup), 1e-9)
        assertEquals(Balance.separation(light, sup), Balance.separation(sup, light), 1e-9)
        assertEquals(2 * jet.radius + Balance.SEP_MARGIN, Balance.separation(jet, jet), 1e-9)
    }

    @Test
    fun superNeedsLongRunway() {
        val short = AirportDef("s", Backdrop.MADINAH, listOf(RunwayDef("18/36", 500.0, 900.0, 0.0, 300.0, long = false)))
        val e = TestSupport.engine(airport = short)
        val a = e.spawnForTest(AircraftClass.SUPER, 500.0, 1400.0, 0.0)
        val v = PathVerdict()
        e.evaluate(a.slot, TestSupport.line(500.0, 1400.0, 500.0, 1045.0), v)
        assertEquals(PathReason.NEEDS_LONG_RUNWAY, v.reason)
    }

    @Test
    fun everyArrivalIsAnnouncedWhereItAppears() {
        for (id in listOf("madinah_5", "taif_3", "riyadh_5")) {
            val stage = Campaign.stage(id)!!
            val e = GameEngine(SessionConfig(GameMode.CAMPAIGN, Campaign.airport(stage.airportId), stage))
            val bot = AutoPilot(e)
            val known = HashSet<Int>()
            var announced = 0
            var x = 0.0
            var y = 0.0
            while (!e.complete && !e.gameOver) {
                e.step()
                bot.update()
                for (a in e.aircraft) if (a.active && a.role == Role.ARRIVAL && known.add(a.id)) {
                    assertTrue("$id ${a.callsign} announced only $announced ticks", announced >= (Balance.INCOMING_NOTICE * 60).toInt() - 2)
                    assertEquals(x, a.spawnX, 1e-6)
                    assertEquals(y, a.spawnY, 1e-6)
                }
                if (e.incomingClass != null) {
                    announced = if (e.incomingX == x && e.incomingY == y) announced + 1 else 1
                    x = e.incomingX
                    y = e.incomingY
                } else {
                    announced = 0
                }
            }
        }
    }

    @Test
    fun olderSavesGetMusicOnAndKeepSettings() {
        val s = SaveCodec.decode("""{"version":3,"settings":{"language":"ar","sound":false}}""")
        assertTrue(s.settings.music)
        assertEquals(false, s.settings.sound)
    }
}
