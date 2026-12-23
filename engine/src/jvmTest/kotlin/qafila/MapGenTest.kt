package qafila

import qafila.content.Content
import qafila.gen.MapGen
import qafila.model.NodeKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MapGenTest {
    @Test
    fun mapsAreValidAcrossSeeds() {
        val db = Content.db
        val sizes = mutableListOf<Int>()
        for (seed in 1L..150L) {
            val target = 40 + (seed % 21).toInt()
            val (map, _) = MapGen.generate(seed * 7919, target, db)
            sizes += map.nodes.size
            assertTrue(map.nodes.size in 40..60, "seed $seed: ${map.nodes.size} nodes")
            assertTrue(map.hops(0).all { it >= 0 }, "seed $seed: disconnected")
            assertEquals(1, map.nodes.count { it.kind == NodeKind.GREAT_MARKET }, "seed $seed: great market count")
            assertTrue(map.nodes.map { it.nameId }.toSet().size == map.nodes.size, "seed $seed: duplicate names")
            // every good produced somewhere (if unlocked by default)
            val produced = map.nodes.flatMap { db.archetype(it.archetype).produces.filterValues { v -> v >= 1.5 }.keys }.toSet()
            val missing = db.goods.filter { it.unlock == null && it.id !in produced }.map { it.id }
            assertTrue(missing.isEmpty(), "seed $seed: no producer for $missing")
            assertTrue(map.nodes.all { it.faction != null })
            assertTrue(map.routes.all { it.danger in 1..9 && it.length > 0 })
        }
        println("MAPGEN 150 seeds ok; nodes min=${sizes.min()} max=${sizes.max()} avg=${sizes.average()}")
    }

    @Test
    fun sameSeedSameMap() {
        val a = MapGen.generate(42, 50, Content.db).first
        val b = MapGen.generate(42, 50, Content.db).first
        assertEquals(a.nodes.map { Triple(it.x, it.y, it.archetype) }, b.nodes.map { Triple(it.x, it.y, it.archetype) })
        assertEquals(a.routes.map { it.a to it.b }, b.routes.map { it.a to it.b })
    }
}

class MapNamesTest {
    @Test
    fun coastalNamesStayOnTheCoast() {
        val db = Content.db
        var checked = 0
        for (seed in 1L..120L) {
            val (map, _) = MapGen.generate(seed * 104729, 40 + (seed % 21).toInt(), db)
            for (n in map.nodes) {
                val p = db.place(n.nameId)
                if (p.biomes.isNotEmpty()) { checked++; kotlin.test.assertTrue(n.biome in p.biomes, "seed $seed: ${p.id} placed in ${n.biome}") }
            }
        }
        println("NAMES biome-restricted placements checked=$checked")
    }
}

class PearlCoastTest {
    @Test
    fun pearlCoastMapsHaveIslandsAndSeaLanes() {
        val db = Content.db
        var islands = 0; var banks = 0; var lanes = 0
        for (seed in 1L..60L) {
            val (map, _) = MapGen.generate(seed * 7349, 50, db, qafila.state.CoastSide.EAST, pearlCoast = true)
            kotlin.test.assertTrue(map.nodes.size in 40..60, "seed $seed size ${map.nodes.size}")
            kotlin.test.assertTrue(map.hops(0).all { it >= 0 }, "seed $seed disconnected")
            val off = map.nodes.filter { it.archetype == "island_village" || it.kind == NodeKind.PEARL_BANK }
            kotlin.test.assertTrue(off.size >= 3, "seed $seed: only ${off.size} offshore stops")
            // offshore stops are reached only by sea
            for (n in off) kotlin.test.assertTrue(map.routesFrom(n.id).all { it.sea }, "seed $seed: land road to offshore ${n.id}")
            islands += off.count { it.archetype == "island_village" }; banks += off.count { it.kind == NodeKind.PEARL_BANK }
            lanes += map.routes.count { it.sea }
        }
        println("PEARL 60 maps: islands=$islands pearlBeds=$banks seaLanes=$lanes")
    }

    @Test
    fun botsCanPlayPearlCoastSeasons() {
        var wins = 0; var sailings = 0; var dives = 0
        for (seed in 1L..24L) {
            val cfg = qafila.state.RunConfig(seed * 31, "P$seed", qafila.model.Difficulty.EASY, "pearl_merchant", region = "pearl")
            val s = qafila.bot.playSeason(cfg, qafila.bot.makeBot(qafila.bot.BotKind.GREEDY, seed))
            kotlin.test.assertEquals(qafila.state.Phase.ENDED, s.phase)
            if (s.result!!.reason.victory) wins++
            sailings += s.counter("sailings"); dives += s.counter("dive_days")
        }
        println("PEARL 24 bot seasons: wins=$wins sailings=$sailings diveDays=$dives")
    }
}
