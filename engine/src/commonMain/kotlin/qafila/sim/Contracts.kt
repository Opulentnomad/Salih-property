package qafila.sim

import qafila.content.*
import qafila.core.L
import qafila.model.NodeKind
import qafila.state.*
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object Contracts {
    private val db get() = Content.db

    fun refreshBoard(s: GameState, node: Int) {
        Offers.refresh(s, node)
        val arch = db.archetype(s.map.nodes[node].archetype)
        if (Service.CONTRACTS !in arch.services) return
        val key = "board_$node"
        if (s.counter(key) > s.day && s.contracts.any { it.issuer == node && it.status == ContractStatus.OFFERED }) return
        s.counters[key] = s.day + 9
        s.contracts.removeAll { it.issuer == node && it.status == ContractStatus.OFFERED }
        val n = s.rngWorld.range(2, if (s.map.nodes[node].kind == NodeKind.GREAT_MARKET) 5 else 4)
        repeat(n) { generate(s, node, null)?.let { s.contracts.add(it) } }
        // keep the list bounded
        val old = s.contracts.filter { it.status == ContractStatus.DONE || it.status == ContractStatus.FAILED || it.status == ContractStatus.TAKEN_BY_RIVAL || it.status == ContractStatus.EXPIRED }
        if (old.size > 30) s.contracts.removeAll(old.take(old.size - 30).toSet())
    }

    fun offerFromTemplate(s: GameState, templateId: String): Contract? {
        val c = generate(s, s.journey?.to ?: s.caravan.node, db.contractById[templateId]) ?: return null
        s.contracts.add(c)
        return c
    }

    fun generate(s: GameState, issuer: Int, forced: ContractTemplate?): Contract? {
        // a private stream: unlock-dependent filtering must not shift the world stream between profiles
        val rng = s.rngWorld.fork(issuer.toLong() + 7)
        val issuerNode = s.map.nodes[issuer]
        val template = forced ?: rng.weighted(db.contracts.filter { t ->
            (t.factions.isEmpty() || issuerNode.faction in t.factions) && Calc.rep(s, issuerNode.faction) >= t.minRep &&
                (t.unlock == null || "unlock:${t.unlock}" in s.flags)
        }) { it.weight } ?: return null
        val hops = s.map.hops(issuer)
        val targets = s.map.nodes.filter { n ->
            val h = hops[n.id]
            h in template.hopsMin..template.hopsMax && when (template.kind) {
                ContractKind.SURVEY -> n.kind == NodeKind.RUINS || n.kind == NodeKind.PASS || n.kind == NodeKind.WELL
                ContractKind.RELIEF -> n.kind == NodeKind.WELL || n.kind == NodeKind.CAMP || n.kind == NodeKind.OASIS
                ContractKind.PROCURE, ContractKind.BOUNTY -> true
                else -> s.markets.containsKey(n.id)
            }
        }
        val target = if (template.kind == ContractKind.PROCURE || template.kind == ContractKind.BOUNTY) issuer
        else rng.pickOrNull(targets)?.id ?: return null
        val dist = if (target == issuer) max(2, rng.range(template.hopsMin, template.hopsMax)) else hops[target]
        var good: String? = null
        var qty = 0
        var value = 0.0
        when (template.kind) {
            ContractKind.DELIVERY, ContractKind.PROCURE -> {
                val pool = db.goods.filter { g ->
                    (template.goods.isEmpty() || g.id in template.goods) &&
                        (template.categories.isEmpty() || g.category in template.categories) &&
                        g.restrictedBy.isEmpty() && (g.unlock == null) &&
                        (template.kind == ContractKind.PROCURE || s.markets[target]?.find(g.id) != null || template.goods.isNotEmpty())
                }
                val g = rng.pickOrNull(pool) ?: return null
                good = g.id
                val base = rng.range(template.qtyMin, max(template.qtyMin, template.qtyMax))
                qty = max(1, (base * (if (g.basePrice > 60) 0.35 else if (g.basePrice > 25) 0.7 else 1.0)).roundToInt())
                value = g.basePrice * qty
            }
            ContractKind.RELIEF -> { qty = rng.range(max(10, template.qtyMin), max(15, template.qtyMax)); value = qty * 3.0 }
            else -> {}
        }
        val baseReward = when (template.kind) {
            ContractKind.DELIVERY -> value * 0.45 + dist * 28
            ContractKind.PROCURE -> value * 0.55 + dist * 30
            ContractKind.COURIER -> 40.0 + dist * 42
            ContractKind.ESCORT -> 50.0 + dist * 50
            ContractKind.SURVEY -> 60.0 + dist * 35
            ContractKind.BOUNTY -> 140.0 + dist * 20
            ContractKind.RELIEF -> value * 1.6 + dist * 30
        }
        val reward = (baseReward * template.rewardMul * Calc.pct(s, qafila.model.Stat.CONTRACT_REWARD_PCT) *
            (if (Calc.standing(Calc.rep(s, issuerNode.faction)) >= Standing.FRIENDLY) 1.15 else 1.0) *
            (if (issuerNode.kind == NodeKind.GREAT_MARKET && Calc.rep(s, "great_market") >= 20) 1.1 else 1.0)).roundToInt()
        val deadline = s.day + 8 + dist * 7 + (if (template.kind == ContractKind.PROCURE) 10 else 0)
        val enemy = if (template.kind == ContractKind.BOUNTY) db.enemies.filter { it.kind == EnemyKind.RAIDERS || it.kind == EnemyKind.OUTLAWS }.let { rng.pickOrNull(it)?.id } else null
        return Contract(
            id = s.newId(), template = template.id, kind = template.kind, issuer = issuer, target = target,
            good = good, qty = qty, deadline = deadline, reward = reward, rep = template.rep,
            faction = issuerNode.faction, enemy = enemy,
        )
    }

    fun title(s: GameState, c: Contract): L = fill(s, db.contractById[c.template]?.title ?: c.kind.label, c)
    fun desc(s: GameState, c: Contract): L = fill(s, db.contractById[c.template]?.desc ?: L.EMPTY, c)

    private fun fill(s: GameState, t: L, c: Contract): L =
        t.fill("issuer" to Names.node(s, c.issuer), "target" to Names.node(s, c.target), "good" to (c.good?.let { Names.good(it) } ?: L("", "")))
            .fillRaw("qty" to "${c.qty}", "deadline" to "${c.deadline}", "reward" to "${c.reward}")

    fun accept(s: GameState, id: Int): ActionResult {
        if (s.phase != Phase.AT_NODE) return ActionResult.fail("لست في محطة.", "You're not at a stop.")
        val c = s.contracts.firstOrNull { it.id == id && it.status == ContractStatus.OFFERED && it.issuer == s.caravan.node }
            ?: return ActionResult.fail("العقد غير متاح.", "That contract isn't available.")
        if (s.contracts.count { it.status == ContractStatus.ACTIVE } >= Engine.MAX_ACTIVE_CONTRACTS)
            return ActionResult.fail("لا تستطيع حمل أكثر من أربعة عقود.", "You can't hold more than four contracts.")
        c.status = ContractStatus.ACTIVE
        if (c.kind == ContractKind.BOUNTY) c.progress = s.counter("raiders_beaten")
        if (c.kind == ContractKind.COURIER) {
            // the parcel takes a little space
            s.caravan.cargo["__parcel_${c.id}"] = CargoLot(1, 0.0, contract = c.id)
        }
        s.log(L("قبلت عقدًا: {t}", "Accepted a contract: {t}").fill("t" to title(s, c)), LogKind.CONTRACT)
        return ActionResult.OK
    }

    fun abandon(s: GameState, id: Int): ActionResult {
        val c = s.contracts.firstOrNull { it.id == id && it.status == ContractStatus.ACTIVE } ?: return ActionResult.fail("لا عقد كهذا.", "No such contract.")
        fail(s, c)
        return ActionResult.OK
    }

    private fun fail(s: GameState, c: Contract) {
        c.status = ContractStatus.FAILED
        s.caravan.cargo.remove("__parcel_${c.id}")
        c.faction?.let { Events.changeRep(s, it, -c.rep - 2, null) }
        s.stats.contractsFailed++
        s.log(L("فشل عقد: {t}", "Contract failed: {t}").fill("t" to title(s, c)), LogKind.WARN)
    }

    private fun complete(s: GameState, c: Contract) {
        c.status = ContractStatus.DONE
        s.caravan.cargo.remove("__parcel_${c.id}")
        s.caravan.gold += c.reward
        s.counters["income_contracts"] = s.counter("income_contracts") + c.reward
        c.faction?.let { Events.changeRep(s, it, c.rep, null) }
        when (c.kind) {
            ContractKind.BOUNTY -> Events.changeRep(s, "road_wardens", 4, null)
            ContractKind.COURIER -> Events.changeRep(s, "scribes", 1, null)
            else -> {}
        }
        if (c.good != null && db.goodById[c.good]?.category == qafila.model.GoodCategory.TEXTILE) Events.changeRep(s, "weavers", 2, null)
        s.stats.contractsDone++
        c.faction?.let { s.flags.add("cfac:$it") }
        s.log(L("أنجزت عقدًا: {t} (+{r} دينار)", "Contract fulfilled: {t} (+{r} dinars)").fill("t" to title(s, c)).fillRaw("r" to "${c.reward}"), LogKind.GOOD)
    }

    fun canDeliver(s: GameState, c: Contract): Boolean {
        if (c.status != ContractStatus.ACTIVE || s.phase != Phase.AT_NODE || s.caravan.node != c.target) return false
        return when (c.kind) {
            ContractKind.DELIVERY, ContractKind.PROCURE -> (s.caravan.cargo[c.good]?.takeIf { it.contract < 0 }?.qty ?: 0) >= c.qty - c.delivered
            ContractKind.RELIEF -> s.caravan.water + s.caravan.food >= c.qty
            ContractKind.BOUNTY -> s.counter("raiders_beaten") >= c.progress + 1
            else -> true
        }
    }

    fun deliver(s: GameState, id: Int): ActionResult {
        val c = s.contracts.firstOrNull { it.id == id } ?: return ActionResult.fail("لا عقد كهذا.", "No such contract.")
        if (!canDeliver(s, c)) return ActionResult.fail("لا تستطيع تسليم هذا العقد الآن.", "You can't fulfil that contract right now.")
        when (c.kind) {
            ContractKind.DELIVERY, ContractKind.PROCURE -> {
                val lot = s.caravan.cargo[c.good]!!
                val n = c.qty - c.delivered
                val avg = lot.cost / max(1, lot.qty)
                lot.qty -= n; lot.cost -= avg * n
                if (lot.qty <= 0) s.caravan.cargo.remove(c.good)
                c.delivered = c.qty
            }
            ContractKind.RELIEF -> {
                var need = c.qty.toDouble()
                val w = min(s.caravan.water, need * 0.6); s.caravan.water -= w; need -= w
                val f = min(s.caravan.food, need); s.caravan.food -= f; need -= f
                if (need > 0) { val w2 = min(s.caravan.water, need); s.caravan.water -= w2 }
            }
            else -> {}
        }
        complete(s, c)
        return ActionResult.OK
    }

    fun onArrival(s: GameState) {
        for (c in s.contracts.filter { it.status == ContractStatus.ACTIVE && it.target == s.caravan.node }) {
            if (c.kind == ContractKind.COURIER || c.kind == ContractKind.ESCORT || c.kind == ContractKind.SURVEY) complete(s, c)
        }
    }

    fun daily(s: GameState) {
        for (c in s.contracts) {
            if (c.status == ContractStatus.ACTIVE && s.day > c.deadline) fail(s, c)
            else if (c.status == ContractStatus.OFFERED && s.day > c.deadline - 6) c.status = ContractStatus.EXPIRED
        }
    }
}

/** Camels, gear and crew offered at a node; refreshed every ~10 days. */
object Offers {
    private val db get() = Content.db

    fun refresh(s: GameState, node: Int) {
        val m = s.markets[node] ?: return
        val key = "offers_$node"
        if (s.counter(key) > s.day) return
        s.counters[key] = s.day + 10
        val rng = s.rngWorld.fork(node.toLong() + 13)
        val arch = db.archetype(s.map.nodes[node].archetype)
        m.camelsForSale.clear()
        if (Service.CAMELS in arch.services) {
            val n = rng.range(2, 5)
            repeat(n) {
                val b = rng.weighted(db.breeds) { br -> if (br.id == "omani" && s.map.nodes[node].kind != NodeKind.CITY) 0.5 else if (br.id == "baladi") 2.0 else 1.0 }!!
                m.camelsForSale.add(b.id)
            }
        }
        m.itemsForSale.clear()
        if (Service.OUTFITTER in arch.services) {
            val maxTier = 1 + s.day * 3 / max(1, s.seasonDays)
            val pool = db.items.filter { it.tier <= maxTier + 1 && it.id !in s.caravan.items && (it.unlock == null || it.unlock in unlockedItems(s)) }
            m.itemsForSale.addAll(rng.shuffled(pool).take(rng.range(3, 6)).map { it.id })
        }
        m.crewForHire.clear()
        if (Service.HIRE in arch.services) {
            val taken = s.caravan.crew.map { it.id }.toSet()
            val nodeBiome = s.map.nodes[node].biome
            val pool = db.crew.filter { it.id !in taken && (it.unlock == null || it.unlock in unlockedCrew(s)) }
            val picks = rng.shuffled(pool).sortedByDescending { if (nodeBiome in it.homeBiomes) 1 else 0 }.take(rng.range(1, 3))
            m.crewForHire.addAll(picks.map { it.id })
        }
    }

    /** Unlock sets are injected per run by the meta layer (stored as flags). */
    private fun unlockedItems(s: GameState): Set<String> = s.flags.filter { it.startsWith("unlock:") }.map { it.removePrefix("unlock:") }.toSet()
    private fun unlockedCrew(s: GameState): Set<String> = unlockedItems(s)
}
