package qafila.tools

import qafila.bot.BotKind
import qafila.bot.makeBot
import qafila.bot.playSeason
import qafila.content.Content
import qafila.model.Difficulty
import qafila.state.GameState
import qafila.state.RunConfig

/** Plays fixed bot seasons and hashes the bit-exact end state; run on every platform and compare. */
object CrossCheck {
    fun hash(s: GameState): Long {
        var h = -0x340d631b7bdddcdbL
        fun mix(v: Long) { h = (h xor v) * 0x100000001b3L }
        mix(s.day.toLong()); mix(s.caravan.gold.toLong())
        mix(s.caravan.water.toRawBits()); mix(s.caravan.food.toRawBits())
        mix(s.result?.score?.toLong() ?: -1)
        for (m in s.markets.values) { mix(m.waterPrice.toRawBits()); for (g in m.goods) mix(g.stock.toRawBits()) }
        for (n in s.map.nodes) { mix(n.x.toRawBits()); mix(n.y.toRawBits()) }
        for (r in s.map.routes) mix(r.length.toRawBits())
        return h
    }

    fun initial(seasons: Int = 40): List<String> {
        val caravans = Content.db.caravans.map { it.id }
        val regions = listOf("peninsula", "pearl", "incense", "gulf")
        return (0 until seasons).map { i ->
            val cfg = RunConfig(1000L + i * 7919L, "X$i", Difficulty.entries[i % 3], caravans[i % caravans.size], region = regions[i % regions.size])
            val (map, _) = qafila.gen.MapGen.generate(cfg.seed, cfg.nodeTarget, Content.db, qafila.sim.Regions.coast(cfg.region), pearlCoast = cfg.region == "pearl")
            var h = 0L
            for (n in map.nodes) h = (h xor n.x.toRawBits() xor n.archetype.hashCode().toLong()) * 0x100000001b3L
            for (r in map.routes) h = (h xor r.length.toRawBits() xor r.a.toLong()) * 0x100000001b3L
            val s = qafila.sim.NewRun.create(cfg)
            "$i map=${h.toULong().toString(16)} state=${hash(s).toULong().toString(16)} r=${s.rngWorld.nextLong()} ev=${s.rngEvents.nextLong()}"
        }
    }

    fun run(seasons: Int = 40): List<String> {
        val kinds = listOf(BotKind.GREEDY, BotKind.CONTRACTOR, BotKind.CAUTIOUS, BotKind.GAMBLER)
        val regions = listOf("peninsula", "pearl", "incense", "gulf")
        val caravans = Content.db.caravans.map { it.id }
        return (0 until seasons).map { i ->
            val cfg = RunConfig(1000L + i * 7919L, "X$i", Difficulty.entries[i % 3], caravans[i % caravans.size], region = regions[i % regions.size])
            val s = playSeason(cfg, makeBot(kinds[i % kinds.size], i.toLong()))
            "$i ${s.result?.reason} ${s.day} ${s.caravan.gold} ${hash(s).toULong().toString(16)}"
        }
    }
}
