package qafila.sim

import qafila.content.Content
import qafila.core.L
import qafila.state.*
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The rival caravan: trades the same markets with the same price rules (moving stocks),
 * snaps up contracts, and races you for the grand charter.
 */
object Rival {
    private val db get() = Content.db
    private const val SPREAD = 0.11
    private const val UPKEEP = 7

    fun daily(s: GameState) {
        val r = s.rival
        if (r.finished) return
        // the rival pays wages and supplies too
        r.gold = (r.gold - UPKEEP).coerceAtLeast(0)
        if (r.restDays > 0) { r.restDays--; return }
        if (r.route >= 0) {
            r.progress += r.speed * s.map.routes[r.route].biome.speed
            if (r.progress >= s.map.routes[r.route].length) {
                r.node = s.map.routes[r.route].other(r.node)
                r.route = -1
                r.progress = 0.0
                arrive(s)
            }
            return
        }
        plan(s)
    }

    private fun arrive(s: GameState) {
        val r = s.rival
        val market = s.markets[r.node]
        if (r.node == s.grand.target) deliverGrand(s)
        if (r.finished) return
        if (market != null) {
            sellAll(s, market)
            // occasionally snap up a contract on the board
            val offers = s.contracts.filter { it.issuer == r.node && it.status == ContractStatus.OFFERED }
            if (offers.isNotEmpty() && s.rngWorld.chance(0.3)) {
                val c = s.rngWorld.pick(offers)
                c.status = ContractStatus.TAKEN_BY_RIVAL
                r.gold += (c.reward * 0.5).roundToInt()
            }
            r.restDays = 1
        }
    }

    private fun sellAll(s: GameState, market: Market) {
        val r = s.rival
        for ((good, qty) in r.cargo.toMap()) {
            if (qty <= 0) continue
            val mg = market.find(good) ?: continue
            val keep = grandNeed(s, good)
            val sellable = qty - keep
            if (sellable <= 0) continue
            val unit = Markets.unitSell(s, market, mg, SPREAD)
            val avg = (r.costBasis[good] ?: 0.0) / max(1, qty)
            if (unit < avg * 1.08 && s.day < s.seasonDays - 15) continue
            val revenue = Markets.quoteSell(s, market, mg, sellable, SPREAD)
            mg.stock += sellable
            r.gold += revenue
            r.profit += revenue - avg * sellable
            r.cargo[good] = qty - sellable
            r.costBasis[good] = avg * (qty - sellable)
            r.tradesMade++
        }
        r.cargo.entries.removeAll { it.value <= 0 }
    }

    private fun grandNeed(s: GameState, good: String): Int {
        val need = s.grand.goods[good] ?: return 0
        return max(0, need - (s.rival.grandDelivered[good] ?: 0))
    }

    private fun boostMul(s: GameState) = Calc.modifiers(s).fold(1.0) { a, m -> a * m.rivalBoost }

    private fun plan(s: GameState) {
        val r = s.rival
        val here = s.markets[r.node]
        val goForGrand = s.day > s.seasonDays * 0.45 / boostMul(s) || r.gold > s.grand.fee * 1.6
        if (here != null) {
            // buy grand goods when chasing the charter
            if (goForGrand) for ((g, _) in s.grand.goods) {
                val need = grandNeed(s, g) - (r.cargo[g] ?: 0)
                if (need <= 0) continue
                val mg = here.find(g) ?: continue
                val avail = Markets.available(s, here, mg)
                var q = min(need, avail)
                while (q > 0 && Markets.quoteBuy(s, here, mg, q, SPREAD) > r.gold - s.grand.fee * 0.5) q--
                if (q > 0) buy(s, here, mg, q)
            }
            // speculative trade
            val best = bestTrade(s, here)
            if (best != null) {
                val (mg, qty, dest) = best
                buy(s, here, mg, qty)
                if (!goForGrand || !hasAllGrand(s)) { moveToward(s, dest); return }
            }
        }
        if (goForGrand && hasAllGrand(s) && r.gold >= s.grand.fee) { moveToward(s, s.grand.target); return }
        if (goForGrand) {
            // seek a market that produces a missing grand good
            val missing = s.grand.goods.keys.filter { grandNeed(s, it) - (r.cargo[it] ?: 0) > 0 }
            val src = s.markets.values.filter { m -> missing.any { g -> m.find(g)?.let { it.stock > it.eq * 0.5 && db.archetype(s.map.nodes[m.node].archetype).produces.containsKey(g) } == true } }
                .minByOrNull { s.map.hops(r.node)[it.node] }
            if (src != null && src.node != r.node) { moveToward(s, src.node); return }
        }
        // wander to a random nearby market
        val near = s.map.routesFrom(r.node).map { it.other(r.node) }
        val pick = s.rngWorld.pickOrNull(near) ?: return
        moveToward(s, pick)
    }

    private fun hasAllGrand(s: GameState) = s.grand.goods.keys.all { grandNeed(s, it) <= (s.rival.cargo[it] ?: 0) }

    private fun buy(s: GameState, m: Market, mg: MarketGood, qty: Int) {
        val r = s.rival
        val cost = Markets.quoteBuy(s, m, mg, qty, SPREAD)
        if (cost > r.gold || qty <= 0) return
        r.gold -= cost
        mg.stock -= qty
        r.cargo[mg.good] = (r.cargo[mg.good] ?: 0) + qty
        r.costBasis[mg.good] = (r.costBasis[mg.good] ?: 0.0) + cost
        r.tradesMade++
    }

    private fun cargoWeight(s: GameState): Double = s.rival.cargo.entries.sumOf { (db.goodById[it.key]?.weight ?: 1.0) * it.value }

    /** Best (good, qty, destination) within 3 hops by profit per day. */
    private fun bestTrade(s: GameState, here: Market): Triple<MarketGood, Int, Int>? {
        val r = s.rival
        val hops = s.map.hops(r.node)
        val free = r.capacity - cargoWeight(s)
        if (free <= 5 || r.gold < 30) return null
        var best: Triple<MarketGood, Int, Int>? = null
        var bestScore = 0.0
        for (mg in here.goods) {
            val g = db.goodById[mg.good] ?: continue
            if (g.restrictedBy.isNotEmpty()) continue
            val avail = Markets.available(s, here, mg)
            if (avail <= 0) continue
            val buyUnit = Markets.unitBuy(s, here, mg, SPREAD)
            val byW = if (g.weight > 0) (free / g.weight).toInt() else 20
            val byGold = (r.gold * 0.8 / max(1, buyUnit)).toInt()
            val qty = min(min(avail, byW), min(byGold, 120))
            if (qty <= 0) continue
            for ((nodeId, m2) in s.markets) {
                val h = hops[nodeId]
                if (h !in 1..3) continue
                val mg2 = m2.find(mg.good) ?: continue
                val revenue = Markets.quoteSell(s, m2, mg2, qty, SPREAD)
                val cost = Markets.quoteBuy(s, here, mg, qty, SPREAD)
                val score = (revenue - cost).toDouble() / (h * 4 + 2)
                if (score > bestScore) { bestScore = score; best = Triple(mg, qty, nodeId) }
            }
        }
        return if (bestScore > 8) best else null
    }

    private fun moveToward(s: GameState, dest: Int) {
        val r = s.rival
        if (dest == r.node) { r.restDays = 1; return }
        val path = s.map.path(r.node, dest)
        if (path.size < 2) return
        val route = s.map.routeBetween(path[0], path[1]) ?: return
        r.route = route.id
        r.dest = dest
        r.progress = 0.0
    }

    private fun deliverGrand(s: GameState) {
        val r = s.rival
        for ((g, need) in s.grand.goods) {
            val have = r.cargo[g] ?: 0
            val n = min(have, need - (r.grandDelivered[g] ?: 0))
            if (n > 0) {
                r.cargo[g] = have - n
                r.grandDelivered[g] = (r.grandDelivered[g] ?: 0) + n
            }
        }
        val done = s.grand.goods.all { (g, q) -> (r.grandDelivered[g] ?: 0) >= q }
        if (done && r.gold >= s.grand.fee) {
            r.gold -= s.grand.fee
            r.finished = true
            r.finishedDay = s.day
            if (!Engine.grandComplete(s)) {
                s.grand.rivalFirst = true
                s.log(L("سبقك {r} إلى الميثاق! مكافأة العقد الكبير نُصّفت.", "{r} beat you to the charter! The grand contract's reward is halved.").fill("r" to Names.rival(s)), LogKind.WARN)
            }
        }
    }

    fun netWorth(s: GameState): Int {
        val r = s.rival
        var v = r.gold.toDouble()
        for ((g, q) in r.cargo) v += (db.goodById[g]?.basePrice ?: 0.0) * q
        if (r.finished) v += s.grand.reward / 2.0
        return v.roundToInt()
    }
}
