package qafila

import qafila.content.Content
import qafila.model.Difficulty
import qafila.sim.*
import qafila.state.*
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertTrue

class EconomyTest {
    private fun fresh(seed: Long, gold: Int = 100_000): GameState {
        val s = NewRun.create(RunConfig(seed, "E$seed", Difficulty.NORMAL, "cameleer"))
        s.caravan.gold = gold
        // plenty of camels so capacity is not the limit
        repeat(30) { s.caravan.camels.add(Camel(s.caravan.nextCamelId++, "majaheem", 0)) }
        return s
    }

    @Test
    fun immediateRoundTripAlwaysLoses() {
        var checked = 0
        for (seed in 1L..20L) {
            val s = fresh(seed)
            for ((nodeId, m) in s.markets) {
                s.caravan.node = nodeId
                for (mg in m.goods) {
                    val avail = Markets.available(s, m, mg)
                    for (q in listOf(1, 5, 20).filter { it <= avail }) {
                        val before = s.caravan.gold
                        if (!Engine.apply(s, Action.Buy(mg.good, q)).ok) continue
                        Engine.apply(s, Action.Sell(mg.good, q))
                        assertTrue(s.caravan.gold < before, "round trip gained money: seed $seed node $nodeId ${mg.good} x$q")
                        checked++
                    }
                }
            }
        }
        println("ECONOMY round-trip checks=$checked all lossy")
    }

    /** Haul the single most profitable good between two adjacent markets over and over: profit per trip must decay. */
    @Test
    fun repeatedArbitrageDecays() {
        val db = Content.db
        val report = StringBuilder()
        var worstRatio = 0.0
        for (seed in 1L..12L) {
            val s = fresh(seed)
            // find best adjacent pair for any good at its current quotes
            var best: Triple<Int, Int, String>? = null
            var bestProfit = 0
            val q = 40
            for (r in s.map.routes) for ((a, b) in listOf(r.a to r.b, r.b to r.a)) {
                val ma = s.markets[a] ?: continue
                val mb = s.markets[b] ?: continue
                for (mg in ma.goods) {
                    val mg2 = mb.find(mg.good) ?: continue
                    if (Markets.available(s, ma, mg) < q) continue
                    val sp = 0.12
                    val p = Markets.quoteSell(s, mb, mg2, q, sp) - Markets.quoteBuy(s, ma, mg, q, sp)
                    if (p > bestProfit) { bestProfit = p; best = Triple(a, b, mg.good) }
                }
            }
            val (a, b, good) = best ?: continue
            val route = s.map.routeBetween(a, b)!!
            val days = max(1, (route.length / 40).toInt())
            val profits = mutableListOf<Int>()
            repeat(12) {
                s.caravan.node = a
                s.phase = Phase.AT_NODE
                val g0 = s.caravan.gold
                val qty = minOf(q, Markets.available(s, s.markets[a]!!, s.markets[a]!!.find(good)!!))
                if (qty <= 0) { profits += 0; return@repeat }
                Engine.apply(s, Action.Buy(good, qty))
                repeat(days) { Markets.tick(s, s.rngWorld, 0.0) }
                s.caravan.node = b
                Engine.apply(s, Action.Sell(good, qty))
                repeat(days) { Markets.tick(s, s.rngWorld, 0.0) }
                profits += s.caravan.gold - g0
            }
            val first = profits.first().coerceAtLeast(1)
            val tail = profits.takeLast(4).average()
            val ratio = tail / first
            worstRatio = max(worstRatio, ratio)
            report.append("seed $seed ${db.good(good).id} ${a}->${b} (${days}d): ${profits.joinToString(",")} tail/first=${"%.2f".format(ratio)}\n")
            assertTrue(tail < first * 0.75, "arbitrage did not decay: $profits")
        }
        println("ECONOMY repeated-route arbitrage (profit per round trip, 40 units):\n$report worst tail/first=${"%.2f".format(worstRatio)}")
    }

    @Test
    fun marketsStayPositiveAndRivalTrades() {
        val s = NewRun.create(RunConfig(7, "R7", Difficulty.NORMAL, "peddler"))
        repeat(140) {
            Markets.tick(s, s.rngWorld, 1.0)
            Rival.daily(s)
            s.day++
        }
        assertTrue(s.markets.values.all { m -> m.goods.all { it.stock > 0 } })
        println("ECONOMY rival after 140 days: gold=${s.rival.gold} trades=${s.rival.tradesMade} profit=${s.rival.profit.toInt()} finished=${s.rival.finished}")
        assertTrue(s.rival.tradesMade > 5)
    }
}
