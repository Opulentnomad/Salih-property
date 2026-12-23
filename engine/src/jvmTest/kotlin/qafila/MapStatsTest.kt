package qafila

import qafila.content.Content
import qafila.gen.MapGen
import kotlin.test.Test

class MapStatsTest {
    @Test
    fun routeLengthStats() {
        val lens = mutableListOf<Double>()
        val eff = mutableListOf<Double>()
        val deg = mutableListOf<Double>()
        var gmHops = 0.0
        for (seed in 1L..60L) {
            val (m, _) = MapGen.generate(seed * 31, 50, Content.db)
            m.routes.forEach { lens += it.length; eff += it.length / it.biome.speed }
            deg += m.routes.size * 2.0 / m.nodes.size
            gmHops += m.hops(m.greatMarket).filter { it >= 0 }.max()
        }
        lens.sort(); eff.sort()
        println("MAPSTATS route length avg=${lens.average().toInt()} median=${lens[lens.size / 2].toInt()} p90=${lens[lens.size * 9 / 10].toInt()} effort avg=${eff.average().toInt()} degree avg=${"%.2f".format(deg.average())} max hops to GM avg=${"%.1f".format(gmHops / 60)}")
    }
}
