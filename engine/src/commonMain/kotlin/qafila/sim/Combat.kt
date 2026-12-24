package qafila.sim

import qafila.content.*
import qafila.core.L
import qafila.model.*
import qafila.state.*
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Turn-based encounters with telegraphed intents and non-violent exits. */
object Combat {
    private val db get() = Content.db

    fun pickEnemy(s: GameState, route: Route): EnemyDef? {
        val tierCap = 1 + (s.day * 4 / max(1, s.seasonDays)) + (if (route.danger >= 7) 1 else 0)
        val wolves = Calc.rep(s, "wolves")
        val pool = db.enemies.filter { e ->
            val terrainOk = if (route.sea) e.seaOnly || e.kind == EnemyKind.PIRATES || e.id == "wreckers"
            else !e.seaOnly && (e.biomes.isEmpty() || route.biome in e.biomes)
            terrainOk && e.tier <= tierCap && s.day >= e.minDay
        }
        return s.rngCombat.weighted(pool) { e ->
            var w = 10.0 / e.tier
            if (e.kind == EnemyKind.RAIDERS || e.kind == EnemyKind.OUTLAWS) w *= if (wolves >= 20) 0.4 else 1.0
            if (e.kind == EnemyKind.TOLL && route.danger <= 3) w *= 2.0
            w
        }
    }

    fun scale(s: GameState): Double = (0.8 + 0.6 * s.day / max(1.0, s.seasonDays.toDouble())) * sqrt(s.config.difficulty.dangerMul)

    fun start(s: GameState, enemyId: String, strength: Double = 1.0) {
        val def = db.enemy(enemyId)
        val k = scale(s)
        val enc = Encounter(
            enemy = enemyId,
            hp = def.hp * k * strength, maxHp = def.hp * k * strength,
            resolve = def.resolve * k * strength, maxResolve = def.resolve * k * strength,
            intent = IntentType.PROWL, intentPower = 1.0,
        )
        rollIntent(s, enc, def)
        enc.log += L("ظهر {e}!", "{e} appear!").fill("e" to def.name)
        s.encounter = enc
        s.phase = Phase.ENCOUNTER
        s.stats.encounters++
    }

    fun guards(s: GameState): List<CrewMember> = s.caravan.crew.filter { m ->
        val d = db.crewById[m.id] ?: return@filter false
        (d.role == Role.GUARD || (d.skills[Skill.COMBAT] ?: 0) >= 2) && m.health >= 20 && m.wounded == 0
    }

    private fun combatSkill(m: CrewMember?, s: GameState): Int {
        if (m == null) return s.caravan.leaderSkills[Skill.COMBAT] ?: 0
        val d = db.crewById[m.id] ?: return 0
        return (d.skills[Skill.COMBAT] ?: 0) + (m.skillBonus[Skill.COMBAT] ?: 0)
    }

    fun hasBow(s: GameState) = s.caravan.items.any { "bow" in (db.itemById[it]?.tags ?: emptySet()) } ||
        s.caravan.crew.any { it.id == "mutlaq" }

    /** Moves available to the player this round, with the acting crew member (null = leader/caravan). */
    fun moves(s: GameState): List<Pair<CombatMove, String?>> {
        val enc = s.encounter ?: return emptyList()
        if (enc.finished) return emptyList()
        val def = db.enemy(enc.enemy)
        val out = mutableListOf<Pair<CombatMove, String?>>()
        val g = guards(s)
        fun ready(move: CombatMove, who: String?) = (enc.cooldowns["${move.name}:${who ?: "-"}"] ?: 0) <= 0
        if (g.isEmpty()) out += CombatMove.STRIKE to null
        for (m in g) {
            out += CombatMove.STRIKE to m.id
            if (ready(CombatMove.SHIELD, m.id)) out += CombatMove.SHIELD to m.id
            if (ready(CombatMove.INTIMIDATE, m.id)) out += CombatMove.INTIMIDATE to m.id
        }
        if (hasBow(s) && ready(CombatMove.VOLLEY, null)) out += CombatMove.VOLLEY to null
        if (ready(CombatMove.RALLY, null)) out += CombatMove.RALLY to null
        if (Calc.skill(s, Skill.NAVIGATION) >= 3 && ready(CombatMove.FEINT, null)) out += CombatMove.FEINT to null
        out += CombatMove.NEGOTIATE to null
        if (bribeCost(s) != null) out += CombatMove.BRIBE to null
        out += CombatMove.FLEE to null
        out += CombatMove.SURRENDER to null
        return out
    }

    /** Gold (or provisions for beasts) needed to buy them off; null if impossible. */
    fun bribeCost(s: GameState): Int? {
        val enc = s.encounter ?: return null
        val def = db.enemy(enc.enemy)
        if (def.kind == EnemyKind.BEAST) return if (s.caravan.food >= 8) 8 else null
        val cost = (def.bribe * scale(s) * Calc.pct(s, Stat.BRIBE_PCT) * (1 + enc.anger * 0.25)).roundToInt()
        return if (s.caravan.gold >= cost) cost else null
    }

    fun negotiateChance(s: GameState): Double {
        val enc = s.encounter ?: return 0.0
        val def = db.enemy(enc.enemy)
        val skill = if (def.kind == EnemyKind.BEAST) Skill.ANIMALS else def.negotiateSkill
        val broken = 1.0 - enc.resolve / enc.maxResolve
        val diff = def.negotiateDifficulty + enc.anger + enc.negotiateTries - (broken * 3).roundToInt() - (if (enc.intent == IntentType.DEMAND) 1 else 0) +
            (if (def.kind == EnemyKind.RAIDERS && Calc.rep(s, "wolves") >= 20) -2 else 0)
        return Calc.checkChance(s, skill, diff)
    }

    fun fleeChance(s: GameState): Double {
        val enc = s.encounter ?: return 0.0
        val def = db.enemy(enc.enemy)
        val fast = s.caravan.camels.map { db.breedById[it.breed]?.speed ?: 1.0 }.minOrNull() ?: 1.0
        val load = Calc.loadRatio(s)
        val p = 0.35 + 0.1 * (Calc.skill(s, Skill.NAVIGATION) - def.fleeDifficulty) + Calc.stat(s, Stat.FLEE) * 0.05 +
            (fast - 1.0) * 0.8 - max(0.0, load - 0.8) * 0.5
        return p.coerceIn(0.1, 0.9)
    }

    fun act(s: GameState, move: CombatMove, crewId: String?): ActionResult {
        if (s.phase != Phase.ENCOUNTER) return ActionResult.fail("لا مواجهة الآن.", "No encounter right now.")
        val enc = s.encounter ?: return ActionResult.fail("لا مواجهة.", "No encounter.")
        if (enc.finished) return ActionResult.fail("انتهت المواجهة.", "The encounter is over.")
        if (moves(s).none { it.first == move && (it.second == crewId || (it.second == null && crewId == null)) })
            return ActionResult.fail("هذا التصرف غير متاح الآن.", "That move isn't available now.")
        val def = db.enemy(enc.enemy)
        val rng = s.rngCombat
        val actor = crewId?.let { id -> s.caravan.crew.firstOrNull { it.id == id } }
        val who = actor?.let { Names.crew(it.id) } ?: L("أنت", "You")
        val fem = actor?.let { db.crewById[it.id]?.female } == true
        /** verb agreement: you / he / she */
        fun line(you: L, he: L, she: L) = (if (actor == null) you else if (fem) she else he).fill("w" to who)
        var enemyActs = true
        var enemyBonus = 1.0
        val dmgMul = (if (enc.braced) 0.5 else 1.0)
        enc.braced = false
        when (move) {
            CombatMove.STRIKE -> {
                val dmg = (4 + combatSkill(actor, s) * 3 + Calc.stat(s, Stat.GUARD_DAMAGE)) * rng.range(0.8, 1.2) * dmgMul
                enc.hp -= dmg; enc.resolve -= dmg * 0.3
                enc.log += line(L("تضرب: −{d}", "You strike: −{d}"), L("{w} يضرب: −{d}", "{w} strikes: −{d}"), L("{w} تضرب: −{d}", "{w} strikes: −{d}")).fillRaw("d" to "${dmg.roundToInt()}")
            }
            CombatMove.VOLLEY -> {
                val dmg = (3 + Calc.skill(s, Skill.COMBAT) * 2.5) * rng.range(0.8, 1.2) * dmgMul
                enc.hp -= dmg; enc.resolve -= 6.0
                enc.log += L("رشقة سهام: −{d}", "A volley of arrows: −{d}").fillRaw("d" to "${dmg.roundToInt()}")
            }
            CombatMove.SHIELD -> {
                enc.guardBraced = 0.6
                enc.log += line(L("ترفع الترس.", "You raise a shield wall."), L("{w} يرفع الترس.", "{w} raises a shield wall."), L("{w} ترفع الترس.", "{w} raises a shield wall."))
            }
            CombatMove.INTIMIDATE -> {
                val d = 6.0 + combatSkill(actor, s) * 2.0 + Calc.skill(s, Skill.LORE) * 0.5
                enc.resolve -= d
                enc.log += line(L("تصرخ فيهم: −{d} عزيمة", "You roar at them: −{d} resolve"), L("{w} يصرخ فيهم: −{d} عزيمة", "{w} roars at them: −{d} resolve"), L("{w} تصرخ فيهم: −{d} عزيمة", "{w} roars at them: −{d} resolve")).fillRaw("d" to "${d.roundToInt()}")
            }
            CombatMove.RALLY -> {
                for (m in s.caravan.crew) { m.morale = min(100.0, m.morale + 6.0); if (m.health < 60) m.health += 8.0 }
                enc.log += L("تشحذ همم رجالك.", "You rally your people.")
            }
            CombatMove.FEINT -> {
                enc.feinted = true
                enc.log += L("الدليل يخدعهم بمناورة بين الكثبان.", "Your guide leads them astray among the dunes.")
            }
            CombatMove.NEGOTIATE -> {
                val p = negotiateChance(s)
                if (rng.chance(p)) {
                    if (def.kind == EnemyKind.TOLL || enc.intent == IntentType.DEMAND) {
                        val toll = (def.bribe * scale(s) * 0.45).roundToInt()
                        val paid = min(toll, s.caravan.gold)
                        s.caravan.gold -= paid
                        enc.lootSummary += L("دفعت مكسًا مخففًا: {g} دينار", "You paid a reduced toll: {g} dinars").fillRaw("g" to "$paid")
                    }
                    enc.log += L("نجح التفاوض.", "The negotiation succeeded.")
                    end(s, EncounterOutcome.NEGOTIATED)
                    return ActionResult.OK
                } else {
                    enc.anger++
                    enc.negotiateTries++
                    enemyBonus = 1.2
                    enc.log += L("رفضوا كلامك وازدادوا غضبًا.", "They reject your words and grow angrier.")
                }
            }
            CombatMove.BRIBE -> {
                val cost = bribeCost(s) ?: return ActionResult.fail("لا تملك ما يكفي.", "You can't afford it.")
                if (def.kind == EnemyKind.BEAST) {
                    s.caravan.food -= cost
                    enc.lootSummary += L("رميت لهم {n} من المؤونة", "You threw them {n} provisions").fillRaw("n" to "$cost")
                } else {
                    s.caravan.gold -= cost
                    enc.lootSummary += L("دفعت {n} دينار", "You paid {n} dinars").fillRaw("n" to "$cost")
                }
                end(s, EncounterOutcome.BRIBED)
                return ActionResult.OK
            }
            CombatMove.FLEE -> {
                if (rng.chance(fleeChance(s))) {
                    val summary = mutableListOf<L>()
                    if (Calc.loadRatio(s) > 0.7) Events.loseCargoPct(s, 8, summary)
                    enc.lootSummary += summary
                    enc.log += L("أفلتت القافلة منهم.", "The caravan slipped away.")
                    end(s, EncounterOutcome.FLED)
                    return ActionResult.OK
                } else {
                    enemyBonus = 1.3
                    enc.log += L("فشلت محاولة الفرار!", "The escape attempt failed!")
                }
            }
            CombatMove.SURRENDER -> {
                val summary = mutableListOf<L>()
                if (def.kind == EnemyKind.BEAST) {
                    val lost = (s.caravan.food * 0.4).roundToInt()
                    s.caravan.food -= lost
                    summary += L("تركت لهم {n} من المؤونة", "You left them {n} provisions").fillRaw("n" to "$lost")
                } else {
                    Events.loseCargoPct(s, 30, summary)
                    val g = (s.caravan.gold * 0.1).roundToInt()
                    s.caravan.gold -= g
                    if (g > 0) summary += L("−{n} دينار", "−{n} dinars").fillRaw("n" to "$g")
                }
                enc.lootSummary += summary
                end(s, EncounterOutcome.SURRENDERED)
                return ActionResult.OK
            }
        }
        if (move.cooldown > 0) enc.cooldowns["${move.name}:${crewId ?: "-"}"] = move.cooldown + 1

        if (enc.hp <= 0 || enc.resolve <= 0) {
            enc.log += if (enc.hp <= 0) L("انكسر خصمك!", "Your foe is broken!") else L("فقدوا عزيمتهم وولّوا هاربين!", "Their nerve breaks and they flee!")
            victory(s, def)
            return ActionResult.OK
        }
        if (enemyActs) enemyTurn(s, def, enemyBonus)
        if (enc.finished) return ActionResult.OK
        // next round
        enc.round++
        for (k in enc.cooldowns.keys.toList()) enc.cooldowns[k] = (enc.cooldowns[k] ?: 0) - 1
        enc.guardBraced = 0.0
        if (enc.resolve < enc.maxResolve * 0.25 && rng.chance(0.35)) {
            enc.log += L("تراجعوا قبل أن يخسروا كل شيء.", "They pull back before losing everything.")
            end(s, EncounterOutcome.ENEMY_FLED)
            return ActionResult.OK
        }
        rollIntent(s, enc, def)
        return ActionResult.OK
    }

    private fun enemyTurn(s: GameState, def: EnemyDef, bonus: Double) {
        val enc = s.encounter!!
        val rng = s.rngCombat
        val leaderBefore = s.caravan.leaderHealth
        if (enc.feinted) {
            enc.feinted = false
            enc.log += L("ضاعت حركتهم في الفراغ.", "Their move strikes empty air.")
            return
        }
        val power = enc.intentPower * bonus * (1 + enc.anger * 0.1)
        val armor = Calc.stat(s, Stat.GUARD_ARMOR)
        when (enc.intent) {
            IntentType.ATTACK, IntentType.HEAVY_ATTACK -> {
                val heavy = if (enc.intent == IntentType.HEAVY_ATTACK) 1.8 else 1.0
                val dmg = max(0.0, def.attack * scale(s) * power * heavy * rng.range(0.8, 1.2) * (1 - enc.guardBraced) - armor)
                val g = guards(s)
                if (g.isNotEmpty()) {
                    val t = rng.pick(g)
                    t.health -= dmg
                    if (t.health < 25) {
                        t.wounded += 4
                        enc.log += L("أُصيب {n}!", "{n} is wounded!").fill("n" to Names.crew(t.id))
                    } else enc.log += L("هجموا على {n}: −{d}", "They attack {n}: −{d}").fill("n" to Names.crew(t.id)).fillRaw("d" to "${dmg.roundToInt()}")
                    if (t.health <= 0) {
                        if (heavy > 1.0 && rng.chance(0.25)) {
                            s.caravan.crew.remove(t)
                            s.stats.crewLost++
                            enc.log += L("سقط {n} ولم يقم.", "{n} fell and did not rise.").fill("n" to Names.crew(t.id))
                        } else { t.health = 8.0; t.wounded += 6 }
                    }
                } else {
                    s.caravan.leaderHealth -= dmg * 0.8
                    for (m in s.caravan.crew) m.morale -= dmg * 0.3
                    enc.log += L("لا حارس يصدّهم! −{d}", "No guard stops them! −{d}").fillRaw("d" to "${dmg.roundToInt()}")
                }
            }
            IntentType.RAID_CARGO -> {
                val worth = def.attack * scale(s) * power * 7 * (1 - enc.guardBraced)
                val summary = mutableListOf<L>()
                stealWorth(s, worth, summary)
                if (summary.isEmpty()) enc.log += L("فتشوا الأحمال فلم يجدوا شيئًا.", "They searched the packs and found nothing.")
                else enc.log += L("نهبوا من الحمولة.", "They plundered some cargo.")
                enc.lootSummary += summary
            }
            IntentType.MAIM_CAMELS -> {
                val camel = rng.pickOrNull(s.caravan.camels)
                if (camel != null) {
                    camel.health -= def.attack * scale(s) * power * 2.5 * (1 - enc.guardBraced)
                    if (camel.health <= 0) {
                        s.caravan.camels.remove(camel)
                        s.stats.camelsLost++
                        enc.log += L("فقدت ناقة!", "A camel was lost!")
                    } else enc.log += L("جُرحت ناقة.", "A camel was hurt.")
                }
            }
            IntentType.INTIMIDATE -> {
                for (m in s.caravan.crew) m.morale = max(0.0, m.morale - def.attack * power)
                enc.log += L("صيحاتهم تفتّ في عضد الرجال.", "Their war cries sap your people's courage.")
            }
            IntentType.DEMAND -> {
                enc.log += L("ينتظرون جوابك على مطلبهم.", "They wait for your answer to their demand.")
                enc.anger += if (enc.round >= 3) 1 else 0
            }
            IntentType.BRACE -> { enc.braced = true; enc.log += L("يتحصّنون.", "They take cover.") }
            IntentType.CALL_HELP -> {
                enc.hp = min(enc.maxHp * 1.3, enc.hp + enc.maxHp * 0.25)
                enc.log += L("وصلهم مدد!", "Reinforcements arrive!")
            }
            IntentType.PROWL -> enc.log += L("يدورون حولكم.", "They circle you.")
        }
        // defeat check: the line breaks when this turn's blow beats the caravan master down
        val struck = s.caravan.leaderHealth < leaderBefore
        if (struck && s.caravan.leaderHealth <= 0.0) s.flags.add("leader_fell_in_battle")
        if (struck && s.caravan.leaderHealth < 25 && def.kind != EnemyKind.TOLL) defeat(s, def)
    }

    private fun rollIntent(s: GameState, enc: Encounter, def: EnemyDef) {
        val prev = enc.intent
        val pick = s.rngCombat.weighted(def.intents) { iw ->
            var w = iw.weight
            if (iw.type == IntentType.HEAVY_ATTACK && prev == IntentType.HEAVY_ATTACK) w *= 0.2
            if (iw.type == IntentType.ATTACK && prev == IntentType.PROWL) w *= 1.8
            if (iw.type == IntentType.DEMAND && enc.anger >= 2) w *= 0.3
            w
        } ?: IntentWeight(IntentType.ATTACK, 1.0)
        enc.intent = pick.type
        enc.intentPower = pick.power * (if (prev == IntentType.PROWL) 1.4 else 1.0)
    }

    /** Readable preview of what the enemy intends this round. */
    fun intentPreview(s: GameState): L {
        val enc = s.encounter ?: return L.EMPTY
        val def = db.enemy(enc.enemy)
        val k = scale(s) * enc.intentPower * (1 + enc.anger * 0.1)
        return when (enc.intent) {
            IntentType.ATTACK -> L("هجوم ~{d}", "Attack ~{d}").fillRaw("d" to "${(def.attack * k).roundToInt()}")
            IntentType.HEAVY_ATTACK -> L("هجمة عنيفة ~{d}", "Heavy attack ~{d}").fillRaw("d" to "${(def.attack * k * 1.8).roundToInt()}")
            IntentType.RAID_CARGO -> L("نهب حمولة بقيمة ~{d}", "Raid ~{d} worth of cargo").fillRaw("d" to "${(def.attack * k * 7).roundToInt()}")
            IntentType.MAIM_CAMELS -> L("استهداف الإبل", "Target the camels")
            IntentType.INTIMIDATE -> L("تهديد: −{d} معنويات", "Intimidate: −{d} morale").fillRaw("d" to "${(def.attack * k).roundToInt()}")
            IntentType.DEMAND -> L("يطالبون بمكس", "Demand a toll")
            IntentType.BRACE -> L("تحصّن", "Brace")
            IntentType.CALL_HELP -> L("استنجاد", "Call for help")
            IntentType.PROWL -> L("تربّص (الهجمة القادمة أقوى)", "Prowl (next attack stronger)")
        }
    }

    private fun stealWorth(s: GameState, worth: Double, summary: MutableList<L>) {
        var left = worth
        val ids = s.caravan.cargo.filter { it.value.contract < 0 }.entries.sortedByDescending { db.goodById[it.key]?.basePrice ?: 0.0 }.map { it.key }
        for (id in ids) {
            if (left <= 0) break
            val lot = s.caravan.cargo[id] ?: continue
            val price = db.goodById[id]?.basePrice ?: continue
            val n = min(lot.qty, max(1, (left / price).toInt()))
            if (n <= 0) continue
            left -= n * price
            val avg = lot.cost / max(1, lot.qty)
            lot.qty -= n; lot.cost -= avg * n
            if (lot.qty <= 0) s.caravan.cargo.remove(id)
            summary += L("−{q} {g}", "−{q} {g}").fill("g" to Names.good(id)).fillRaw("q" to "$n")
        }
        if (left > 0 && s.caravan.gold > 0) {
            val g = min(s.caravan.gold, left.roundToInt())
            s.caravan.gold -= g
            if (g > 0) summary += L("−{n} دينار", "−{n} dinars").fillRaw("n" to "$g")
        }
    }

    private fun victory(s: GameState, def: EnemyDef) {
        val enc = s.encounter!!
        val loot = (def.lootGold * scale(s) * s.rngCombat.range(0.6, 1.3)).roundToInt()
        if (loot > 0) {
            s.caravan.gold += loot
            enc.lootSummary += L("غنمت {n} دينار", "You took {n} dinars").fillRaw("n" to "$loot")
        }
        for ((f, v) in def.victoryRep) Events.changeRep(s, f, v, enc.lootSummary)
        for (m in s.caravan.crew) m.morale = min(100.0, m.morale + 4)
        s.stats.victories++
        if (def.kind == EnemyKind.RAIDERS || def.kind == EnemyKind.OUTLAWS || def.kind == EnemyKind.PIRATES) {
            s.counters["raiders_beaten"] = s.counter("raiders_beaten") + 1
        }
        end(s, EncounterOutcome.VICTORY)
    }

    private fun defeat(s: GameState, def: EnemyDef) {
        val enc = s.encounter!!
        val summary = mutableListOf<L>()
        if (def.kind == EnemyKind.BEAST) {
            s.rngCombat.pickOrNull(s.caravan.camels)?.let { s.caravan.camels.remove(it); s.stats.camelsLost++; summary += L("−1 ناقة", "−1 camel") }
        } else {
            Events.loseCargoPct(s, 40, summary)
            val g = (s.caravan.gold * 0.25).roundToInt()
            s.caravan.gold -= g
            if (g > 0) summary += L("−{n} دينار", "−{n} dinars").fillRaw("n" to "$g")
        }
        for (m in s.caravan.crew) m.morale = max(0.0, m.morale - 10)
        enc.lootSummary += summary
        enc.log += L("انكسرت القافلة وأخذوا ما أرادوا.", "Your caravan broke and they took what they wanted.")
        s.stats.defeats++
        end(s, EncounterOutcome.DEFEATED)
    }

    private fun end(s: GameState, outcome: EncounterOutcome) {
        val enc = s.encounter!!
        enc.finished = true
        enc.outcome = outcome
        when (outcome) {
            EncounterOutcome.NEGOTIATED -> s.stats.negotiated++
            EncounterOutcome.BRIBED -> s.stats.bribed++
            EncounterOutcome.FLED -> s.stats.fled++
            EncounterOutcome.SURRENDERED -> s.stats.surrendered++
            else -> {}
        }
        s.log(L("مواجهة: {o}", "Encounter: {o}").fill("o" to outcomeLabel(outcome)), LogKind.COMBAT)
    }

    fun outcomeLabel(o: EncounterOutcome): L = when (o) {
        EncounterOutcome.VICTORY -> L("نصر", "Victory")
        EncounterOutcome.NEGOTIATED -> L("صلح بالتفاوض", "Settled by negotiation")
        EncounterOutcome.BRIBED -> L("اشتريت السلامة", "Bought safe passage")
        EncounterOutcome.FLED -> L("نجوت بالفرار", "Escaped")
        EncounterOutcome.SURRENDERED -> L("تنازلت عن حمولة", "Gave up cargo")
        EncounterOutcome.DEFEATED -> L("هزيمة", "Defeat")
        EncounterOutcome.ENEMY_FLED -> L("فرّ الخصم", "The foe fled")
    }

    fun finish(s: GameState): ActionResult {
        val enc = s.encounter ?: return ActionResult.fail("لا مواجهة.", "No encounter.")
        if (!enc.finished) return ActionResult.fail("المواجهة مستمرة.", "The encounter is still on.")
        s.encounter = null
        Engine.checkEnd(s)
        if (s.phase == Phase.ENDED) return ActionResult.OK
        Engine.resume(s)
        return ActionResult.OK
    }
}
