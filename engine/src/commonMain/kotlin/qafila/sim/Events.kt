package qafila.sim

import qafila.content.*
import qafila.core.L
import qafila.model.*
import qafila.state.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object Events {
    private val db get() = Content.db

    fun currentBiome(s: GameState): Biome =
        s.journey?.let { s.map.routes[it.route].biome } ?: s.node.biome

    fun currentFaction(s: GameState): String? =
        s.journey?.let { s.map.nodes[it.to].faction } ?: s.node.faction

    fun eval(s: GameState, c: Cond, actor: String? = null): Boolean = when (c) {
        is Cond.OnBiome -> currentBiome(s) in c.biomes
        is Cond.AtNodeKind -> s.journey == null && s.node.kind in c.kinds
        is Cond.InSeason -> s.seasonPhase() in c.phases
        is Cond.WeatherIs -> s.weather[currentBiome(s)] in c.weathers
        is Cond.MinDay -> s.day >= c.day
        is Cond.MaxDay -> s.day <= c.day
        is Cond.HasFlag -> c.flag in s.flags
        is Cond.NoFlag -> c.flag !in s.flags
        is Cond.CounterAtLeast -> s.counter(c.name) >= c.value
        is Cond.HasGood -> (s.caravan.cargo[c.good]?.takeIf { it.contract < 0 }?.qty ?: 0) >= c.qty
        is Cond.HasCategory -> s.caravan.cargo.entries.filter { it.value.contract < 0 && db.goodById[it.key]?.category == c.category }.sumOf { it.value.qty } >= c.qty
        is Cond.CargoAtLeast -> s.caravan.cargo.values.filter { it.contract < 0 }.sumOf { it.qty } >= c.units
        is Cond.HasRole -> Calc.hasRole(s, c.role)
        is Cond.HasCrew -> s.caravan.crew.any { it.id == c.crew }
        is Cond.LacksCrew -> s.caravan.crew.none { it.id == c.crew }
        is Cond.CrewAtLeast -> s.caravan.crew.size >= c.n
        is Cond.HasItem -> c.item in s.caravan.items
        is Cond.LacksItem -> c.item !in s.caravan.items
        is Cond.GoldAtLeast -> s.caravan.gold >= c.gold
        is Cond.DebtAtLeast -> s.caravan.debt >= c.debt
        is Cond.WaterBelow -> s.caravan.water < c.units
        is Cond.WaterAtLeast -> s.caravan.water >= c.units
        is Cond.FoodAtLeast -> s.caravan.food >= c.units
        is Cond.FoodBelow -> s.caravan.food < c.units
        is Cond.MoraleBelow -> Calc.morale(s) < c.value
        is Cond.MoraleAtLeast -> Calc.morale(s) >= c.value
        is Cond.RepAtLeast -> Calc.rep(s, c.faction) >= c.value
        is Cond.RepBelow -> Calc.rep(s, c.faction) < c.value
        is Cond.CamelsAtLeast -> s.caravan.camels.size >= c.n
        is Cond.SkillAtLeast -> Calc.skill(s, c.skill) >= c.value
        is Cond.RivalNear -> rivalNear(s)
        is Cond.DangerAtLeast -> (s.journey?.let { s.map.routes[it.route].danger } ?: 0) >= c.value
        is Cond.HasModifier -> c.modifier in s.config.modifiers
        is Cond.StartedAs -> s.config.caravan == c.caravan
        is Cond.HasContract -> s.contracts.any { it.status == ContractStatus.ACTIVE }
        is Cond.InTerritory -> currentFaction(s) == c.faction
        is Cond.AnyWounded -> s.caravan.crew.any { it.wounded > 0 || it.health < 60 }
        is Cond.AnyOf -> c.conds.any { eval(s, it, actor) }
        is Cond.Not -> !eval(s, c.cond, actor)
        is Cond.Chance -> true // evaluated once at pick time (see eligible)
    }

    fun rivalNear(s: GameState): Boolean {
        val here = s.journey?.let { listOf(it.from, it.to) } ?: listOf(s.caravan.node)
        val r = s.rival
        if (r.finished) return false
        val rn = if (r.route >= 0) listOf(s.map.routes[r.route].a, s.map.routes[r.route].b) else listOf(r.node)
        return here.any { h -> rn.any { it == h || s.map.routeBetween(it, h) != null } }
    }

    fun eligible(s: GameState, e: EventDef): Boolean {
        if (e.once && e.id in s.seenEvents) return false
        if (!e.once && s.counter("cd_${e.id}") > s.day) return false
        if (e.crew != null && s.caravan.crew.none { it.id == e.crew }) return false
        if (e.actorRole != null && !Calc.hasRole(s, e.actorRole)) return false
        for (c in e.conds) {
            if (c is Cond.Chance) { if (!s.rngEvents.chance(c.p)) return false; continue }
            if (!eval(s, c)) return false
        }
        // at least one choice must be available (no dead ends)
        return e.choices.any { ch -> ch.requires.all { eval(s, it) } }
    }

    fun pick(s: GameState, trigger: Trigger): EventDef? {
        val pool = db.eventsByTrigger[trigger] ?: return null
        val ok = pool.filter { it.crew == null && eligible(s, it) }
        return s.rngEvents.weighted(ok) { it.weight }
    }

    fun dueScheduled(s: GameState): Pair<EventDef, String?>? {
        val due = s.scheduled.firstOrNull { it.day <= s.day } ?: return null
        s.scheduled.remove(due)
        val def = db.eventById[due.event] ?: return null
        if (def.crew != null && s.caravan.crew.none { it.id == def.crew }) return null
        if (!def.choices.any { ch -> ch.requires.all { eval(s, it) } }) return null
        return def to due.actor
    }

    /** Personal story beat for a crew member who has been with the caravan long enough. */
    fun crewStoryDue(s: GameState): Pair<EventDef, String?>? {
        for (m in s.caravan.crew) {
            val def = db.crewById[m.id] ?: continue
            if (m.storyStage >= def.story.size) continue
            if (s.day - m.joinedDay < 10 + m.storyStage * 14) continue
            if (s.counter("story_cd") > s.day) continue
            val ev = db.eventById[def.story[m.storyStage]] ?: continue
            if (ev.id in s.seenEvents) { m.storyStage++; continue }
            if (!ev.conds.filter { it !is Cond.Chance }.all { eval(s, it) }) continue
            if (!s.rngEvents.chance(0.3)) continue
            m.storyStage++
            if (m.storyStage >= def.story.size) s.counters["stories_completed"] = s.counter("stories_completed") + 1
            s.counters["story_cd"] = s.day + 6
            return ev to m.id
        }
        return null
    }

    fun start(s: GameState, e: EventDef, actorHint: String?) {
        val actor = actorHint ?: e.crew ?: run {
            val pool = if (e.actorRole != null) s.caravan.crew.filter { db.crewById[it.id]?.role == e.actorRole } else s.caravan.crew
            s.rngEvents.pickOrNull(pool)?.id
        }
        s.event = EventInstance(e.id, actor, node = s.caravan.node)
        s.phase = Phase.EVENT
        s.seenEvents.add(e.id)
        if (!e.once) s.counters["cd_${e.id}"] = s.day + 20
        s.stats.events++
    }

    private val genderToken = Regex("""\[\[([^|\]]*)\|([^\]]*)]]""")

    /** Resolves [[masculine|feminine]] tokens by the acting crew member's gender (masculine if none). */
    fun gendered(text: String, female: Boolean): String =
        genderToken.replace(text) { m -> if (female) m.groupValues[2] else m.groupValues[1] }

    fun text(s: GameState, raw: L, actor: String?): L {
        val actorName = actor?.let { Names.crew(it) } ?: L("أحد الرجال", "one of the crew")
        val female = actor?.let { db.crewById[it]?.female } ?: false
        val dest = s.journey?.let { Names.node(s, it.to) } ?: Names.node(s, s.caravan.node)
        return L(gendered(raw.ar, female), gendered(raw.en, female)).fill(
            "actor" to actorName,
            "node" to Names.node(s, s.caravan.node),
            "dest" to dest,
            "rival" to Names.rival(s),
            "faction" to Names.faction(currentFaction(s)),
        )
    }

    fun choiceAvailable(s: GameState, ch: ChoiceDef): Boolean = ch.requires.all { eval(s, it) }

    fun choose(s: GameState, index: Int): ActionResult {
        if (s.phase != Phase.EVENT) return ActionResult.fail("لا حدث الآن.", "No event right now.")
        val inst = s.event ?: return ActionResult.fail("لا حدث الآن.", "No event right now.")
        if (inst.chosen >= 0) return ActionResult.fail("اخترت بالفعل.", "You already chose.")
        val def = db.event(inst.event)
        val ch = def.choices.getOrNull(index) ?: return ActionResult.fail("خيار غير موجود.", "No such choice.")
        if (!choiceAvailable(s, ch)) return ActionResult.fail("هذا الخيار غير متاح.", "That choice isn't available.")
        var success = true
        if (ch.check != null) {
            val p = Calc.checkChance(s, ch.check.skill, ch.check.difficulty)
            success = s.rngEvents.chance(p)
        }
        val outcome = if (success) ch.success else (ch.failure ?: ch.success)
        inst.chosen = index
        inst.success = success
        inst.outcomeText = text(s, outcome.text, inst.actor)
        s.stats.choices.add("${def.id}:$index:${if (success) "s" else "f"}")
        val summary = mutableListOf<L>()
        for (eff in outcome.effects) applyEffect(s, eff, inst, summary)
        inst.effectsSummary = summary
        s.log(L("{t}", "{t}").fill("t" to def.title), LogKind.EVENT)
        return ActionResult.OK
    }

    fun finish(s: GameState): ActionResult {
        val inst = s.event ?: return ActionResult.fail("لا حدث.", "No event.")
        if (inst.chosen < 0) return ActionResult.fail("اختر أولًا.", "Choose first.")
        s.event = null
        val enemy = inst.followEncounter
        if (s.phase == Phase.ENDED) return ActionResult.OK
        Engine.checkEnd(s)
        if (s.phase == Phase.ENDED) return ActionResult.OK
        if (enemy != null && db.enemyById[enemy] != null) {
            Combat.start(s, enemy)
            return ActionResult.OK
        }
        Engine.resume(s)
        return ActionResult.OK
    }

    private fun addGood(s: GameState, good: String, qty: Int, summary: MutableList<L>) {
        val g = db.goodById[good] ?: return
        val c = s.caravan
        if (qty > 0) {
            val lot = c.cargo.getOrPut(good) { CargoLot(0, 0.0) }
            lot.qty += qty
            summary += L("+{q} {g}", "+{q} {g}").fill("g" to g.name).fillRaw("q" to "$qty")
        } else if (qty < 0) {
            val lot = c.cargo[good] ?: return
            if (lot.contract >= 0) return
            val n = min(lot.qty, -qty)
            val avg = lot.cost / max(1, lot.qty)
            lot.qty -= n; lot.cost -= avg * n
            if (lot.qty <= 0) c.cargo.remove(good)
            if (n > 0) summary += L("−{q} {g}", "−{q} {g}").fill("g" to g.name).fillRaw("q" to "$n")
        }
    }

    fun loseCargoPct(s: GameState, pct: Int, summary: MutableList<L>) {
        val ids = s.caravan.cargo.filter { it.value.contract < 0 }.keys.toList()
        for (id in ids) {
            val lot = s.caravan.cargo[id] ?: continue
            val n = (lot.qty * pct / 100.0).roundToInt().coerceAtMost(lot.qty)
            if (n > 0) addGood(s, id, -n, summary)
        }
    }

    fun applyEffect(s: GameState, e: Effect, inst: EventInstance?, summary: MutableList<L>) {
        val c = s.caravan
        val actor = inst?.actor?.let { a -> c.crew.firstOrNull { it.id == a } }
        when (e) {
            is Effect.Gold -> {
                s.counters["event_gold"] = s.counter("event_gold") + e.amount
                if (e.amount >= 0) { c.gold += e.amount; summary += L("+{n} دينار", "+{n} dinars").fillRaw("n" to "${e.amount}") }
                else {
                    val pay = min(c.gold, -e.amount)
                    c.gold -= pay
                    val rest = -e.amount - pay
                    if (rest > 0) c.debt += rest
                    summary += L("−{n} دينار", "−{n} dinars").fillRaw("n" to "${-e.amount}")
                }
            }
            is Effect.GoldPct -> {
                val d = (c.gold * e.pct / 100.0).roundToInt()
                c.gold = max(0, c.gold + d)
                summary += L("{n} دينار", "{n} dinars").fillRaw("n" to (if (d >= 0) "+$d" else "−${-d}"))
            }
            is Effect.Good -> addGood(s, e.good, e.qty, summary)
            is Effect.GoodCat -> {
                if (e.qty > 0) {
                    val pool = db.goods.filter { it.category == e.category && it.unlock == null }
                    s.rngEvents.pickOrNull(pool)?.let { addGood(s, it.id, e.qty, summary) }
                } else {
                    val have = c.cargo.filter { it.value.contract < 0 && db.goodById[it.key]?.category == e.category }.keys.toList()
                    s.rngEvents.pickOrNull(have)?.let { addGood(s, it, e.qty, summary) }
                }
            }
            is Effect.LoseCargoPct -> loseCargoPct(s, e.pct, summary)
            is Effect.Water -> {
                c.water = (c.water + e.units).coerceIn(0.0, max(c.water, Calc.maxWater(s)))
                summary += L("{n} ماء", "{n} water").fillRaw("n" to signed(e.units))
            }
            is Effect.Food -> { c.food = max(0.0, c.food + e.units); summary += L("{n} مؤونة", "{n} provisions").fillRaw("n" to signed(e.units)) }
            is Effect.Morale -> {
                for (m in c.crew) m.morale = (m.morale + e.amount).coerceIn(0.0, 100.0)
                summary += L("{n} معنويات", "{n} morale").fillRaw("n" to signed(e.amount))
            }
            is Effect.ActorMorale -> actor?.let { it.morale = (it.morale + e.amount).coerceIn(0.0, 100.0); summary += L("{a}: {n} معنويات", "{a}: {n} morale").fill("a" to Names.crew(it.id)).fillRaw("n" to signed(e.amount)) }
            is Effect.Health -> {
                for (m in c.crew) m.health = (m.health + e.amount).coerceIn(5.0, 100.0)
                c.leaderHealth = (c.leaderHealth + e.amount).coerceIn(5.0, 100.0)
                summary += L("{n} صحة", "{n} health").fillRaw("n" to signed(e.amount))
            }
            is Effect.ActorHealth -> actor?.let { it.health = (it.health + e.amount).coerceIn(5.0, 100.0); summary += L("{a}: {n} صحة", "{a}: {n} health").fill("a" to Names.crew(it.id)).fillRaw("n" to signed(e.amount)) }
            is Effect.Injure -> actor?.let { it.wounded += e.days; it.health = max(10.0, it.health - 20); summary += L("{a} مصاب", "{a} is wounded").fill("a" to Names.crew(it.id)) }
            is Effect.CamelHealth -> {
                for (camel in c.camels) camel.health = (camel.health + e.amount).coerceIn(1.0, 100.0)
                summary += L("{n} صحة الإبل", "{n} camel health").fillRaw("n" to signed(e.amount))
            }
            is Effect.Camels -> {
                if (e.n > 0) {
                    repeat(e.n) {
                        val breed = if (e.breed.isNotEmpty() && db.breedById[e.breed] != null) e.breed else s.rngEvents.pick(db.breeds).id
                        c.camels.add(Camel(c.nextCamelId++, breed, s.rngEvents.nextInt(qafila.content.base.CAMEL_NAMES.size), 80.0))
                    }
                    summary += L("+{n} إبل", "+{n} camels").fillRaw("n" to "${e.n}")
                } else {
                    val n = min(c.camels.size, -e.n)
                    repeat(n) { c.camels.removeAt(s.rngEvents.nextInt(c.camels.size)) }
                    s.stats.camelsLost += n
                    if (n > 0) summary += L("−{n} إبل", "−{n} camels").fillRaw("n" to "$n")
                }
            }
            is Effect.Rep -> changeRep(s, e.faction, e.amount, summary)
            is Effect.RepLocal -> currentFaction(s)?.let { changeRep(s, it, e.amount, summary) }
            is Effect.SetFlag -> s.flags.add(e.flag)
            is Effect.ClearFlag -> s.flags.remove(e.flag)
            is Effect.Counter -> s.counters[e.name] = s.counter(e.name) + e.delta
            is Effect.Chain -> s.scheduled.add(Scheduled(e.event, s.day + max(0, e.delayDays), inst?.actor))
            is Effect.Encounter -> inst?.followEncounter = e.enemy
            is Effect.Days -> {
                repeat(e.n.coerceIn(0, 6)) {
                    if (s.phase != Phase.ENDED) Engine.advanceDay(s, if (s.journey != null) currentBiome(s) else null, traveling = s.journey != null)
                }
                summary += L("{n} أيام", "{n} days").fillRaw("n" to "+${e.n}")
            }
            is Effect.Reveal -> {
                val here = s.journey?.to ?: s.caravan.node
                val hops = s.map.hops(here)
                val cands = s.map.nodes.filter { !it.known && hops[it.id] in 1..3 }.sortedBy { hops[it.id] }
                var n = 0
                for (node in cands.take(e.n)) {
                    node.known = true; n++
                    for (r in s.map.routesFrom(node.id)) if (s.map.nodes[r.other(node.id)].known) r.known = true
                }
                // also reveal a distant market's prices
                val far = s.markets.keys.filter { it != s.caravan.node && !s.knownPrices.containsKey(it) }
                s.rngEvents.pickOrNull(far)?.let { id -> s.knownPrices[id] = Markets.snapshot(s, s.markets[id]!!, KnowledgeSource.SCOUT) }
                summary += L("معرفة بدروب جديدة", "New roads learned")
            }
            is Effect.Rumor -> Rumors.spawn(s, e.category, e.up, reliable = true)?.let { summary += L("خبر عن الأسعار", "Word on prices") }
            is Effect.ItemGain -> if (db.itemById[e.item] != null && e.item !in c.items) { c.items.add(e.item); summary += L("+{i}", "+{i}").fill("i" to db.item(e.item).name) }
            is Effect.ItemLose -> if (c.items.remove(e.item)) summary += L("−{i}", "−{i}").fill("i" to db.item(e.item).name)
            is Effect.Recruit -> if (db.crewById[e.crew] != null && c.crew.none { it.id == e.crew } && c.crew.size < 8) {
                c.crew.add(CrewMember(e.crew, morale = 75.0, joinedDay = s.day))
                summary += L("انضم {n}", "{n} joined").fill("n" to Names.crew(e.crew))
            }
            is Effect.ActorLeaves -> actor?.let { c.crew.remove(it); summary += L("غادر {n}", "{n} left").fill("n" to Names.crew(it.id)) }
            is Effect.ActorSkill -> actor?.let {
                it.skillBonus[e.skill] = (it.skillBonus[e.skill] ?: 0) + e.amount
                summary += L("{a}: {s} {n}", "{a}: {s} {n}").fill("a" to Names.crew(it.id), "s" to e.skill.label).fillRaw("n" to signed(e.amount))
            }
            is Effect.PriceShock -> {
                val node = s.journey?.to ?: s.caravan.node
                val m = s.markets[node]
                if (m != null) for (mg in m.goods) if (db.goodById[mg.good]?.category == e.category) Markets.shock(m, mg.good, e.mul, e.days)
            }
            is Effect.OfferContract -> Contracts.offerFromTemplate(s, e.template)?.let { summary += L("عقد جديد", "New contract offered") }
            is Effect.Debt -> { c.debt = max(0, c.debt + e.amount); summary += L("{n} دين", "{n} debt").fillRaw("n" to signed(e.amount)) }
            is Effect.HealAll -> { for (m in c.crew) { m.health = 100.0; m.wounded = 0 }; c.leaderHealth = 100.0; summary += L("شُفي الجميع", "Everyone healed") }
            is Effect.Renown -> s.counters["bonus_renown"] = s.counter("bonus_renown") + e.amount
            is Effect.Confiscate -> Smuggling.confiscate(s, e.finePct, summary)
            is Effect.PayContraband -> Smuggling.payBribe(s, e.pct, summary)
        }
    }

    fun changeRep(s: GameState, faction: String, amount: Int, summary: MutableList<L>?) {
        if (db.factionById[faction] == null) return
        val mul = Calc.pct(s, Stat.REPUTATION_PCT)
        val d = (amount * (if (amount > 0) mul else 1.0)).roundToInt()
        s.reputation[faction] = ((s.reputation[faction] ?: 0) + d).coerceIn(-100, 100)
        summary?.add(L("{f} {n}", "{f} {n}").fill("f" to db.faction(faction).name).fillRaw("n" to signed(d)))
    }

    private fun signed(n: Int) = if (n >= 0) "+$n" else "−${abs(n)}"
}
