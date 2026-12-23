package qafila.bot

import qafila.content.*
import qafila.core.Rng
import qafila.model.*
import qafila.sim.*
import qafila.state.*
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** A headless player. Bots only use the public engine API and the same information the UI shows. */
interface Bot {
    val name: String
    fun decide(s: GameState): Action
}

enum class BotKind { GREEDY, CAUTIOUS, CONTRACTOR, GAMBLER, RANDOM }

fun makeBot(kind: BotKind, seed: Long): Bot = when (kind) {
    BotKind.RANDOM -> RandomBot(Rng.seeded(seed))
    else -> TraderBot(kind, Rng.seeded(seed))
}

/** Plays legal-but-aimless moves: the floor for balance comparisons. */
class RandomBot(private val rng: Rng) : Bot {
    override val name = "random"
    override fun decide(s: GameState): Action {
        when (s.phase) {
            Phase.EVENT -> return eventChoice(s, rng, 0.0)
            Phase.ENCOUNTER -> {
                if (s.encounter!!.finished) return Action.Continue
                return Action.Combat(rng.pick(Combat.moves(s)).first, Combat.moves(s).first().second).let { a ->
                    val mv = rng.pick(Combat.moves(s)); Action.Combat(mv.first, mv.second)
                }
            }
            Phase.TRAVELING -> return Action.Continue
            else -> {}
        }
        val c = s.caravan
        val m = Engine.market(s)
        // keep alive: water and food
        if (Engine.services(s).contains(Service.WATER) && c.water < Calc.maxWater(s) * 0.7 && Engine.waterUnitPrice(s) * 10 < c.gold) return Action.BuyWater(((Calc.maxWater(s) - c.water)).toInt().coerceAtLeast(1))
        if (m != null && Engine.services(s).contains(Service.FOOD) && c.food < 25 && c.gold > 40) return Action.BuyFood(20)
        if (m != null && rng.chance(0.3)) {
            val owned = c.cargo.keys.filter { id -> m.find(id) != null && c.cargo[id]!!.contract < 0 }
            if (owned.isNotEmpty() && rng.chance(0.5)) { val g = rng.pick(owned); return Action.Sell(g, c.cargo[g]!!.qty) }
            val g = rng.pickOrNull(m.goods)
            if (g != null) { val q = min(Engine.maxBuy(s, g.good), rng.range(1, 20)); if (q > 0) return Action.Buy(g.good, q) }
        }
        if (s.caravan.node == s.grand.target && s.grand.goods.keys.any { (c.cargo[it]?.qty ?: 0) > 0 }) return Action.DeliverGrand
        val routes = s.map.routesFrom(c.node).filter { Engine.canTravel(s, it.id).ok }
        val r = rng.pickOrNull(routes) ?: return Action.Rest(1)
        return Action.Travel(r.id)
    }
}

/** Shared event heuristic: estimated value of an outcome. */
fun outcomeValue(s: GameState, o: Outcome, riskAppetite: Double): Double {
    var v = 0.0
    for (e in o.effects) v += when (e) {
        is Effect.Gold -> e.amount.toDouble()
        is Effect.GoldPct -> s.caravan.gold * e.pct / 100.0
        is Effect.Good -> (Content.db.goodById[e.good]?.basePrice ?: 0.0) * e.qty
        is Effect.GoodCat -> 20.0 * e.qty
        is Effect.LoseCargoPct -> -Engine.cargoValue(s) * e.pct / 100.0
        is Effect.Water -> e.units * (if (s.caravan.water < 20) 6.0 else 2.0)
        is Effect.Food -> e.units * 2.0
        is Effect.Morale -> e.amount * 3.0
        is Effect.Health -> e.amount * 2.0
        is Effect.Injure -> -30.0
        is Effect.CamelHealth -> e.amount * 1.5
        is Effect.Camels -> e.n * 70.0
        is Effect.Rep -> e.amount * 4.0
        is Effect.RepLocal -> e.amount * 4.0
        is Effect.Days -> -e.n * 25.0
        is Effect.Encounter -> -60.0 * (1 - riskAppetite)
        is Effect.ItemGain -> 60.0
        is Effect.ItemLose -> -60.0
        is Effect.Recruit -> 40.0
        is Effect.ActorLeaves -> -40.0
        is Effect.Debt -> -e.amount.toDouble()
        is Effect.Confiscate -> -Smuggling.value(s) * (1 + e.finePct / 100.0)
        is Effect.PayContraband -> -Smuggling.value(s) * e.pct / 100.0
        is Effect.Reveal -> 15.0
        is Effect.HealAll -> 30.0
        else -> 2.0
    }
    return v
}

fun eventChoice(s: GameState, rng: Rng, riskAppetite: Double): Action {
    val inst = s.event!!
    if (inst.chosen >= 0) return Action.Continue
    val def = Content.db.event(inst.event)
    var best = -1
    var bestV = Double.NEGATIVE_INFINITY
    for ((i, ch) in def.choices.withIndex()) {
        if (!Events.choiceAvailable(s, ch)) continue
        val v = if (ch.check != null) {
            val p = Calc.checkChance(s, ch.check!!.skill, ch.check!!.difficulty)
            p * outcomeValue(s, ch.success, riskAppetite) + (1 - p) * outcomeValue(s, ch.failure ?: ch.success, riskAppetite) + riskAppetite * 10 * (p - 0.5)
        } else outcomeValue(s, ch.success, riskAppetite)
        val noisy = v + rng.range(-3.0, 3.0)
        if (noisy > bestV) { bestV = noisy; best = i }
    }
    return Action.Choose(max(0, best))
}

/**
 * Planning trader. Uses only what the UI shows (price snapshots of known markets, the map, its own stats) to
 * estimate profit per day for every (good, destination) pair, commits to a route, provisions for it, grows
 * capacity, and switches to the grand contract once it can afford it.
 * GREEDY chases margins, CAUTIOUS keeps reserves and avoids danger, CONTRACTOR leans on contracts,
 * GAMBLER smuggles and fights.
 */
class TraderBot(private val kind: BotKind, private val rng: Rng) : Bot {
    override val name = kind.name.lowercase()
    private val db get() = Content.db
    private val risk = when (kind) { BotKind.GAMBLER -> 0.8; BotKind.CAUTIOUS -> 0.1; else -> 0.4 }
    private var planDest = -1
    private var planGoods = mutableSetOf<String>()
    private var lastCapLimited = false
    private var exploreTarget = -1

    override fun decide(s: GameState): Action = when (s.phase) {
        Phase.EVENT -> eventChoice(s, rng, risk)
        Phase.ENCOUNTER -> combat(s)
        Phase.TRAVELING -> Action.Continue
        Phase.ENDED -> Action.AbandonRun
        Phase.AT_NODE -> atNode(s)
    }

    // ---------------------------------------------------------------- combat
    private fun combat(s: GameState): Action {
        val enc = s.encounter!!
        if (enc.finished) return Action.Continue
        val moves = Combat.moves(s)
        val guards = Combat.guards(s)
        val def = db.enemy(enc.enemy)
        val neg = Combat.negotiateChance(s)
        val bribe = Combat.bribeCost(s)
        val cargo = Engine.cargoValue(s)
        if (bribe != null && def.kind != EnemyKind.BEAST && bribe < cargo * 0.25 + 30 && kind != BotKind.GAMBLER) return Action.Combat(CombatMove.BRIBE)
        if (neg >= 0.55) return Action.Combat(CombatMove.NEGOTIATE)
        if (bribe != null && def.kind == EnemyKind.BEAST && s.caravan.food > 20) return Action.Combat(CombatMove.BRIBE)
        val strong = guards.size >= 2 || (guards.size == 1 && enc.hp < enc.maxHp * 0.6)
        if (strong || kind == BotKind.GAMBLER) {
            if (enc.intent == qafila.content.IntentType.HEAVY_ATTACK) moves.firstOrNull { it.first == CombatMove.SHIELD }?.let { return Action.Combat(it.first, it.second) }
            moves.firstOrNull { it.first == CombatMove.VOLLEY }?.let { return Action.Combat(it.first, it.second) }
            if (enc.resolve < enc.maxResolve * 0.55) moves.firstOrNull { it.first == CombatMove.INTIMIDATE }?.let { return Action.Combat(it.first, it.second) }
            moves.filter { it.first == CombatMove.STRIKE }.maxByOrNull { m -> m.second?.let { id -> db.crewById[id]?.skills?.get(Skill.COMBAT) } ?: 0 }?.let { return Action.Combat(it.first, it.second) }
        }
        if (bribe != null && bribe < s.caravan.gold * 0.35) return Action.Combat(CombatMove.BRIBE)
        if (neg >= 0.4) return Action.Combat(CombatMove.NEGOTIATE)
        if (Combat.fleeChance(s) >= 0.45) return Action.Combat(CombatMove.FLEE)
        if (def.kind == EnemyKind.BEAST || cargo < 120) return Action.Combat(CombatMove.STRIKE, guards.firstOrNull()?.id)
        return Action.Combat(CombatMove.SURRENDER)
    }

    // ---------------------------------------------------------------- helpers
    private fun burnPerDay(s: GameState): Double =
        Calc.wagesPerWeek(s) / 7.0 + Calc.foodPerDay(s) * 1.3 + Calc.waterPerDay(s, Biome.GRAVEL, true) * 0.5

    private val pathCache = HashMap<Long, Pair<List<Int>, Int>>()
    private var pathCacheDay = -1

    /** (path, days) from a to b; days include a rest-day per stop. */
    private fun route(s: GameState, a: Int, b: Int): Pair<List<Int>, Int> {
        if (pathCacheDay != s.day) { pathCache.clear(); pathCacheDay = s.day }
        val key = a.toLong() * 100_003 + b
        return pathCache.getOrPut(key) {
            val p = s.map.path(a, b)
            var d = 0
            for (i in 0 until p.size - 1) d += Calc.travelDays(s, s.map.routeBetween(p[i], p[i + 1])!!) + 1
            p to d
        }
    }

    private fun waterable(s: GameState, r: Route): Boolean = waterNeedFor(s, r, margin = 1.1) <= Calc.maxWater(s)

    private fun hasWater(s: GameState, node: Int) = Service.WATER in db.archetype(s.map.nodes[node].archetype).services
    private fun hasFood(s: GameState, node: Int) = Service.FOOD in db.archetype(s.map.nodes[node].archetype).services

    /** Water for a leg, plus the shortest onward hop to a water source when the destination is dry. */
    private fun waterNeedFor(s: GameState, r: Route, margin: Double = if (kind == BotKind.CAUTIOUS) 1.7 else 1.4): Double {
        val here = s.caravan.node
        val dest = r.other(here)
        var need = Calc.waterPerDay(s, r.biome, true) * (Calc.travelDays(s, r) + 1)
        if (!hasWater(s, dest)) {
            val onward = s.map.routesFrom(dest).filter { it.other(dest) != here && hasWater(s, it.other(dest)) }
                .minOfOrNull { Calc.waterPerDay(s, it.biome, true) * (Calc.travelDays(s, it) + 1) }
            need += onward ?: Calc.waterPerDay(s, r.biome, true) * 4
        }
        return need * margin + 3
    }

    private fun foodNeedFor(s: GameState, r: Route): Double {
        val here = s.caravan.node
        val dest = r.other(here)
        var days = Calc.travelDays(s, r) + 1.0
        if (!hasFood(s, dest)) days += 5
        return Calc.foodPerDay(s) * days * 1.5 + 3
    }

    /** Mid price after removing (−) or adding (+) dq units, estimated from a displayed unit price. */
    private fun estTotal(g: GoodDef, unit: Int, sizeOf: Double, q: Int, selling: Boolean, spread: Double): Double {
        if (q <= 0) return 0.0
        val mid = unit / (if (selling) (1 - spread / 2) else (1 + spread / 2))
        val r0 = qafila.core.DetMath.pow((mid / g.basePrice).coerceAtLeast(0.05), -1.0 / g.elasticity)
        val stock0 = r0 * g.refStock * sizeOf
        val stockMid = if (selling) stock0 + q / 2.0 else (stock0 - q / 2.0).coerceAtLeast(g.refStock * sizeOf * 0.05)
        val p = Markets.midAt(g, stockMid, sizeOf, 1.0) * (if (selling) (1 - spread / 2) else (1 + spread / 2))
        return p * q
    }

    private fun sizeAt(s: GameState, node: Int) = db.archetype(s.map.nodes[node].archetype).size.coerceAtLeast(0.3) * Markets.DEPTH

    private fun grandRemaining(s: GameState, g: String): Int {
        val need = s.grand.goods[g] ?: return 0
        return max(0, need - (s.grand.delivered[g] ?: 0))
    }

    private fun grandCostEstimate(s: GameState): Double =
        s.grand.goods.keys.sumOf { g -> (grandRemaining(s, g) - (s.caravan.cargo[g]?.qty ?: 0)).coerceAtLeast(0) * db.good(g).basePrice * 0.8 } +
            (if (s.grand.feePaid) 0 else s.grand.fee)

    private fun grandMode(s: GameState): Boolean {
        val worth = Calc.netWorth(s)
        val (_, daysToGm) = route(s, s.caravan.node, s.grand.target)
        val remaining = s.seasonDays - s.day
        return worth > grandCostEstimate(s) * 0.95 + 100 || remaining < daysToGm + 35
    }

    private fun reserve(s: GameState): Int {
        val base = (burnPerDay(s) * 9).roundToInt() + 25
        return base + if (kind == BotKind.CAUTIOUS) 80 else 0
    }

    private fun supplyCostLeg(s: GameState): Int = (burnPerDay(s) * 5).roundToInt()

    // ---------------------------------------------------------------- at a stop
    private fun atNode(s: GameState): Action {
        val c = s.caravan
        val here = c.node
        val m = Engine.market(s)
        val svc = Engine.services(s)
        if (here == planDest) { planDest = -1; planGoods.clear() }
        if (here == exploreTarget) exploreTarget = -1
        val grand = grandMode(s)

        // 1. grand contract
        if (here == s.grand.target) {
            val carrying = s.grand.goods.keys.any { (c.cargo[it]?.takeIf { l -> l.contract < 0 }?.qty ?: 0) > 0 && grandRemaining(s, it) > 0 }
            val goodsDone = s.grand.goods.keys.all { grandRemaining(s, it) == 0 }
            if (carrying || (goodsDone && c.gold >= s.grand.fee && !s.grand.feePaid)) return Action.DeliverGrand
        }
        // 2. contracts ready
        for (ct in s.contracts.filter { it.status == ContractStatus.ACTIVE }) if (Contracts.canDeliver(s, ct)) return Action.DeliverContract(ct.id)
        // 3. debt
        if (c.debt > 0 && svc.contains(Service.MONEYLENDER) && c.gold > c.debt + reserve(s) * 2) return Action.Repay(c.debt)
        // 4. heal
        if (svc.contains(Service.HEALER) && Engine.healCost(s) in 1..(c.gold / 8) && (c.crew.any { it.wounded > 0 } || c.leaderHealth < 55)) return Action.Heal

        // 5. selling
        if (m != null) {
            val endgame = s.day > s.seasonDays - 10
            val emergency = c.gold < supplyCostLeg(s) + Calc.wagesPerWeek(s)
            val candidates = c.cargo.entries.filter { it.value.contract < 0 && it.value.qty > 0 && m.find(it.key) != null }
                .sortedByDescending { Engine.unitSell(s, it.key).toDouble() * it.value.qty }
            for ((g, lot) in candidates) {
                val keep = if (grand || here != s.grand.target) grandRemaining(s, g) else 0
                val sellable = lot.qty - keep
                if (sellable <= 0) continue
                val avg = lot.cost / max(1, lot.qty)
                val atDest = here == planDest || g !in planGoods || planDest < 0
                val minUnit = when {
                    endgame || emergency -> 0.0
                    atDest -> avg * 1.02
                    else -> avg * 1.35  // en route: only sell if it is already a great price
                }
                val unit = Engine.unitSell(s, g)
                if (unit <= 0 || unit < minUnit) continue
                // largest quantity whose marginal price stays above the floor
                var lo = 1; var hi = sellable
                while (lo < hi) {
                    val mid = (lo + hi + 1) / 2
                    val marginal = Engine.sellQuote(s, g, mid) - Engine.sellQuote(s, g, mid - 1)
                    if (marginal >= minUnit) lo = mid else hi = mid - 1
                }
                if (emergency && !endgame) {
                    val need = supplyCostLeg(s) + Calc.wagesPerWeek(s) - c.gold
                    var q = 1
                    while (q < lo && Engine.sellQuote(s, g, q) < need) q++
                    return Action.Sell(g, q)
                }
                return Action.Sell(g, lo)
            }
        }
        // still broke: sell a camel if we have spare capacity
        if (c.gold < supplyCostLeg(s) && c.camels.size > 2 && Calc.loadRatio(s) < 0.45 && (svc.contains(Service.CAMELS) || svc.contains(Service.MARKET)))
            return Action.SellCamel(c.camels.minBy { it.health }.id)

        // 6. decide where we're going next, then provision for that leg
        val next = nextRoute(s, grand)

        // 7. buying: grand goods first, then trade plan
        if (m != null) {
            if (grand) grandBuy(s, m)?.let { return it }
            else opportunisticGrand(s, m)?.let { return it }
            if (!grand || Calc.netWorth(s) > grandCostEstimate(s) * 1.6 || s.grand.goods.keys.all { grandRemaining(s, it) == 0 }) tradeBuy(s, m)?.let { return it }
        }

        // 8. grow: camels when capacity limited and comfortable
        if (svc.contains(Service.CAMELS) && m != null && c.camels.size < 9 && !grand) {
            val best = m.camelsForSale.maxByOrNull { db.breed(it).capacity / Engine.camelPrice(s, it) }
            if (best != null && c.camels.size < 4 + Calc.netWorth(s) / 700 && c.gold > reserve(s) + Engine.camelPrice(s, best) * 2 + 200) return Action.BuyCamel(best)
        }
        // 9. gear that pays for itself: capacity and water
        if (svc.contains(Service.OUTFITTER) && m != null && c.gold > reserve(s) + 700 && c.items.size < 4 && !grand) {
            m.itemsForSale.filter { id ->
                val d = db.item(id)
                Engine.itemPrice(s, id) < c.gold / 4 && d.mods.any { it.stat in setOf(Stat.CARGO_CAPACITY, Stat.CARGO_CAPACITY_PCT, Stat.WATER_CAPACITY, Stat.SPEED_PCT) }
            }.minByOrNull { Engine.itemPrice(s, it) }?.let { return Action.BuyItem(it) }
        }
        // 10. contracts
        val activeN = s.contracts.count { it.status == ContractStatus.ACTIVE }
        val maxActive = if (kind == BotKind.CONTRACTOR) 4 else 2
        if (activeN < maxActive) {
            val offers = s.contracts.filter { it.status == ContractStatus.OFFERED && it.issuer == here }
                .filter { it.kind != qafila.content.ContractKind.BOUNTY || kind == BotKind.GAMBLER }
                .filter { ct ->
                    val (_, days) = route(s, here, ct.target)
                    val feasible = when (ct.kind) {
                        qafila.content.ContractKind.DELIVERY, qafila.content.ContractKind.PROCURE -> ct.good != null && (c.cargo[ct.good]?.qty ?: 0) >= ct.qty || kind == BotKind.CONTRACTOR
                        qafila.content.ContractKind.RELIEF -> kind == BotKind.CONTRACTOR
                        else -> true
                    }
                    feasible && s.day + days + 3 < ct.deadline && ct.reward > burnPerDay(s) * days * (if (kind == BotKind.CONTRACTOR) 0.8 else 1.3)
                }
            offers.maxByOrNull { it.reward.toDouble() / (1 + route(s, here, it.target).second) }?.let { return Action.AcceptContract(it.id) }
        }
        // 11. supplies for the next leg (and the hop beyond it if the destination is dry)
        if (next != null) {
            val waterNeed = waterNeedFor(s, s.map.routes[next])
            if (c.water < waterNeed && svc.contains(Service.WATER)) {
                val price = Engine.waterUnitPrice(s)
                val target = if (price <= 0.5) Calc.maxWater(s) else min(Calc.maxWater(s), waterNeed + 8)
                val room = (Calc.capacity(s) - Calc.cargoWeight(s)).toInt()
                val q = min(ceil(target - c.water).toInt(), max(room, ceil(waterNeed - c.water).toInt()))
                if (q > 0 && price * q <= c.gold) return Action.BuyWater(q)
            }
            val foodNeed = max(Calc.foodPerDay(s) * 10, foodNeedFor(s, s.map.routes[next]))
            if (c.food < foodNeed * 0.8 && m != null && svc.contains(Service.FOOD)) {
                val room = (Calc.capacity(s) - Calc.cargoWeight(s)).toInt()
                val q = min(ceil(foodNeed + 4 - c.food).toInt(), max(room, ceil(foodNeedFor(s, s.map.routes[next]) - c.food).toInt()))
                if (q > 0 && m.foodPrice * q <= c.gold) return Action.BuyFood(q)
            }
        }
        // 12. ruins, pearl beds and rest
        if (s.node.kind == NodeKind.RUINS && !s.flag("explored_$here") && kind != BotKind.CAUTIOUS) return Action.Explore
        if (s.node.kind == NodeKind.PEARL_BANK && !grand && c.crew.size >= 2 && s.counter("bank_$here") < 4 &&
            c.water > Calc.waterPerDay(s, Biome.COAST, false) * 4 + 10 && c.food > Calc.foodPerDay(s) * 5) return Action.Dive(2)
        if (svc.contains(Service.REST) && (Calc.morale(s) < 30 || c.camels.any { it.health < 30 }) && s.restedHere < 2) return Action.Rest(2)
        // 13. go
        if (next != null) return Action.Travel(next)
        return Action.Rest(1)
    }

    private fun grandBuy(s: GameState, m: Market): Action? {
        val c = s.caravan
        for ((g, _) in s.grand.goods) {
            val need = grandRemaining(s, g) - (c.cargo[g]?.qty ?: 0)
            if (need <= 0 || m.find(g) == null) continue
            val unit = Engine.unitBuy(s, g)
            val late = s.seasonDays - s.day < 40
            if (unit > db.good(g).basePrice * (if (late) 2.5 else 1.6)) continue
            val feeReserve = if (s.grand.feePaid) 0 else (s.grand.fee - otherAssets(s)).coerceAtLeast(0)
            val budget = c.gold - reserve(s) - feeReserve / 2
            var q = min(need, Engine.maxBuy(s, g))
            while (q > 0 && Engine.buyQuote(s, g, q) > budget) q--
            if (q > 0) return Action.Buy(g, q)
        }
        return null
    }

    /** Before committing to the contract, still pick up grand goods when they are clearly cheap. */
    private fun opportunisticGrand(s: GameState, m: Market): Action? {
        val c = s.caravan
        if (Calc.loadRatio(s) > 0.8) return null
        for ((g, _) in s.grand.goods) {
            val need = grandRemaining(s, g) - (c.cargo[g]?.qty ?: 0)
            if (need <= 0 || m.find(g) == null) continue
            val unit = Engine.unitBuy(s, g)
            if (unit > db.good(g).basePrice * 0.85) continue
            val budget = ((c.gold - reserve(s)) * 0.35).toInt()
            var q = min(need, Engine.maxBuy(s, g))
            while (q > 0 && Engine.buyQuote(s, g, q) > budget) q--
            if (q >= 2) return Action.Buy(g, q)
        }
        return null
    }

    private fun otherAssets(s: GameState): Int = s.caravan.cargo.entries.filter { it.key !in s.grand.goods && it.value.contract < 0 }
        .sumOf { (db.goodById[it.key]?.basePrice ?: 0.0) * it.value.qty }.roundToInt()

    private fun tradeBuy(s: GameState, m: Market): Action? {
        val c = s.caravan
        val here = c.node
        if (Calc.loadRatio(s) > 0.9) return null
        val goodsDelivered = s.grand.goods.keys.all { grandRemaining(s, it) == 0 }
        val feeHold = if (goodsDelivered && !s.grand.feePaid) (s.grand.fee * 0.5).toInt() else 0
        val budget = c.gold - reserve(s) - feeHold
        if (budget < 30) return null
        val burn = burnPerDay(s)
        // leave room on the camels for the water and food this leg will need
        val supplyRoom = max(0.0, Calc.maxWater(s) * 0.7 - c.water) + max(0.0, Calc.foodPerDay(s) * 10 - c.food)
        val freeW = Calc.capacity(s) - Calc.cargoWeight(s) - supplyRoom
        val freeV = Calc.volumeCapacity(s) - Calc.cargoVolume(s)
        val maxHops = if (kind == BotKind.CAUTIOUS) 3 else 5
        val hops = s.map.hops(here)
        var best: Triple<String, Int, Int>? = null
        var bestScore = if (planDest >= 0) 2.0 else 4.0
        var bestCapLimited = false
        val spread = s.config.difficulty.priceSpread
        for (mg in m.goods) {
            val g = db.goodById[mg.good] ?: continue
            if (g.restrictedBy.isNotEmpty() && kind != BotKind.GAMBLER) continue
            if (g.category == GoodCategory.ANIMAL && kind == BotKind.CAUTIOUS) continue
            val unitBuy = Engine.unitBuy(s, g.id)
            if (unitBuy <= 0) continue
            val avail = Markets.available(s, m, mg)
            if (avail <= 0) continue
            val capQ = min(if (g.weight > 0) (freeW / g.weight).toInt() else 999, if (g.volume > 0) (freeV / g.volume).toInt() else 999)
            val goldQ = (budget / unitBuy.toDouble()).toInt()
            val qMax = minOf(avail, capQ, goldQ, 250)
            if (qMax <= 0) continue
            val sizeHere = sizeAt(s, here)
            for ((dest, snap) in s.knownPrices) {
                if (dest == here) continue
                if (planDest >= 0 && dest != planDest) continue
                if (hops[dest] !in 1..maxHops) continue
                val sellUnit = snap.sell[g.id] ?: continue
                if (sellUnit <= unitBuy) continue
                val (_, days) = route(s, here, dest)
                val age = s.day - snap.day
                val conf = if (age < 8) 1.0 else if (age < 20) 0.85 else 0.7
                val sizeD = sizeAt(s, dest)
                for (frac in doubleArrayOf(1.0, 0.7, 0.45, 0.25)) {
                    val q = max(1, (qMax * frac).toInt())
                    val cost = estTotal(g, unitBuy, sizeHere, q, false, spread)
                    val rev = estTotal(g, sellUnit, sizeD, q, true, spread) * conf
                    val profit = rev - cost - (if (planDest >= 0) 0.0 else burn * days * 0.5)
                    val score = profit / max(1, days)
                    if (score > bestScore) { bestScore = score; best = Triple(g.id, q, dest); bestCapLimited = frac == 1.0 && q == capQ }
                }
            }
        }
        val b = best ?: return null
        planDest = b.third
        planGoods.add(b.first)
        lastCapLimited = bestCapLimited
        // confirm affordability with the exact quote
        var q = b.second
        while (q > 0 && Engine.buyQuote(s, b.first, q) > budget) q = (q * 0.85).toInt()
        return if (q > 0) Action.Buy(b.first, q) else null
    }

    private fun nextRoute(s: GameState, grand: Boolean): Int? {
        val here = s.caravan.node
        val all = s.map.routesFrom(here)
        val ok = all.filter { waterable(s, it) && (kind != BotKind.CAUTIOUS || it.danger <= 6) }.ifEmpty { all }
        fun toward(target: Int): Int? {
            if (target < 0 || target == here) return null
            val p = route(s, here, target).first
            if (p.size < 2) return null
            val r = s.map.routeBetween(p[0], p[1]) ?: return null
            return if (r in ok || ok.size == all.size) r.id else ok.minByOrNull { s.map.hops(it.other(here))[target] }?.id
        }
        // short of water and nothing to buy here: head for the nearest water
        if (!hasWater(s, here)) {
            val safe = all.filter { s.caravan.water >= Calc.waterPerDay(s, it.biome, true) * (Calc.travelDays(s, it) + 1) * 1.1 }
            val wet = safe.filter { hasWater(s, it.other(here)) }
            if (wet.isNotEmpty() && all.none { r -> s.caravan.water >= waterNeedFor(s, r, 1.1) && r in ok }) return wet.minBy { Calc.travelDays(s, it) }.id
        }
        val haveAllGrand = s.grand.goods.keys.all { grandRemaining(s, it) <= (s.caravan.cargo[it]?.qty ?: 0) }
        val goodsDelivered = s.grand.goods.keys.all { grandRemaining(s, it) == 0 }
        // deliver goods as soon as the set is complete (protects them from raids and spoilage)
        if (haveAllGrand && !goodsDelivered) toward(s.grand.target)?.let { return it }
        // goods delivered: come back once the fee is in hand
        if (goodsDelivered && !s.grand.feePaid && s.caravan.gold >= s.grand.fee + 20) toward(s.grand.target)?.let { return it }
        // urgent contracts
        s.contracts.filter { it.status == ContractStatus.ACTIVE && it.target != here && (it.kind !in setOf(qafila.content.ContractKind.DELIVERY, qafila.content.ContractKind.PROCURE) || (s.caravan.cargo[it.good]?.qty ?: 0) >= it.qty) }
            .minByOrNull { it.deadline }?.let { ct -> toward(ct.target)?.let { return it } }
        if (planDest >= 0) toward(planDest)?.let { return it }
        if (grand) grandSource(s)?.let { src -> toward(src)?.let { return it } }
        // explore toward the nearest market we have no prices for
        if (exploreTarget < 0 || exploreTarget == here) {
            val hops = s.map.hops(here)
            exploreTarget = s.markets.keys.filter { it != here && (s.knownPrices[it]?.let { snap -> s.day - snap.day > 25 } ?: true) }
                .minByOrNull { hops[it] + rng.nextDouble() } ?: -1
        }
        toward(exploreTarget)?.let { return it }
        return rng.pickOrNull(ok)?.id
    }

    private fun grandSource(s: GameState): Int? {
        val here = s.caravan.node
        val missing = s.grand.goods.keys.filter { grandRemaining(s, it) - (s.caravan.cargo[it]?.qty ?: 0) > 0 }
        if (missing.isEmpty()) return s.grand.target
        val hops = s.map.hops(here)
        // known cheap sellers of a missing good (displayed buy price under 1.1× base)
        val known = s.knownPrices.filter { (node, snap) -> node != here && missing.any { g -> (snap.buy[g] ?: Int.MAX_VALUE) < db.good(g).basePrice * 1.1 } }.keys
        known.minByOrNull { hops[it] }?.let { return it }
        // otherwise any market selling a missing good
        val any = s.knownPrices.filter { (node, snap) -> node != here && missing.any { snap.buy.containsKey(it) } }.keys
        return any.minByOrNull { hops[it] }
    }
}

/** Runs a bot through a full season. Returns the final state. */
fun playSeason(config: RunConfig, bot: Bot, maxActions: Int = 6000, onAction: ((GameState, Action) -> Unit)? = null): GameState {
    val s = NewRun.create(config)
    fun apply(a: Action): ActionResult { onAction?.invoke(s, a); return Engine.apply(s, a) }
    var n = 0
    while (s.phase != Phase.ENDED && n < maxActions) {
        val r = apply(bot.decide(s))
        if (!r.ok) {
            // fall back to something always legal
            val fallback = when (s.phase) {
                Phase.AT_NODE -> s.map.routesFrom(s.caravan.node).firstOrNull { Engine.canTravel(s, it.id).ok }?.let { Action.Travel(it.id) } ?: Action.Rest(1)
                Phase.EVENT -> if (s.event!!.chosen >= 0) Action.Continue else Action.Choose(Content.db.event(s.event!!.event).choices.indexOfFirst { Events.choiceAvailable(s, it) }.coerceAtLeast(0))
                Phase.ENCOUNTER -> if (s.encounter!!.finished) Action.Continue else Action.Combat(CombatMove.SURRENDER)
                else -> Action.Continue
            }
            val r2 = apply(fallback)
            if (!r2.ok && s.phase == Phase.AT_NODE) {
                // stuck (e.g. overloaded, no camels): drop cargo or rest
                val heavy = s.caravan.cargo.entries.firstOrNull { it.value.contract < 0 }
                if (heavy != null) apply(Action.Drop(heavy.key, max(1, heavy.value.qty / 2)))
                else if (!apply(Action.Rest(1)).ok) apply(Action.AbandonRun)
            }
        }
        n++
    }
    if (s.phase != Phase.ENDED) Scoring.finish(s, EndReason.ABANDONED)
    return s
}
