package qafila.bot

import qafila.content.*
import qafila.core.Rng
import qafila.model.*
import qafila.sim.*
import qafila.state.*
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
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
 * Configurable trader. GREEDY chases margins, CAUTIOUS keeps reserves and avoids danger,
 * CONTRACTOR prefers contracts, GAMBLER takes risks and smuggles.
 */
class TraderBot(private val kind: BotKind, private val rng: Rng) : Bot {
    override val name = kind.name.lowercase()
    private var plannedDest = -1
    private var plannedGood: String? = null
    private val db get() = Content.db
    private val risk = when (kind) { BotKind.GAMBLER -> 0.8; BotKind.CAUTIOUS -> 0.1; else -> 0.4 }

    override fun decide(s: GameState): Action {
        return when (s.phase) {
            Phase.EVENT -> eventChoice(s, rng, risk)
            Phase.ENCOUNTER -> combat(s)
            Phase.TRAVELING -> Action.Continue
            Phase.ENDED -> Action.AbandonRun
            Phase.AT_NODE -> atNode(s)
        }
    }

    private fun combat(s: GameState): Action {
        val enc = s.encounter!!
        if (enc.finished) return Action.Continue
        val moves = Combat.moves(s)
        val guards = Combat.guards(s)
        val def = db.enemy(enc.enemy)
        val hpFrac = enc.hp / enc.maxHp
        val neg = Combat.negotiateChance(s)
        // cheap bribe
        val bribe = Combat.bribeCost(s)
        if (kind == BotKind.CAUTIOUS && bribe != null && bribe < s.caravan.gold * 0.15) return Action.Combat(CombatMove.BRIBE)
        if (neg >= 0.6 && moves.any { it.first == CombatMove.NEGOTIATE }) return Action.Combat(CombatMove.NEGOTIATE)
        if (guards.isNotEmpty() && (guards.size >= 2 || hpFrac < 0.5 || kind == BotKind.GAMBLER)) {
            if (enc.intent == qafila.content.IntentType.HEAVY_ATTACK) moves.firstOrNull { it.first == CombatMove.SHIELD }?.let { return Action.Combat(it.first, it.second) }
            moves.firstOrNull { it.first == CombatMove.VOLLEY }?.let { return Action.Combat(it.first, it.second) }
            if (enc.resolve / enc.maxResolve < 0.5) moves.firstOrNull { it.first == CombatMove.INTIMIDATE }?.let { return Action.Combat(it.first, it.second) }
            val strike = moves.filter { it.first == CombatMove.STRIKE }.maxByOrNull { m -> m.second?.let { id -> db.crewById[id]?.skills?.get(Skill.COMBAT) } ?: 0 }
            if (strike != null) return Action.Combat(strike.first, strike.second)
        }
        if (bribe != null && bribe < s.caravan.gold * 0.3) return Action.Combat(CombatMove.BRIBE)
        if (neg >= 0.4) return Action.Combat(CombatMove.NEGOTIATE)
        if (Combat.fleeChance(s) >= 0.5) return Action.Combat(CombatMove.FLEE)
        if (def.kind == EnemyKind.BEAST || Engine.cargoValue(s) < 150) return Action.Combat(CombatMove.STRIKE, guards.firstOrNull()?.id)
        return Action.Combat(CombatMove.SURRENDER)
    }

    private fun knownSell(s: GameState, node: Int, good: String): Int? {
        // bots read the same price memory a player has (visited / rumour snapshots)
        return s.knownPrices[node]?.sell?.get(good)
    }

    private fun atNode(s: GameState): Action {
        val c = s.caravan
        val here = c.node
        val m = Engine.market(s)
        val svc = Engine.services(s)

        // 1. grand contract
        if (here == s.grand.target) {
            val carrying = s.grand.goods.keys.any { (c.cargo[it]?.takeIf { l -> l.contract < 0 }?.qty ?: 0) > 0 && (s.grand.delivered[it] ?: 0) < s.grand.goods[it]!! }
            val goodsDone = s.grand.goods.all { (g, q) -> (s.grand.delivered[g] ?: 0) >= q }
            if (carrying || (goodsDone && c.gold >= s.grand.fee && !s.grand.feePaid)) return Action.DeliverGrand
        }
        // 2. contracts
        for (ct in s.contracts.filter { it.status == ContractStatus.ACTIVE }) if (Contracts.canDeliver(s, ct)) return Action.DeliverContract(ct.id)
        // 3. repay debt when flush
        if (c.debt > 0 && svc.contains(Service.MONEYLENDER) && c.gold > c.debt + 200) return Action.Repay(c.debt)
        // 4. heal if needed
        if (svc.contains(Service.HEALER) && Engine.healCost(s) in 1..(c.gold / 6) && (c.crew.any { it.wounded > 0 } || c.leaderHealth < 60)) return Action.Heal
        // 4b. emergency: raise cash for supplies by selling anything sellable, then camels
        val needCash = supplyCost(s) + Calc.wagesPerWeek(s)
        if (c.gold < needCash) {
            if (m != null) {
                val lot = c.cargo.entries.filter { it.value.contract < 0 && it.value.qty > 0 && m.find(it.key) != null }
                    .maxByOrNull { Engine.unitSell(s, it.key) * it.value.qty }
                if (lot != null) {
                    val need = needCash - c.gold
                    var q = 1
                    while (q < lot.value.qty && Engine.sellQuote(s, lot.key, q) < need) q++
                    return Action.Sell(lot.key, q)
                }
            }
            if (c.camels.size > 2 && (svc.contains(Service.CAMELS) || svc.contains(Service.MARKET)) && Calc.loadRatio(s) < 0.5) {
                return Action.SellCamel(c.camels.minBy { it.health }.id)
            }
        }
        // 5. sell
        if (m != null) {
            for ((g, lot) in c.cargo.toList()) {
                if (lot.contract >= 0 || lot.qty <= 0) continue
                if (m.find(g) == null) continue
                val keep = grandKeep(s, g)
                val sellable = lot.qty - keep
                if (sellable <= 0) continue
                val unit = Engine.unitSell(s, g)
                val avg = lot.cost / max(1, lot.qty)
                val endgame = s.day > s.seasonDays - 12
                val margin = if (kind == BotKind.CAUTIOUS) 1.1 else 1.18
                if (unit >= avg * margin || endgame || (avg == 0.0 && unit > 0)) {
                    // sell in chunks to avoid crashing price
                    val q = min(sellable, max(1, chunk(s, g, sellable, avg)))
                    if (q > 0) return Action.Sell(g, q)
                }
            }
        }
        // 6. supplies for the next leg
        val nextRoute = chooseRoute(s)
        if (nextRoute != null) {
            val route = s.map.routes[nextRoute]
            val days = Calc.travelDays(s, route) + 1
            val waterNeed = Calc.waterPerDay(s, route.biome, true) * days * (if (kind == BotKind.CAUTIOUS) 2.0 else 1.6) + 4
            if (c.water < waterNeed && svc.contains(Service.WATER)) {
                val q = ceil(min(Calc.maxWater(s), waterNeed + 10) - c.water).toInt()
                if (q > 0 && Engine.waterUnitPrice(s) * q <= c.gold) return Action.BuyWater(q)
            }
            val foodNeed = Calc.foodPerDay(s) * days * 1.8 + 4
            if (c.food < foodNeed && m != null && svc.contains(Service.FOOD)) {
                val q = ceil(foodNeed + 6 - c.food).toInt()
                if (q > 0 && m.foodPrice * q <= c.gold) return Action.BuyFood(q)
            }
        }
        // 7. grow: camels when capacity-bound and rich
        if (svc.contains(Service.CAMELS) && m != null && c.camels.size < 12) {
            val cheapest = m.camelsForSale.minByOrNull { Engine.camelPrice(s, it) }
            val reserve = reserve(s)
            if (cheapest != null && Calc.loadRatio(s) > 0.0 && c.gold > reserve + Engine.camelPrice(s, cheapest) * 3 && c.camels.size < 4 + c.gold / 500) return Action.BuyCamel(cheapest)
        }
        // 8. hire missing key roles
        if (svc.contains(Service.HIRE) && m != null && c.crew.size < minOf(5, c.camels.size + 1) && c.gold > reserve(s) + 300) {
            val want = listOf(Role.GUIDE, Role.GUARD, Role.COOK, Role.NEGOTIATOR)
            for (r in want) if (!Calc.hasRole(s, r)) {
                m.crewForHire.firstOrNull { db.crewById[it]?.role == r }?.let { return Action.Hire(it) }
            }
        }
        // 9. gear
        if (svc.contains(Service.OUTFITTER) && m != null && c.gold > reserve(s) + 500) {
            m.itemsForSale.filter { Engine.itemPrice(s, it) < c.gold / 5 }.maxByOrNull { db.item(it).price }?.let { return Action.BuyItem(it) }
        }
        // 10. contracts (contractor prioritises)
        if (kind == BotKind.CONTRACTOR || rng.chance(0.3)) {
            val active = s.contracts.count { it.status == ContractStatus.ACTIVE }
            val offer = s.contracts.filter { it.status == ContractStatus.OFFERED && it.issuer == here }
                .filter { it.kind != qafila.content.ContractKind.BOUNTY || kind == BotKind.GAMBLER }
                .maxByOrNull { it.reward.toDouble() / max(1, s.map.hops(here)[it.target]) }
            if (offer != null && active < (if (kind == BotKind.CONTRACTOR) 4 else 2)) return Action.AcceptContract(offer.id)
        }
        // 11. buy goods for the plan
        if (m != null) buyPlan(s, m)?.let { return it }
        // 12. coffeehouse gossip once per visit
        if (svc.contains(Service.COFFEEHOUSE) && s.counter("rumor_$here") < s.day && c.gold > 20) return Action.HearRumors
        // 13. explore ruins
        if (s.node.kind == NodeKind.RUINS && !s.flag("explored_$here")) return Action.Explore
        // 14. rest if worn out
        if (svc.contains(Service.REST) && (Calc.morale(s) < 35 || c.camels.any { it.health < 35 }) && s.restedHere < 3) return Action.Rest(2)
        // 15. travel
        if (nextRoute != null) return Action.Travel(nextRoute)
        return Action.Rest(1)
    }

    private fun chunk(s: GameState, g: String, have: Int, avg: Double): Int {
        // binary search the largest quantity whose average unit price still beats cost
        var lo = 1
        var hi = have
        val margin = 1.05
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            val avgUnit = Engine.sellQuote(s, g, mid).toDouble() / mid
            if (avgUnit >= avg * margin || avg == 0.0) lo = mid else hi = mid - 1
        }
        return lo
    }

    private fun reserve(s: GameState): Int = Calc.wagesPerWeek(s) * 2 + supplyCost(s) * 2 + 40 + (if (kind == BotKind.CAUTIOUS) 120 else 0)

    /** Cost of water and food for a typical 4-day leg at local prices. */
    private fun supplyCost(s: GameState): Int {
        val m = Engine.market(s)
        val water = Calc.waterPerDay(s, Biome.SAND, true) * 4 * (if (Engine.services(s).contains(Service.WATER)) Engine.waterUnitPrice(s).coerceAtMost(3.0) else 0.0)
        val food = Calc.foodPerDay(s) * 4 * (m?.foodPrice ?: 1.5)
        return (water + food).roundToInt() + 5
    }

    private fun grandKeep(s: GameState, g: String): Int {
        val need = s.grand.goods[g] ?: return 0
        return max(0, need - (s.grand.delivered[g] ?: 0))
    }

    private fun grandMode(s: GameState): Boolean {
        val remainingValue = s.grand.goods.entries.sumOf { (g, q) -> (q - (s.grand.delivered[g] ?: 0)).coerceAtLeast(0) * (db.goodById[g]?.basePrice ?: 0.0) * 1.3 }
        val budget = Calc.netWorth(s)
        val late = s.day > s.seasonDays * 0.55
        return budget > s.grand.fee + remainingValue + 150 || late
    }

    private fun buyPlan(s: GameState, m: Market): Action? {
        val c = s.caravan
        val here = c.node
        val reserve = reserve(s) + (if (grandMode(s)) s.grand.fee.coerceAtMost(c.gold / 2) else 0)
        // grand goods first when in grand mode
        if (grandMode(s)) {
            for ((g, _) in s.grand.goods) {
                val need = grandKeep(s, g) - (c.cargo[g]?.qty ?: 0)
                if (need <= 0) continue
                if (m.find(g) == null) continue
                val unit = Engine.unitBuy(s, g)
                if (unit > db.good(g).basePrice * 1.6 && s.day < s.seasonDays * 0.8) continue
                val q = min(need, Engine.maxBuy(s, g))
                if (q > 0 && Engine.buyQuote(s, g, q) <= c.gold - reserve / 2) return Action.Buy(g, q)
            }
        }
        if (Calc.loadRatio(s) > 0.92) return null
        if (c.gold - reserve < 25) return null
        val hops = s.map.hops(here)
        var bestGood: String? = null
        var bestQty = 0
        var bestDest = -1
        var bestScore = 0.0
        for (mg in m.goods) {
            val g = db.goodById[mg.good] ?: continue
            if (g.restrictedBy.isNotEmpty() && kind != BotKind.GAMBLER) continue
            val buyUnit = Engine.unitBuy(s, g.id)
            if (buyUnit <= 0) continue
            for ((node, snap) in s.knownPrices) {
                if (node == here) continue
                val h = hops[node]
                if (h !in 1..(if (kind == BotKind.CAUTIOUS) 2 else 4)) continue
                val sellUnit = snap.sell[g.id] ?: continue
                val age = s.day - snap.day
                val conf = if (age < 10) 1.0 else if (age < 25) 0.8 else 0.6
                val maxQ = Engine.maxBuy(s, g.id)
                val budgetQ = ((c.gold - reserve) / max(1, buyUnit))
                val q = min(maxQ, min(budgetQ, if (g.basePrice > 60) 12 else 80))
                if (q <= 0) continue
                // assume the destination price slides as we sell: use 80% of quoted
                val profit = (sellUnit * 0.82 * conf - buyUnit) * q
                val days = h * 4.0
                val score = profit / days
                if (score > bestScore) { bestScore = score; bestGood = g.id; bestQty = q; bestDest = node }
            }
        }
        if (bestGood != null && bestScore > 6) {
            plannedDest = bestDest
            plannedGood = bestGood
            return Action.Buy(bestGood, bestQty)
        }
        // speculative: obviously cheap goods, modest quantity
        if (kind != BotKind.CAUTIOUS && Calc.loadRatio(s) < 0.6) {
            val cheap = m.goods.filter { mg ->
                val g = db.goodById[mg.good] ?: return@filter false
                g.restrictedBy.isEmpty() && g.category != GoodCategory.ANIMAL && Engine.unitBuy(s, g.id) < g.basePrice * 0.62
            }.minByOrNull { Engine.unitBuy(s, it.good).toDouble() / db.good(it.good).basePrice }
            if (cheap != null) {
                val g = db.good(cheap.good)
                val budget = (c.gold - reserve) * 0.4
                val q = min(Engine.maxBuy(s, g.id), (budget / max(1, Engine.unitBuy(s, g.id))).toInt()).coerceAtMost(if (g.basePrice > 60) 6 else 40)
                if (q >= 3) return Action.Buy(g.id, q)
            }
        }
        return null
    }

    private var routeKey = ""
    private var routeCached: Int? = null

    private fun chooseRoute(s: GameState): Int? {
        val key = "${s.day}:${s.caravan.node}:$plannedDest:${s.contracts.count { it.status == ContractStatus.ACTIVE }}"
        if (key == routeKey) return routeCached
        routeKey = key
        routeCached = chooseRouteFresh(s)
        return routeCached
    }

    private fun waterable(s: GameState, r: Route): Boolean {
        val days = Calc.travelDays(s, r) + 1
        return Calc.waterPerDay(s, r.biome, true) * days * 1.15 <= Calc.maxWater(s)
    }

    private fun chooseRouteFresh(s: GameState): Int? {
        val here = s.caravan.node
        val all = s.map.routesFrom(here)
        val routes = all.filter { waterable(s, it) }.ifEmpty { all }
        if (routes.isEmpty()) return null
        // destination preference
        val grandReady = s.grand.goods.all { (g, q) -> (s.grand.delivered[g] ?: 0) + (s.caravan.cargo[g]?.qty ?: 0) >= q }
        val target = when {
            grandReady && here != s.grand.target -> s.grand.target
            s.contracts.any { it.status == ContractStatus.ACTIVE && it.target != here } ->
                s.contracts.filter { it.status == ContractStatus.ACTIVE && it.target != here }.minBy { it.deadline }.target
            plannedDest >= 0 && plannedDest != here && s.caravan.cargo.isNotEmpty() -> plannedDest
            grandMode(s) -> grandSource(s) ?: -1
            else -> -1
        }
        if (target >= 0) {
            val path = s.map.path(here, target)
            if (path.size >= 2) {
                val r = s.map.routeBetween(path[0], path[1])
                if (r != null && (kind != BotKind.CAUTIOUS || r.danger <= 7) && r in routes) return r.id
            }
        }
        if (plannedDest == here) plannedDest = -1
        // explore: prefer unvisited market neighbours, low danger for cautious
        return rng.weighted(routes) { r ->
            val o = s.map.nodes[r.other(here)]
            var w = 1.0
            if (!o.visited) w *= 2.5
            if (s.markets.containsKey(o.id)) w *= 1.8
            if (kind == BotKind.CAUTIOUS) w /= (1 + r.danger * 0.4)
            if (kind == BotKind.GAMBLER) w *= (1 + r.danger * 0.1)
            w
        }?.id
    }

    private fun grandSource(s: GameState): Int? {
        val here = s.caravan.node
        val hops = s.map.hops(here)
        val missing = s.grand.goods.keys.filter { grandKeep(s, it) - (s.caravan.cargo[it]?.qty ?: 0) > 0 }
        if (missing.isEmpty()) return s.grand.target
        // prefer known producers of a missing good
        return s.markets.values.filter { mk -> missing.any { g -> db.archetype(s.map.nodes[mk.node].archetype).produces.containsKey(g) } && mk.node != here }
            .filter { s.map.nodes[it.node].known }
            .minByOrNull { hops[it.node] }?.node
    }
}

/** Runs a bot through a full season. Returns the final state. */
fun playSeason(config: RunConfig, bot: Bot, maxActions: Int = 6000, onAction: ((GameState, Action) -> Unit)? = null): GameState {
    val s = NewRun.create(config)
    var n = 0
    var fails = 0
    while (s.phase != Phase.ENDED && n < maxActions) {
        val a = bot.decide(s)
        val r = Engine.apply(s, a)
        onAction?.invoke(s, a)
        if (!r.ok) {
            fails++
            // fall back to something always legal
            val fallback = when (s.phase) {
                Phase.AT_NODE -> s.map.routesFrom(s.caravan.node).firstOrNull { Engine.canTravel(s, it.id).ok }?.let { Action.Travel(it.id) } ?: Action.Rest(1)
                Phase.EVENT -> if (s.event!!.chosen >= 0) Action.Continue else Action.Choose(Content.db.event(s.event!!.event).choices.indexOfFirst { Events.choiceAvailable(s, it) }.coerceAtLeast(0))
                Phase.ENCOUNTER -> if (s.encounter!!.finished) Action.Continue else Action.Combat(CombatMove.SURRENDER)
                else -> Action.Continue
            }
            val r2 = Engine.apply(s, fallback)
            if (!r2.ok && s.phase == Phase.AT_NODE) {
                // stuck (e.g. overloaded, no camels): drop cargo or rest
                val heavy = s.caravan.cargo.entries.firstOrNull { it.value.contract < 0 }
                if (heavy != null) Engine.apply(s, Action.Drop(heavy.key, max(1, heavy.value.qty / 2)))
                else if (Engine.apply(s, Action.Rest(1)).ok.not()) Engine.apply(s, Action.AbandonRun)
            }
        }
        n++
    }
    if (s.phase != Phase.ENDED) Scoring.finish(s, EndReason.ABANDONED)
    return s
}
