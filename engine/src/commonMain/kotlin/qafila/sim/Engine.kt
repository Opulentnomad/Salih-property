package qafila.sim

import qafila.content.Content
import qafila.content.ContractKind
import qafila.content.Service
import qafila.core.L
import qafila.model.*
import qafila.state.*
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The deterministic rules engine. All game-state changes go through [apply].
 * Same seed + same action sequence = same run.
 */
object Engine {
    private val db get() = Content.db

    const val MAX_ACTIVE_CONTRACTS = 4

    fun apply(s: GameState, a: Action): ActionResult {
        if (s.phase == Phase.ENDED) return ActionResult.fail("انتهى الموسم.", "The season is over.")
        val r = when (a) {
            is Action.Travel -> travel(s, a.route)
            is Action.Continue -> cont(s)
            is Action.Buy -> buy(s, a.good, a.qty)
            is Action.Sell -> sell(s, a.good, a.qty)
            is Action.BuyWater -> buyWater(s, a.qty)
            is Action.BuyFood -> buyFood(s, a.qty)
            is Action.Rest -> rest(s, a.days)
            is Action.BuyCamel -> buyCamel(s, a.breed)
            is Action.SellCamel -> sellCamel(s, a.camel)
            is Action.Hire -> hire(s, a.crew)
            is Action.Dismiss -> dismiss(s, a.crew)
            is Action.BuyItem -> buyItem(s, a.item)
            is Action.SellItem -> sellItem(s, a.item)
            is Action.AcceptContract -> Contracts.accept(s, a.id)
            is Action.AbandonContract -> Contracts.abandon(s, a.id)
            is Action.DeliverContract -> Contracts.deliver(s, a.id)
            is Action.DeliverGrand -> deliverGrand(s)
            is Action.Choose -> Events.choose(s, a.index)
            is Action.Combat -> Combat.act(s, a.move, a.crew)
            is Action.Borrow -> borrow(s, a.amount)
            is Action.Repay -> repay(s, a.amount)
            is Action.HearRumors -> Rumors.hear(s)
            is Action.Heal -> heal(s)
            is Action.Explore -> explore(s)
            is Action.Dive -> dive(s, a.days)
            is Action.Drop -> drop(s, a.good, a.qty)
            is Action.AbandonRun -> { Scoring.finish(s, EndReason.ABANDONED); ActionResult.OK }
        }
        if (r.ok) {
            s.turn++
            val nw = Calc.netWorth(s)
            if (nw > s.stats.maxNetWorth) s.stats.maxNetWorth = nw
            if (s.caravan.gold > s.stats.maxGold) s.stats.maxGold = s.caravan.gold
        }
        return r
    }

    /** Pseudo good ids for [Action.Drop]: pour out water / leave provisions. */
    const val WATER = "__water"
    const val FOOD = "__food"
    const val MAX_LOAD = 1.6

    private fun requireNode(s: GameState): ActionResult? =
        if (s.phase != Phase.AT_NODE) ActionResult.fail("لست في محطة الآن.", "You are not at a stop right now.") else null

    fun services(s: GameState): Set<Service> = db.archetype(s.node.archetype).services

    fun market(s: GameState): Market? = s.markets[s.caravan.node]

    // ------------------------------------------------------------------ travel

    fun canTravel(s: GameState, routeId: Int): ActionResult {
        requireNode(s)?.let { return it }
        val route = s.map.routes.getOrNull(routeId) ?: return ActionResult.fail("لا درب هنا.", "No such road.")
        if (route.a != s.caravan.node && route.b != s.caravan.node) return ActionResult.fail("هذا الدرب لا يبدأ من هنا.", "That road doesn't start here.")
        if (s.caravan.camels.isEmpty()) return ActionResult.fail("لا رواحل لديك. اشترِ جملًا أولًا.", "You have no camels. Buy one first.")
        if (Calc.loadRatio(s) > MAX_LOAD) return ActionResult.fail("الحمل ثقيل جدًا على الإبل. بِع شيئًا أو اتركه من القافلة ← الحمولة.", "The load is far too heavy for your camels. Sell or leave something behind (Caravan → Load).")
        if (route.sea && s.caravan.gold < Calc.seaFare(s, route)) return ActionResult.fail("لا تكفي الدنانير لأجرة السنبوك.", "You can't afford the dhow fare.")
        return ActionResult.OK
    }

    private fun travel(s: GameState, routeId: Int): ActionResult {
        val chk = canTravel(s, routeId)
        if (!chk.ok) return chk
        val route = s.map.routes[routeId]
        val from = s.caravan.node
        val to = route.other(from)
        if (route.sea) {
            val fare = Calc.seaFare(s, route)
            s.caravan.gold -= fare
            s.counters["spend_fares"] = s.counter("spend_fares") + fare
            s.counters["sailings"] = s.counter("sailings") + 1
            if (Calc.lowTide(s, from)) {
                s.log(L("انتظرت القافلة المدّ حتى يطفو السنبوك.", "The caravan waited for the tide to float the dhow."), LogKind.TRAVEL)
                advanceDay(s, null, traveling = false)
                if (s.phase == Phase.ENDED) return ActionResult.OK
            }
        }
        route.known = true
        s.map.nodes[to].known = true
        s.journey = Journey(routeId, from, to)
        s.phase = Phase.TRAVELING
        s.restedHere = 0
        s.stats.routeUse[routeId] = (s.stats.routeUse[routeId] ?: 0) + 1
        s.log(L("انطلقت القافلة نحو {to}.", "The caravan set out for {to}.").fill("to" to Names.node(s, to)), LogKind.TRAVEL)
        runJourney(s)
        return ActionResult.OK
    }

    /** Advance the journey day by day until arrival, an interruption or the end of the run. */
    fun runJourney(s: GameState) {
        var guard = 0
        while (s.phase == Phase.TRAVELING && guard++ < 60) {
            val j = s.journey ?: break
            val route = s.map.routes[j.route]
            val speed = Calc.speed(s, route)
            j.days++
            j.progress += speed
            s.stats.distance += speed
            advanceDay(s, route.biome, traveling = true, sea = route.sea)
            if (s.phase == Phase.ENDED) return
            if (TutorialFlow.scripted(s) && TutorialFlow.interrupt(s)) return
            if (j.progress >= route.length) {
                arrive(s)
                return
            }
            // interruptions
            if (TutorialFlow.scripted(s)) continue
            if (!j.encounterRolled && rollEncounter(s, route)) return
            if (j.events < 2 && rollTravelEvent(s, route)) return
        }
        if (s.phase == Phase.TRAVELING) arrive(s)
    }

    private fun rollEncounter(s: GameState, route: Route): Boolean {
        val j = s.journey!!
        var p = 0.011 * route.danger * Calc.dangerMul(s)
        val wolves = Calc.rep(s, "wolves")
        if (wolves >= 20) p *= 0.6 else if (wolves <= -30) p *= 1.25
        if (s.day < 6) p *= 0.3
        // scouts and lookouts spot trouble early and steer around it
        p *= (1.0 - 0.12 * Calc.stat(s, Stat.SCOUT)).coerceAtLeast(0.5)
        if (s.config.tutorial) p *= 0.5
        if (!s.rngCombat.chance(p)) return false
        j.encounterRolled = true
        val enemy = Combat.pickEnemy(s, route) ?: return false
        Combat.start(s, enemy.id)
        return true
    }

    private fun rollTravelEvent(s: GameState, route: Route): Boolean {
        val j = s.journey!!
        // scheduled chain events take priority
        Events.dueScheduled(s)?.let { (ev, actor) -> j.events++; Events.start(s, ev, actor); return true }
        Events.crewStoryDue(s)?.let { (ev, actor) -> j.events++; Events.start(s, ev, actor); return true }
        val p = 0.24 * Calc.pct(s, Stat.EVENT_RATE_PCT) * (if (j.events == 0) 1.0 else 0.45)
        if (!s.rngEvents.chance(p)) return false
        val ev = (if (route.sea) Events.pick(s, Trigger.SEA) else null) ?: Events.pick(s, Trigger.TRAVEL) ?: return false
        j.events++
        Events.start(s, ev, null)
        return true
    }

    private fun cont(s: GameState): ActionResult {
        when (s.phase) {
            Phase.EVENT -> return Events.finish(s)
            Phase.ENCOUNTER -> return Combat.finish(s)
            Phase.TRAVELING -> { runJourney(s); return ActionResult.OK }
            else -> return ActionResult.fail("لا شيء للمتابعة.", "Nothing to continue.")
        }
    }

    /** Resume after an event/encounter: back on the road or at the node. */
    fun resume(s: GameState) {
        if (s.phase == Phase.ENDED) return
        if (s.journey != null) {
            s.phase = Phase.TRAVELING
            runJourney(s)
        } else {
            s.phase = Phase.AT_NODE
        }
    }

    fun arrive(s: GameState) {
        val j = s.journey ?: return
        val node = s.map.nodes[j.to]
        s.caravan.node = node.id
        s.journey = null
        s.phase = Phase.AT_NODE
        s.stats.legs++
        if (s.map.routes[j.route].biome == Biome.SAND) s.counters["sand_legs"] = s.counter("sand_legs") + 1
        s.counters["legs_${s.map.routes[j.route].biome.name}"] = s.counter("legs_${s.map.routes[j.route].biome.name}") + 1
        val firstVisit = !node.visited
        node.visited = true
        node.known = true
        s.stats.visited.add(node.id)
        for (r in s.map.routesFrom(node.id)) {
            r.known = true
            s.map.nodes[r.other(node.id)].known = true
        }
        s.log(L("وصلت القافلة إلى {n}.", "The caravan reached {n}.").fill("n" to Names.node(s, node.id)), LogKind.TRAVEL)
        s.markets[node.id]?.let { s.knownPrices[node.id] = Markets.snapshot(s, it, KnowledgeSource.VISITED) }
        // traders here bring word of neighbouring markets
        for (r in s.map.routesFrom(node.id)) {
            val o = r.other(node.id)
            val m = s.markets[o] ?: continue
            val known = s.knownPrices[o]
            if (known == null || s.day - known.day > 6) s.knownPrices[o] = Markets.snapshot(s, m, KnowledgeSource.RUMOR)
        }
        Contracts.refreshBoard(s, node.id)
        Contracts.onArrival(s)
        if (s.rival.node == node.id && s.rival.route < 0) {
            s.log(L("قافلة {r} مُناخة هنا أيضًا.", "{r}'s caravan is camped here too.").fill("r" to Names.rival(s)), LogKind.INFO)
        }
        if (s.phase == Phase.ENDED) return
        // the guided season's first two arrivals stay quiet so the lesson can continue
        if (s.config.tutorial && s.stats.legs <= 2) return
        // contraband inspection
        if (Smuggling.contraband(s).isNotEmpty()) {
            if (Smuggling.inspect(s)) return
        }
        // arrival events
        Events.dueScheduled(s)?.let { (ev, actor) -> Events.start(s, ev, actor); return }
        val trig = if (node.kind == NodeKind.RUINS) null else Trigger.ARRIVAL
        if (trig != null && s.rngEvents.chance(if (firstVisit) 0.3 else 0.15)) {
            Events.pick(s, trig)?.let { Events.start(s, it, null); return }
        }
        if (node.kind == NodeKind.TOWN || node.kind == NodeKind.CITY || node.kind == NodeKind.PORT || node.kind == NodeKind.GREAT_MARKET) {
            if (s.rngEvents.chance(0.12)) Events.pick(s, Trigger.TOWN)?.let { Events.start(s, it, null); return }
        }
    }

    // ------------------------------------------------------------------ day tick

    fun advanceDay(s: GameState, biome: Biome?, traveling: Boolean, resting: Boolean = false, sea: Boolean = false) {
        s.day++
        Weather0.daily(s)
        val here = if (!traveling) s.node else null
        val svc = here?.let { db.archetype(it.archetype).services } ?: emptySet()
        val market = here?.let { s.markets[it.id] }
        val c = s.caravan

        // --- water
        val waterNeed = Calc.waterPerDay(s, if (traveling) biome else here?.biome, traveling)
        if (!traveling && Service.WATER in svc) {
            val price = Markets.waterPrice(s, market)
            val cost = (waterNeed * price).roundToInt()
            if (cost <= c.gold) { c.gold -= cost; s.counters["spend_water"] = s.counter("spend_water") + cost }
            else if (c.water >= waterNeed) c.water -= waterNeed
            else charity(s, here)
            c.thirstDays = 0
        } else consumeWater(s, waterNeed)

        // --- food
        val foodNeed = Calc.foodPerDay(s)
        if (!traveling && Service.FOOD in svc && market != null) {
            val cost = (foodNeed * market.foodPrice).roundToInt()
            if (cost <= c.gold) { c.gold -= cost; c.hungerDays = 0; s.counters["spend_food"] = s.counter("spend_food") + cost }
            else if (c.food >= foodNeed) { c.food -= foodNeed; c.hungerDays = 0 }
            else { charity(s, here); c.hungerDays = 0 }
        } else consumeFood(s, foodNeed)

        // --- spoilage & breakage
        if (traveling) spoil(s, biome ?: Biome.GRAVEL)
        if (traveling && biome != null && s.weather[biome] == Weather.SANDSTORM) s.counters["storm_days"] = s.counter("storm_days") + 1

        // --- camels
        val weather = (if (traveling) biome else here?.biome)?.let { s.weather[it] } ?: Weather.CLEAR
        val animals = Calc.skill(s, Skill.ANIMALS)
        val regen = Calc.stat(s, Stat.CAMEL_REGEN)
        val load = Calc.loadRatio(s)
        val dead = mutableListOf<Camel>()
        for (camel in c.camels) {
            val hardy = db.breedById[camel.breed]?.hardiness ?: 1.0
            if (traveling) {
                val harsh = if (sea) 0.15 else when (biome) { Biome.SAND -> 1.5; Biome.HARRAH -> 2.0; Biome.MOUNTAIN -> 1.4; Biome.SABKHA -> 1.2; else -> 0.7 }
                val shelter = Calc.stat(s, Stat.STORM_PROTECT)
                val w = when (weather) { Weather.SANDSTORM -> (2.2 - 0.5 * shelter).coerceAtLeast(1.1); Weather.SCORCHING -> 1.6; Weather.HOT -> 1.2; else -> 1.0 }
                val l = if (load > 1.0) 1.0 + (load - 1.0) * 2.5 else 0.8 + 0.2 * load
                camel.health -= harsh * w * l / hardy
                camel.health += 0.35 * animals + regen
            } else {
                camel.health += (if (resting) 7.0 else 4.0) + animals + regen
            }
            if (c.thirstDays > 0) camel.health -= 9.0 / hardy
            camel.health = camel.health.coerceIn(0.0, 100.0)
            if (camel.health <= 0.0) dead.add(camel)
        }
        for (d in dead) {
            c.camels.remove(d)
            s.stats.camelsLost++
            s.log(L("نفقت الناقة {n}. خسارة موجعة.", "The camel {n} has died. A painful loss.").fill("n" to qafila.content.base.CAMEL_NAMES[d.nameIdx % qafila.content.base.CAMEL_NAMES.size]), LogKind.WARN)
        }

        // --- crew
        val med = Calc.skill(s, Skill.MEDICINE)
        val cookBonus = if (Calc.skill(s, Skill.PROVISION) >= 3) 0.8 else 0.0
        val dailyMorale = Calc.stat(s, Stat.MORALE_DAILY)
        val coffee = Service.COFFEEHOUSE in svc
        val leaving = mutableListOf<CrewMember>()
        for (m in c.crew) {
            m.morale += (62.0 - m.morale) * 0.03
            m.morale += dailyMorale + cookBonus
            if (c.thirstDays > 0) m.morale -= 9.0
            if (c.hungerDays > 0) m.morale -= 5.0
            if (traveling && (weather == Weather.SANDSTORM || weather == Weather.SCORCHING) && Calc.stat(s, Stat.STORM_PROTECT) < 1.0) m.morale -= 1.5
            if (resting) m.morale += 3.0 + Calc.stat(s, Stat.REST_HEAL)
            if (coffee) m.morale += 1.0
            m.morale -= m.unpaid * 1.2
            m.morale = m.morale.coerceIn(0.0, 100.0)
            if (m.wounded > 0) {
                m.wounded = max(0, m.wounded - (1 + if (med >= 3) 1 else 0))
            }
            m.health += if (resting) 6.0 + med * 2 else 1.5 + med * 0.5
            if (c.thirstDays > 0) m.health -= 10.0
            if (c.hungerDays > 2) m.health -= 4.0
            m.health = m.health.coerceIn(0.0, 100.0)
            if (m.health <= 0.0) leaving.add(m)
            else if (m.morale < 14 && s.rngWorld.chance(if (traveling) 0.04 else 0.25)) leaving.add(m)
        }
        for (m in leaving) {
            c.crew.remove(m)
            if (m.health <= 0.0) {
                s.stats.crewLost++
                s.log(L("فقدت القافلة {n}. رحمه الله.", "The caravan has lost {n}. May they rest in peace.").fill("n" to Names.crew(m.id)), LogKind.WARN)
            } else {
                s.log(L("ترك {n} القافلة غاضبًا.", "{n} left the caravan in anger.").fill("n" to Names.crew(m.id)), LogKind.WARN)
            }
        }

        // --- leader
        if (c.thirstDays > 1) c.leaderHealth -= 18.0
        if (c.hungerDays > 3) c.leaderHealth -= 6.0
        if (c.thirstDays == 0 && c.hungerDays == 0) c.leaderHealth = min(100.0, c.leaderHealth + if (resting) 8.0 else 2.0)

        // --- wages
        if (s.day - c.lastWageDay >= 7) {
            c.lastWageDay = s.day
            payWages(s)
        }

        // --- debt interest
        if (c.debt > 0) {
            val rate = if (Calc.rep(s, "money_changers") >= 20) 0.008 else 0.012
            c.debt += max(1, (c.debt * rate).roundToInt())
            s.counters["debt_days"] = s.counter("debt_days") + 1
        } else s.counters.remove("debt_days")

        // --- world
        val volatility = Calc.modifiers(s).fold(1.0) { a, m -> a * m.volatility }
        Markets.tick(s, s.rngWorld, volatility)
        Rumors.daily(s)
        Rival.daily(s)
        Contracts.daily(s)
        if (s.caravan.thirstDays > 0) s.stats.thirstDays++

        // --- endings
        checkEnd(s)
    }

    /** Hospitality: a town never lets travellers die of thirst or hunger, but people talk. */
    private fun charity(s: GameState, here: MapNode?) {
        if (s.counter("charity_day") == s.day) return
        s.counters["charity_day"] = s.day
        s.counters["charity"] = s.counter("charity") + 1
        here?.faction?.let { f -> s.reputation[f] = ((s.reputation[f] ?: 0) - 1).coerceAtLeast(-100) }
        if (s.counter("charity") % 5 == 1) s.log(L("أطعمك أهل البلد وسقوك كرمًا، لكن الألسن تتحدث عن تاجر معدم.", "The townsfolk fed and watered you out of kindness, but tongues wag about a penniless merchant."), LogKind.WARN)
    }

    private fun consumeWater(s: GameState, need: Double) {
        val c = s.caravan
        if (c.water >= need) {
            c.water -= need
            c.thirstDays = 0
        } else {
            c.water = 0.0
            // the guide searches for seeps, rock pools and dew traps
            val p = 0.12 + 0.07 * Calc.skill(s, Skill.NAVIGATION) + 0.1 * Calc.stat(s, Stat.FORAGE)
            if (s.rngWorld.chance(p.coerceAtMost(0.7))) {
                val found = s.rngWorld.range(6, 14) + Calc.stat(s, Stat.FORAGE).roundToInt() * 3
                c.water += found
                s.log(L("عثر الدليل على ماء في شقوق الصخر: +{n}.", "Your guide found water in the rock cracks: +{n}.").fillRaw("n" to "$found"), LogKind.GOOD)
                c.thirstDays = 0
                return
            }
            c.thirstDays++
            if (c.thirstDays == 1) s.log(L("نفد الماء! القافلة تعطش.", "The water is gone! The caravan thirsts."), LogKind.WARN)
        }
    }

    private fun consumeFood(s: GameState, need: Double) {
        val c = s.caravan
        if (c.food >= need) {
            c.food -= need
            c.hungerDays = 0
        } else {
            c.food = 0.0
            c.hungerDays++
            if (c.hungerDays == 1) s.log(L("نفدت المؤونة! الرجال جياع.", "The provisions are gone! The crew go hungry."), LogKind.WARN)
        }
    }

    private fun spoil(s: GameState, biome: Biome) {
        val c = s.caravan
        val spoilMul = Calc.pct(s, Stat.SPOILAGE_PCT) * s.seasonPhase().heat
        val breakMul = Calc.pct(s, Stat.BREAKAGE_PCT) * when (biome) { Biome.HARRAH -> 2.0; Biome.MOUNTAIN -> 1.6; Biome.SAND -> 1.0; else -> 0.6 }
        val gone = mutableListOf<String>()
        for ((id, lot) in c.cargo) {
            if (lot.contract >= 0) continue
            val g = db.goodById[id] ?: continue
            var loss = g.perish * spoilMul + g.fragile * 0.004 * breakMul
            if (loss <= 0) continue
            lot.decay += lot.qty * loss
            if (lot.decay >= 1.0) {
                val n = min(lot.qty, floor(lot.decay).toInt())
                lot.decay -= n
                val avg = if (lot.qty > 0) lot.cost / lot.qty else 0.0
                lot.qty -= n
                lot.cost -= avg * n
                if (lot.qty <= 0) gone.add(id)
            }
        }
        for (id in gone) c.cargo.remove(id)
    }

    private fun payWages(s: GameState) {
        val c = s.caravan
        if (c.crew.isEmpty()) return
        val total = Calc.wagesPerWeek(s)
        if (c.gold >= total) {
            c.gold -= total
            s.counters["spend_wages"] = s.counter("spend_wages") + total
            for (m in c.crew) { m.unpaid = 0 }
        } else {
            val paid = c.gold
            c.gold = 0
            val share = if (total > 0) paid.toDouble() / total else 1.0
            for (m in c.crew) {
                if (share < 0.99) { m.unpaid++; m.morale -= 12.0 * (1 - share) }
            }
            s.log(L("لم تكفِ الدراهم لدفع الأجور كاملة. الرجال يتهامسون.", "There wasn't enough coin for full wages. The crew mutter among themselves."), LogKind.WARN)
        }
    }

    fun checkEnd(s: GameState) {
        if (s.phase == Phase.ENDED) return
        val c = s.caravan
        if (c.leaderHealth <= 0.0) {
            Scoring.finish(s, when {
                s.flag("leader_fell_in_battle") -> EndReason.FELL_IN_BATTLE
                c.thirstDays > 0 -> EndReason.THIRST
                else -> EndReason.STARVATION
            }); return
        }
        if (c.thirstDays >= 5) { Scoring.finish(s, EndReason.THIRST); return }
        if (c.hungerDays >= 14) { Scoring.finish(s, EndReason.STARVATION); return }
        if (c.camels.isEmpty() && c.gold < 55 && cargoValue(s) < 60) { Scoring.finish(s, EndReason.CARAVAN_LOST); return }
        // destitution: nothing left to trade with for ten days
        if (s.journey == null) {
            val destitute = c.gold < 15 && cargoValue(s) < 25 && Calc.camelValue(s) < 70
            if (destitute) s.counters["destitute"] = s.counter("destitute") + 1 else s.counters.remove("destitute")
            if (s.counter("destitute") >= 10) { Scoring.finish(s, EndReason.BANKRUPT); return }
        }
        if (c.debt > 0) {
            val assets = c.gold + cargoValue(s) + Calc.camelValue(s)
            if (c.debt > 400 + assets || s.counter("debt_days") > 45) { Scoring.finish(s, EndReason.BANKRUPT); return }
        }
        if (s.day >= s.seasonDays) { Scoring.finish(s, EndReason.SEASON_OVER); return }
    }

    fun cargoValue(s: GameState): Double {
        var v = 0.0
        for ((id, lot) in s.caravan.cargo) if (lot.contract < 0) v += (db.goodById[id]?.basePrice ?: 0.0) * lot.qty
        return v
    }

    // ------------------------------------------------------------------ trade

    fun spreadHere(s: GameState): Double {
        var sp = Calc.spread(s, s.caravan.node)
        return sp
    }

    private fun goodSpread(s: GameState, good: String): Double {
        var sp = spreadHere(s)
        val g = db.good(good)
        if (g.category == GoodCategory.TEXTILE && Calc.rep(s, "weavers") >= 20) sp *= 0.8
        if (g.category == GoodCategory.KNOWLEDGE && Calc.rep(s, "scribes") >= 20) sp *= 0.8
        return sp
    }

    fun buyQuote(s: GameState, good: String, qty: Int): Int {
        val m = market(s) ?: return Int.MAX_VALUE
        val mg = m.find(good) ?: return Int.MAX_VALUE
        return Markets.quoteBuy(s, m, mg, qty, goodSpread(s, good))
    }

    fun sellQuote(s: GameState, good: String, qty: Int): Int {
        val m = market(s) ?: return 0
        val mg = m.find(good) ?: return 0
        return Markets.quoteSell(s, m, mg, qty, goodSpread(s, good))
    }

    fun unitBuy(s: GameState, good: String): Int {
        val m = market(s) ?: return 0
        val mg = m.find(good) ?: return 0
        return Markets.unitBuy(s, m, mg, goodSpread(s, good))
    }

    fun unitSell(s: GameState, good: String): Int {
        val m = market(s) ?: return 0
        val mg = m.find(good) ?: return 0
        return Markets.unitSell(s, m, mg, goodSpread(s, good))
    }

    /** Largest quantity the caravan can afford and physically buy here. */
    fun maxBuy(s: GameState, good: String): Int {
        val m = market(s) ?: return 0
        val mg = m.find(good) ?: return 0
        val avail = Markets.available(s, m, mg)
        val g = db.good(good)
        // capacity limit: allow loading up to 100% (players may still overload by other means)
        val freeW = Calc.capacity(s) - Calc.cargoWeight(s)
        val freeV = Calc.volumeCapacity(s) - Calc.cargoVolume(s)
        var capLimit = Int.MAX_VALUE
        if (g.weight > 0) capLimit = min(capLimit, floor(freeW / g.weight).toInt())
        if (g.volume > 0) capLimit = min(capLimit, floor(freeV / g.volume).toInt())
        var hi = max(0, min(avail, capLimit))
        var lo = 0
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (buyQuote(s, good, mid) <= s.caravan.gold) lo = mid else hi = mid - 1
        }
        return lo
    }

    private fun buy(s: GameState, good: String, qty: Int): ActionResult {
        requireNode(s)?.let { return it }
        if (qty <= 0) return ActionResult.fail("الكمية غير صحيحة.", "Invalid quantity.")
        val m = market(s) ?: return ActionResult.fail("لا سوق هنا.", "There is no market here.")
        val mg = m.find(good) ?: return ActionResult.fail("هذه البضاعة لا تُباع هنا.", "That good isn't sold here.")
        if (qty > Markets.available(s, m, mg)) return ActionResult.fail("لا يوجد في السوق ما يكفي.", "The market doesn't have that many.")
        val cost = Markets.quoteBuy(s, m, mg, qty, goodSpread(s, good))
        if (cost > s.caravan.gold) return ActionResult.fail("لا تكفي الدنانير.", "Not enough dinars.")
        if (cost.toDouble() / qty < db.good(good).basePrice * 0.5) s.counters["bargains"] = s.counter("bargains") + 1
        s.caravan.gold -= cost
        mg.stock -= qty
        val lot = s.caravan.cargo.getOrPut(good) { CargoLot(0, 0.0) }
        lot.qty += qty
        lot.cost += cost
        s.stats.bought += qty
        s.stats.spent += cost
        s.log(L("اشتريت {q} {g} بـ{c} دينار.", "Bought {q} {g} for {c} dinars.").fill("g" to Names.good(good)).fillRaw("q" to "$qty", "c" to "$cost"), LogKind.TRADE)
        refreshSnapshot(s)
        return ActionResult.OK
    }

    private fun sell(s: GameState, good: String, qty: Int): ActionResult {
        requireNode(s)?.let { return it }
        if (qty <= 0) return ActionResult.fail("الكمية غير صحيحة.", "Invalid quantity.")
        val m = market(s) ?: return ActionResult.fail("لا سوق هنا.", "There is no market here.")
        val mg = m.find(good) ?: return ActionResult.fail("لا أحد يشتري هذه البضاعة هنا.", "Nobody buys that good here.")
        val lot = s.caravan.cargo[good] ?: return ActionResult.fail("لا تحمل هذه البضاعة.", "You don't carry that good.")
        if (lot.contract >= 0) return ActionResult.fail("هذه أمانة عقد، لا تُباع.", "That's contract cargo; it can't be sold.")
        if (qty > lot.qty) return ActionResult.fail("لا تحمل هذه الكمية.", "You don't carry that many.")
        val revenue = Markets.quoteSell(s, m, mg, qty, goodSpread(s, good))
        val avgCost = if (lot.qty > 0) lot.cost / lot.qty else 0.0
        s.caravan.gold += revenue
        mg.stock += qty
        lot.qty -= qty
        lot.cost -= avgCost * qty
        if (lot.qty <= 0) s.caravan.cargo.remove(good)
        val profit = revenue - avgCost * qty
        s.stats.sold += qty
        s.stats.earned += revenue
        s.stats.tradeProfit += profit
        s.stats.goodProfit[good] = (s.stats.goodProfit[good] ?: 0.0) + profit
        if (profit > 0) s.counters["profitable_sales"] = s.counter("profitable_sales") + 1
        if (good == "pearls") s.counters["pearl_sales"] = s.counter("pearl_sales") + revenue
        if (Smuggling.isContrabandHere(s, good)) s.stats.smuggled += qty
        s.log(L("بعت {q} {g} بـ{c} دينار.", "Sold {q} {g} for {c} dinars.").fill("g" to Names.good(good)).fillRaw("q" to "$qty", "c" to "$revenue"), LogKind.TRADE)
        refreshSnapshot(s)
        return ActionResult.OK
    }

    private fun refreshSnapshot(s: GameState) {
        market(s)?.let { s.knownPrices[s.caravan.node] = Markets.snapshot(s, it, KnowledgeSource.VISITED) }
    }

    fun waterUnitPrice(s: GameState): Double {
        if (Service.WATER !in services(s)) return Double.MAX_VALUE
        return Markets.waterPrice(s, market(s))
    }

    private fun buyWater(s: GameState, qty: Int): ActionResult {
        requireNode(s)?.let { return it }
        if (Service.WATER !in services(s)) return ActionResult.fail("لا ماء هنا.", "There is no water here.")
        val room = Calc.maxWater(s) - s.caravan.water
        if (room <= 0.5) return ActionResult.fail("القِرَب ممتلئة.", "Your waterskins are full.")
        val q = min(qty.toDouble(), room)
        val cost = ceil(q * waterUnitPrice(s)).toInt()
        if (cost > s.caravan.gold) return ActionResult.fail("لا تكفي الدنانير.", "Not enough dinars.")
        s.caravan.gold -= cost
        s.caravan.water += q
        s.counters["spend_water"] = s.counter("spend_water") + cost
        return ActionResult.OK
    }

    private fun buyFood(s: GameState, qty: Int): ActionResult {
        requireNode(s)?.let { return it }
        val m = market(s)
        if (Service.FOOD !in services(s) || m == null) return ActionResult.fail("لا مؤونة تُباع هنا.", "No provisions are sold here.")
        if (qty <= 0) return ActionResult.fail("الكمية غير صحيحة.", "Invalid quantity.")
        val cost = ceil(qty * m.foodPrice).toInt()
        if (cost > s.caravan.gold) return ActionResult.fail("لا تكفي الدنانير.", "Not enough dinars.")
        s.caravan.gold -= cost
        s.caravan.food += qty
        s.counters["spend_food"] = s.counter("spend_food") + cost
        return ActionResult.OK
    }

    /** Leaves goods (or [WATER]/[FOOD] supplies) behind, to lighten an overloaded caravan anywhere. */
    private fun drop(s: GameState, good: String, qty: Int): ActionResult {
        if (qty <= 0) return ActionResult.fail("الكمية غير صحيحة.", "Invalid quantity.")
        if (good == WATER) { s.caravan.water = max(0.0, s.caravan.water - qty); return ActionResult.OK }
        if (good == FOOD) { s.caravan.food = max(0.0, s.caravan.food - qty); return ActionResult.OK }
        val lot = s.caravan.cargo[good] ?: return ActionResult.fail("لا تحمل هذه البضاعة.", "You don't carry that good.")
        if (lot.contract >= 0) return ActionResult.fail("لا يمكن رمي أمانة عقد.", "You can't dump contract cargo.")
        val q = min(qty, lot.qty)
        val avg = lot.cost / max(1, lot.qty)
        lot.qty -= q; lot.cost -= avg * q
        if (lot.qty <= 0) s.caravan.cargo.remove(good)
        return ActionResult.OK
    }

    // ------------------------------------------------------------------ node services

    private fun rest(s: GameState, days: Int): ActionResult {
        requireNode(s)?.let { return it }
        if (Service.REST !in services(s)) return ActionResult.fail("لا مكان للراحة هنا.", "There's nowhere to rest here.")
        val d = days.coerceIn(1, 7)
        repeat(d) {
            if (s.phase != Phase.AT_NODE) return@repeat
            advanceDay(s, null, traveling = false, resting = true)
            s.stats.restDays++
            s.restedHere++
        }
        if (s.phase != Phase.AT_NODE) return ActionResult.OK
        s.log(L("استراحت القافلة {d} أيام.", "The caravan rested {d} days.").fillRaw("d" to "$d"), LogKind.INFO)
        Events.dueScheduled(s)?.let { (ev, actor) -> Events.start(s, ev, actor); return ActionResult.OK }
        Events.crewStoryDue(s)?.let { (ev, actor) -> Events.start(s, ev, actor); return ActionResult.OK }
        if (s.rngEvents.chance(0.35)) {
            val town = s.node.kind in setOf(NodeKind.TOWN, NodeKind.CITY, NodeKind.PORT, NodeKind.GREAT_MARKET)
            Events.pick(s, if (town) Trigger.TOWN else Trigger.CAMP)?.let { Events.start(s, it, null) }
        }
        return ActionResult.OK
    }

    private fun explore(s: GameState): ActionResult {
        requireNode(s)?.let { return it }
        if (s.node.kind != NodeKind.RUINS) return ActionResult.fail("لا أطلال هنا.", "There are no ruins here.")
        val key = "explored_${s.node.id}"
        if (s.flag(key)) return ActionResult.fail("استكشفت هذه الأطلال من قبل.", "You've already explored these ruins.")
        s.flags.add(key)
        s.counters["ruins_explored"] = s.counter("ruins_explored") + 1
        advanceDay(s, null, traveling = false)
        if (s.phase != Phase.AT_NODE) return ActionResult.OK
        val ev = Events.pick(s, Trigger.RUINS)
        if (ev != null) Events.start(s, ev, null)
        else {
            val gold = s.rngEvents.range(15, 60)
            s.caravan.gold += gold
            s.log(L("لم تجد في الأطلال إلا قطعًا قديمة بعتها بـ{g} دينار.", "The ruins held only old trinkets, which fetched {g} dinars.").fillRaw("g" to "$gold"), LogKind.EVENT)
        }
        return ActionResult.OK
    }

    /** Pearl diving on a pearl bed: each day the divers may bring up pearls; the bed tires with use. */
    private fun dive(s: GameState, days: Int): ActionResult {
        requireNode(s)?.let { return it }
        if (s.node.kind != NodeKind.PEARL_BANK) return ActionResult.fail("لا مغاص هنا.", "There is no pearl bed here.")
        if (s.caravan.crew.isEmpty()) return ActionResult.fail("تحتاج رجالًا يغوصون.", "You need crew to dive.")
        val key = "bank_${s.node.id}"
        var found = 0
        var amber = 0
        repeat(days.coerceIn(1, 5)) {
            if (s.phase != Phase.AT_NODE) return@repeat
            advanceDay(s, null, traveling = false)
            s.caravan.food = (s.caravan.food - Calc.foodPerDay(s) * 0.5).coerceAtLeast(0.0)
            val tired = s.counter(key) * 0.05
            val season = when (s.seasonPhase()) { SeasonPhase.QAYZ -> 0.15; SeasonPhase.SPRING -> 0.1; SeasonPhase.WASM -> 0.0; SeasonPhase.WINTER -> -0.15 }
            val p = (0.22 + 0.03 * min(6, s.caravan.crew.size) + 0.06 * (Calc.skill(s, Skill.PROVISION) - 2) + season - tired).coerceIn(0.03, 0.75)
            s.counters[key] = s.counter(key) + 1
            if (s.rngWorld.chance(p)) {
                val n = 1 + if (s.rngWorld.chance(0.3)) 1 else 0
                found += n
                s.caravan.cargo.getOrPut("pearls") { CargoLot(0, 0.0) }.qty += n
            }
            if (s.rngWorld.chance(0.025)) { amber++; s.caravan.cargo.getOrPut("ambergris") { CargoLot(0, 0.0) }.qty += 1 }
            if (s.rngWorld.chance(0.08)) {
                val m = s.rngWorld.pick(s.caravan.crew)
                m.wounded += 3; m.health = max(10.0, m.health - 15)
                s.log(L("خرج {n} من الماء يلهث؛ يحتاج راحة.", "{n} surfaced gasping and needs rest.").fill("n" to Names.crew(m.id)), LogKind.WARN)
            }
        }
        s.counters["dive_days"] = s.counter("dive_days") + days
        s.counters["pearls_dived"] = s.counter("pearls_dived") + found
        s.log(L("حصيلة الغوص: {p} لؤلؤة{a}.", "Diving haul: {p} pearls{a}.").fillRaw("p" to "$found")
            .let { if (amber > 0) it.fill("a" to L(" وقطعة عنبر!", " and a lump of ambergris!")) else it.fillRaw("a" to "") }, LogKind.GOOD)
        return ActionResult.OK
    }

    fun camelPrice(s: GameState, breed: String): Int {
        val b = db.breed(breed)
        var p = b.price.toDouble()
        if (Calc.rep(s, "cameleers") >= 20) p *= 0.85
        if (s.node.faction == "sand_tribes" && Calc.rep(s, "sand_tribes") >= 20) p *= 0.88
        return p.roundToInt()
    }

    private fun buyCamel(s: GameState, breed: String): ActionResult {
        requireNode(s)?.let { return it }
        if (Service.CAMELS !in services(s)) return ActionResult.fail("لا سوق إبل هنا.", "There's no camel market here.")
        val m = market(s) ?: return ActionResult.fail("لا سوق هنا.", "No market here.")
        if (breed !in m.camelsForSale) return ActionResult.fail("هذه السلالة غير معروضة.", "That breed isn't offered here.")
        val price = camelPrice(s, breed)
        if (price > s.caravan.gold) return ActionResult.fail("لا تكفي الدنانير.", "Not enough dinars.")
        s.caravan.gold -= price
        s.counters["spend_camels"] = s.counter("spend_camels") + price
        m.camelsForSale.remove(breed)
        s.caravan.camels.add(Camel(s.caravan.nextCamelId++, breed, s.rngWorld.nextInt(qafila.content.base.CAMEL_NAMES.size), 90.0))
        s.counters["max_camels"] = max(s.counter("max_camels"), s.caravan.camels.size)
        return ActionResult.OK
    }

    fun camelSellPrice(s: GameState, camel: Camel): Int =
        ((db.breedById[camel.breed]?.price ?: 60) * (0.35 + 0.35 * camel.health / 100.0)).roundToInt()

    private fun sellCamel(s: GameState, id: Int): ActionResult {
        requireNode(s)?.let { return it }
        if (Service.CAMELS !in services(s) && Service.MARKET !in services(s)) return ActionResult.fail("لا مشتري للإبل هنا.", "No one buys camels here.")
        val camel = s.caravan.camels.firstOrNull { it.id == id } ?: return ActionResult.fail("لا ناقة بهذا الاسم.", "No such camel.")
        s.caravan.gold += camelSellPrice(s, camel)
        s.caravan.camels.remove(camel)
        return ActionResult.OK
    }

    fun hireCost(s: GameState, crewId: String): Int {
        val def = db.crewDef(crewId)
        return def.hireCost
    }

    private fun hire(s: GameState, crewId: String): ActionResult {
        requireNode(s)?.let { return it }
        if (Service.HIRE !in services(s)) return ActionResult.fail("لا رجال للتوظيف هنا.", "No one to hire here.")
        val m = market(s) ?: return ActionResult.fail("لا أحد هنا.", "No one here.")
        if (crewId !in m.crewForHire) return ActionResult.fail("هذا الشخص ليس هنا.", "That person isn't here.")
        if (s.caravan.crew.any { it.id == crewId }) { m.crewForHire.remove(crewId); return ActionResult.fail("هذا الشخص في قافلتك أصلًا.", "That person is already in your caravan.") }
        if (s.caravan.crew.size >= 8) return ActionResult.fail("القافلة لا تتسع لأكثر من ثمانية رجال.", "The caravan can't take more than eight crew.")
        val cost = hireCost(s, crewId)
        if (cost > s.caravan.gold) return ActionResult.fail("لا تكفي الدنانير.", "Not enough dinars.")
        s.caravan.gold -= cost
        s.counters["spend_hire"] = s.counter("spend_hire") + cost
        for (other in s.markets.values) other.crewForHire.remove(crewId)
        s.caravan.crew.add(CrewMember(crewId, morale = 70.0, joinedDay = s.day))
        s.counters["max_crew"] = max(s.counter("max_crew"), s.caravan.crew.size)
        s.log(L("انضم {n} إلى القافلة.", "{n} joined the caravan.").fill("n" to Names.crew(crewId)), LogKind.GOOD)
        return ActionResult.OK
    }

    private fun dismiss(s: GameState, crewId: String): ActionResult {
        val m = s.caravan.crew.firstOrNull { it.id == crewId } ?: return ActionResult.fail("ليس في القافلة.", "Not in the caravan.")
        if (s.phase != Phase.AT_NODE) return ActionResult.fail("لا تترك أحدًا في البرية.", "You won't abandon anyone in the wild.")
        s.caravan.crew.remove(m)
        val market = market(s)
        if (market != null && Service.HIRE in services(s)) market.crewForHire.add(crewId)
        for (c in s.caravan.crew) c.morale -= 3.0
        return ActionResult.OK
    }

    fun itemPrice(s: GameState, item: String): Int {
        val d = db.item(item)
        var p = d.price.toDouble()
        if (d.category == qafila.content.ItemCategory.SADDLE && Calc.rep(s, "cameleers") >= 20) p *= 0.85
        if (d.category == qafila.content.ItemCategory.NAVIGATION && Calc.rep(s, "scribes") >= 20) p *= 0.85
        return p.roundToInt()
    }

    private fun buyItem(s: GameState, item: String): ActionResult {
        requireNode(s)?.let { return it }
        if (Service.OUTFITTER !in services(s)) return ActionResult.fail("لا عُدّة تُباع هنا.", "No outfitter here.")
        val m = market(s) ?: return ActionResult.fail("لا سوق هنا.", "No market here.")
        if (item !in m.itemsForSale) return ActionResult.fail("غير معروض هنا.", "Not offered here.")
        if (item in s.caravan.items) return ActionResult.fail("تملكه بالفعل.", "You already own it.")
        val price = itemPrice(s, item)
        if (price > s.caravan.gold) return ActionResult.fail("لا تكفي الدنانير.", "Not enough dinars.")
        s.caravan.gold -= price
        s.counters["spend_items"] = s.counter("spend_items") + price
        m.itemsForSale.remove(item)
        s.caravan.items.add(item)
        s.log(L("اقتنيت {i}.", "Acquired {i}.").fill("i" to db.item(item).name), LogKind.GOOD)
        return ActionResult.OK
    }

    private fun sellItem(s: GameState, item: String): ActionResult {
        requireNode(s)?.let { return it }
        if (Service.OUTFITTER !in services(s) && Service.MARKET !in services(s)) return ActionResult.fail("لا مشتري هنا.", "No buyer here.")
        if (item !in s.caravan.items) return ActionResult.fail("لا تملكه.", "You don't own it.")
        s.caravan.items.remove(item)
        s.caravan.gold += (db.item(item).price * 0.45).roundToInt()
        market(s)?.itemsForSale?.add(item)
        return ActionResult.OK
    }

    fun healCost(s: GameState): Int {
        val c = s.caravan
        val missing = c.crew.sumOf { (100.0 - it.health) + it.wounded * 6.0 } + (100.0 - c.leaderHealth)
        return (missing * 0.35).roundToInt()
    }

    private fun heal(s: GameState): ActionResult {
        requireNode(s)?.let { return it }
        if (Service.HEALER !in services(s)) return ActionResult.fail("لا مداوٍ هنا.", "There is no healer here.")
        val cost = healCost(s)
        if (cost <= 0) return ActionResult.fail("الجميع بخير.", "Everyone is well.")
        if (cost > s.caravan.gold) return ActionResult.fail("لا تكفي الدنانير.", "Not enough dinars.")
        s.caravan.gold -= cost
        for (m in s.caravan.crew) { m.health = 100.0; m.wounded = 0 }
        s.caravan.leaderHealth = 100.0
        return ActionResult.OK
    }

    fun loanLimit(s: GameState): Int {
        val rep = Calc.rep(s, "money_changers")
        return max(0, 300 + rep * 8 + (Calc.netWorth(s) * 0.25).roundToInt() - s.caravan.debt)
    }

    private fun borrow(s: GameState, amount: Int): ActionResult {
        requireNode(s)?.let { return it }
        if (Service.MONEYLENDER !in services(s)) return ActionResult.fail("لا صرّاف هنا.", "No money-changer here.")
        if (amount <= 0 || amount > loanLimit(s)) return ActionResult.fail("الصرّاف لا يقرضك هذا المبلغ.", "The money-changer won't lend you that much.")
        s.caravan.gold += amount
        s.caravan.debt += (amount * 1.1).roundToInt()
        s.log(L("اقترضت {a} دينار من الصرّاف.", "Borrowed {a} dinars from the money-changer.").fillRaw("a" to "$amount"), LogKind.INFO)
        return ActionResult.OK
    }

    private fun repay(s: GameState, amount: Int): ActionResult {
        requireNode(s)?.let { return it }
        val a = min(amount, min(s.caravan.gold, s.caravan.debt))
        if (a <= 0) return ActionResult.fail("لا شيء لتسديده.", "Nothing to repay.")
        s.caravan.gold -= a
        s.caravan.debt -= a
        if (s.caravan.debt == 0) {
            s.reputation["money_changers"] = (s.reputation["money_changers"] ?: 0) + 3
            s.counters["loan_repaid"] = s.counter("loan_repaid") + 1
        }
        return ActionResult.OK
    }

    // ------------------------------------------------------------------ grand contract

    fun grandComplete(s: GameState): Boolean = s.grand.goods.all { (g, q) -> (s.grand.delivered[g] ?: 0) >= q } && s.grand.feePaid

    private fun deliverGrand(s: GameState): ActionResult {
        requireNode(s)?.let { return it }
        if (s.caravan.node != s.grand.target) return ActionResult.fail("العقد الكبير يُسلَّم في السوق الكبير.", "The grand contract is delivered at the Great Market.")
        var delivered = 0
        for ((g, q) in s.grand.goods) {
            val have = s.caravan.cargo[g]?.takeIf { it.contract < 0 } ?: continue
            val need = q - (s.grand.delivered[g] ?: 0)
            if (need <= 0) continue
            val n = min(need, have.qty)
            val avg = have.cost / max(1, have.qty)
            have.qty -= n; have.cost -= avg * n
            if (have.qty <= 0) s.caravan.cargo.remove(g)
            s.grand.delivered[g] = (s.grand.delivered[g] ?: 0) + n
            delivered += n
        }
        val goodsDone = s.grand.goods.all { (g, q) -> (s.grand.delivered[g] ?: 0) >= q }
        if (!s.grand.feePaid && goodsDone && s.caravan.gold >= s.grand.fee) {
            s.caravan.gold -= s.grand.fee
            s.grand.feePaid = true
        }
        if (delivered == 0 && !s.grand.feePaid) return ActionResult.fail("لا تحمل شيئًا من بضائع العقد الكبير.", "You carry none of the grand contract's goods.")
        if (grandComplete(s)) {
            val reward = if (s.grand.rivalFirst) s.grand.reward / 2 else s.grand.reward
            s.caravan.gold += reward
            s.reputation["great_market"] = (s.reputation["great_market"] ?: 0) + 25
            s.log(L("أُنجز العقد الكبير! منحك الأمناء ميثاق الموسم.", "The grand contract is fulfilled! The Wardens grant you the season's charter."), LogKind.GOOD)
            Scoring.finish(s, EndReason.GRAND_CONTRACT)
        } else {
            s.log(L("سلّمت جزءًا من بضائع العقد الكبير.", "You delivered part of the grand contract's goods."), LogKind.CONTRACT)
        }
        return ActionResult.OK
    }
}
