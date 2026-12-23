package qafila.sim

import qafila.content.Content
import qafila.content.GoodDef
import qafila.content.Service
import qafila.core.Rng
import qafila.model.NodeKind
import qafila.state.*
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

object Markets {
    private val db get() = Content.db

    /** Daily mean-reversion rate of stocks towards equilibrium. */
    const val RECOVERY = 0.045
    /** Global market depth: scales stocks and the price reference together (same prices, less slippage). */
    const val DEPTH = 1.8
    const val MIN_RATIO = 0.04

    fun create(node: MapNode, worldRng: Rng, productionMul: Double, unlockedGoods: Set<String>?): Market? {
        val arch = db.archetype(node.archetype)
        if (Service.MARKET !in arch.services) return null
        // one draw from the world stream per market, whatever the unlocks filter out below
        val rng = worldRng.fork(node.id.toLong())
        val goods = mutableListOf<MarketGood>()
        val seen = mutableSetOf<String>()
        fun allowed(id: String): Boolean {
            val g = db.goodById[id] ?: return false
            return g.unlock == null || unlockedGoods == null || g.unlock in unlockedGoods
        }
        fun add(id: String, mul: Double) {
            if (id in seen || !allowed(id)) return
            seen.add(id)
            val g = db.good(id)
            val eq = g.refStock * arch.size * DEPTH * mul * rng.range(0.85, 1.15) * (if (mul > 1.0) productionMul else 1.0)
            goods.add(MarketGood(id, eq * rng.range(0.8, 1.2), eq))
        }
        for ((id, m) in arch.produces) add(id, m)
        for ((id, m) in arch.consumes) add(id, m)
        for (id in arch.trades) add(id, rng.range(0.8, 1.25))
        // a few random extras so no two towns are identical
        val extras = rng.shuffled(db.goods.filter { it.id !in seen && it.restrictedBy.isEmpty() }).take(if (node.kind == NodeKind.GREAT_MARKET) 6 else 2)
        for (g in extras) add(g.id, rng.range(0.7, 1.3))
        val water = arch.waterPrice * rng.range(0.85, 1.15)
        val food = arch.foodPrice * rng.range(0.85, 1.15)
        return Market(node.id, goods, water, food)
    }

    fun ratio(g: GoodDef, mg: MarketGood, size: Double): Double = max(MIN_RATIO, mg.stock / (g.refStock * max(0.3, size)))

    /** Mid price for the next unit given a stock level. */
    fun midAt(g: GoodDef, stock: Double, size: Double, shock: Double): Double {
        val r = max(MIN_RATIO, stock / (g.refStock * max(0.3, size)))
        val p = g.basePrice * qafila.core.DetMath.pow(r, -g.elasticity) * shock
        return p.coerceIn(max(1.2, g.basePrice * 0.22), g.basePrice * 4.5)
    }

    fun sizeOf(s: GameState, market: Market): Double = db.archetype(s.map.nodes[market.node].archetype).size * DEPTH

    fun mid(s: GameState, market: Market, mg: MarketGood): Double =
        midAt(db.good(mg.good), mg.stock, sizeOf(s, market), mg.shockMul)

    /** Price of the next unit bought (evaluated at the unit's midpoint stock, rounded up). */
    fun unitBuy(s: GameState, market: Market, mg: MarketGood, spread: Double): Int =
        max(1, ceil(midAt(db.good(mg.good), mg.stock - 0.5, sizeOf(s, market), mg.shockMul) * (1 + spread / 2)).toInt())

    /** Price of the next unit sold (midpoint stock, rounded down). */
    fun unitSell(s: GameState, market: Market, mg: MarketGood, spread: Double): Int =
        max(1, floor(midAt(db.good(mg.good), mg.stock + 0.5, sizeOf(s, market), mg.shockMul) * (1 - spread / 2)).toInt())

    /** Total cost to buy qty units, walking the price up unit by unit. */
    fun quoteBuy(s: GameState, market: Market, mg: MarketGood, qty: Int, spread: Double): Int {
        val g = db.good(mg.good)
        val size = sizeOf(s, market)
        var stock = mg.stock - 0.5
        var total = 0.0
        repeat(qty) {
            total += midAt(g, stock, size, mg.shockMul) * (1 + spread / 2)
            stock -= 1.0
        }
        return ceil(total).toInt()
    }

    fun quoteSell(s: GameState, market: Market, mg: MarketGood, qty: Int, spread: Double): Int {
        val g = db.good(mg.good)
        val size = sizeOf(s, market)
        var stock = mg.stock + 0.5
        var total = 0.0
        repeat(qty) {
            total += midAt(g, stock, size, mg.shockMul) * (1 - spread / 2)
            stock += 1.0
        }
        return floor(total).toInt()
    }

    /** Units physically available to buy (markets never sell below a small floor). */
    fun available(s: GameState, market: Market, mg: MarketGood): Int {
        val g = db.good(mg.good)
        val floor = g.refStock * sizeOf(s, market) * 0.08
        return max(0, (mg.stock - floor).toInt())
    }

    fun tick(s: GameState, rng: Rng, volatility: Double) {
        for (market in s.markets.values) {
            for (mg in market.goods) {
                val target = mg.eq
                mg.stock += (target - mg.stock) * RECOVERY
                if (volatility > 0) {
                    mg.stock *= 1.0 + rng.gaussian() * 0.012 * volatility
                }
                if (mg.stock < 0.5) mg.stock = 0.5
                if (mg.shockDays > 0) {
                    mg.shockDays--
                    if (mg.shockDays == 0) mg.shockMul = 1.0
                }
            }
        }
    }

    /** Apply a demand shock (rumour that came true, festival, shortage...). */
    fun shock(market: Market, good: String, mul: Double, days: Int) {
        val mg = market.find(good) ?: return
        mg.shockMul = mul
        mg.shockDays = days
    }

    fun snapshot(s: GameState, market: Market, source: KnowledgeSource): PriceSnapshot {
        val sp = Calc.spread(s, market.node)
        val buy = linkedMapOf<String, Int>()
        val sell = linkedMapOf<String, Int>()
        for (mg in market.goods) {
            buy[mg.good] = unitBuy(s, market, mg, sp)
            sell[mg.good] = unitSell(s, market, mg, sp)
        }
        return PriceSnapshot(s.day, buy, sell, source)
    }

    fun waterPrice(s: GameState, market: Market?): Double {
        if (market == null) return if (db.archetype(s.node.archetype).services.contains(Service.WATER)) 0.0 else Double.MAX_VALUE
        val heat = s.seasonPhase().heat
        val oasis = if (s.node.faction == "oasis_league" && Calc.rep(s, "oasis_league") >= 20) 0.6 else 1.0
        return market.waterPrice * heat * oasis
    }

    fun foodPrice(s: GameState, market: Market?): Double {
        if (market == null) return Double.MAX_VALUE
        return market.foodPrice
    }

    @Suppress("unused")
    private fun clampQty(q: Int) = min(999, max(0, q))
}
