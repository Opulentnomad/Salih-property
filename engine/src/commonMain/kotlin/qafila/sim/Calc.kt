package qafila.sim

import qafila.content.Content
import qafila.content.ContentDb
import qafila.content.ModifierDef
import qafila.model.*
import qafila.state.*
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Derived caravan numbers. Recomputed on demand; never stored. */
object Calc {
    val db: ContentDb get() = Content.db

    fun modifiers(s: GameState): List<ModifierDef> = s.config.modifiers.mapNotNull { db.modifierById[it] }

    fun stat(s: GameState, stat: Stat): Double {
        var v = 0.0
        val c = s.caravan
        for (i in c.items) db.itemById[i]?.mods?.forEach { if (it.stat == stat) v += it.value }
        for (m in c.crew) {
            val def = db.crewById[m.id] ?: continue
            for (t in def.traits) db.traitById[t]?.mods?.forEach { if (it.stat == stat) v += it.value }
        }
        db.caravanById[s.config.caravan]?.mods?.forEach { if (it.stat == stat) v += it.value }
        for (m in modifiers(s)) m.mods.forEach { if (it.stat == stat) v += it.value }
        return v
    }

    fun pct(s: GameState, stat: Stat): Double = 1.0 + stat(s, stat) / 100.0

    /** Best crew value for a skill, plus leader, items and teamwork. */
    fun skill(s: GameState, skill: Skill): Int {
        val c = s.caravan
        var best = c.leaderSkills[skill] ?: 0
        var helpers = 0
        for (m in c.crew) {
            val def = db.crewById[m.id] ?: continue
            var v = (def.skills[skill] ?: 0) + (m.skillBonus[skill] ?: 0)
            if (m.wounded > 0) v -= 1
            if (v >= 2) helpers++
            best = max(best, v)
        }
        val itemStat = when (skill) {
            Skill.NAVIGATION -> Stat.NAVIGATION
            Skill.COMBAT -> Stat.COMBAT
            Skill.PROVISION -> Stat.PROVISION
            Skill.TRADE -> Stat.TRADE
            Skill.MEDICINE -> Stat.MEDICINE
            Skill.LORE -> Stat.LORE
            Skill.ANIMALS -> Stat.ANIMALS
        }
        var total = best + stat(s, itemStat).roundToInt() + if (helpers >= 2) 1 else 0
        val morale = morale(s)
        if (morale < 25) total -= 1
        return max(0, total)
    }

    /** Chance (0..1) of passing a skill check of the given difficulty. */
    fun checkChance(s: GameState, skill: Skill, difficulty: Int): Double =
        (0.5 + 0.13 * (skill(s, skill) - difficulty)).coerceIn(0.05, 0.95)

    fun morale(s: GameState): Double {
        val crew = s.caravan.crew
        if (crew.isEmpty()) return 60.0
        return crew.sumOf { it.morale } / crew.size
    }

    fun hasRole(s: GameState, role: Role): Boolean = s.caravan.crew.any { db.crewById[it.id]?.role == role }

    fun capacity(s: GameState): Double {
        var cap = 0.0
        for (camel in s.caravan.camels) {
            val b = db.breedById[camel.breed] ?: continue
            cap += b.capacity * healthFactor(camel.health)
        }
        return max(0.0, (cap + stat(s, Stat.CARGO_CAPACITY)) * pct(s, Stat.CARGO_CAPACITY_PCT))
    }

    fun volumeCapacity(s: GameState): Double {
        var v = 0.0
        for (camel in s.caravan.camels) {
            val b = db.breedById[camel.breed] ?: continue
            v += b.volume
        }
        return max(0.0, (v + stat(s, Stat.VOLUME_CAPACITY)) * pct(s, Stat.CARGO_CAPACITY_PCT))
    }

    private fun healthFactor(h: Double) = when {
        h >= 60 -> 1.0
        h >= 30 -> 0.8
        else -> 0.55
    }

    fun cargoWeight(s: GameState, includeSupplies: Boolean = true): Double {
        var w = 0.0
        for ((id, lot) in s.caravan.cargo) {
            val g = db.goodById[id]
            w += (g?.weight ?: 5.0) * lot.qty
        }
        for (i in s.caravan.items) w += db.itemById[i]?.weight ?: 0.0
        if (includeSupplies) w += s.caravan.water + s.caravan.food
        return w
    }

    fun cargoVolume(s: GameState): Double {
        var v = 0.0
        for ((id, lot) in s.caravan.cargo) v += (db.goodById[id]?.volume ?: 1.0) * lot.qty
        return v
    }

    fun loadRatio(s: GameState): Double {
        val cap = capacity(s)
        if (cap <= 0.0) return if (cargoWeight(s) > 0) 9.0 else 0.0
        return max(cargoWeight(s) / cap, cargoVolume(s) / max(1.0, volumeCapacity(s)))
    }

    fun maxWater(s: GameState): Double = 24.0 + 18.0 * s.caravan.camels.size + stat(s, Stat.WATER_CAPACITY)

    fun people(s: GameState): Int = s.caravan.crew.size + 1 + s.contracts.count { it.status == ContractStatus.ACTIVE && it.kind == qafila.content.ContractKind.ESCORT }

    fun animalWater(s: GameState): Double {
        var w = 0.0
        for ((id, lot) in s.caravan.cargo) {
            val per = qafila.content.base.ANIMAL_WATER[id] ?: continue
            w += per * lot.qty
        }
        return w
    }

    fun waterPerDay(s: GameState, biome: Biome?, traveling: Boolean): Double {
        val season = s.seasonPhase()
        val weather = biome?.let { s.weather[it] } ?: Weather.CLEAR
        val base = people(s) * 1.0 + s.caravan.camels.size * 0.3 + animalWater(s)
        val terrain = if (traveling) (biome?.waterUse ?: 1.0) else 0.7
        val heat = season.heat
        val wise = if (s.flag("legacy:waterwise")) 0.9 else 1.0
        return max(0.0, base * terrain * heat * weather.water * pct(s, Stat.WATER_USE_PCT) * wise)
    }

    fun foodPerDay(s: GameState): Double =
        max(0.0, people(s) * 1.0 * pct(s, Stat.FOOD_USE_PCT) * (1.0 - 0.05 * max(0, skill(s, Skill.PROVISION) - 2)))

    /** Map units per day on a route. Sea lanes depend on the wind, not on the camels. */
    fun speed(s: GameState, route: Route): Double {
        if (route.sea) {
            val w = when (s.weather[Biome.COAST] ?: Weather.CLEAR) {
                Weather.WINDY -> 1.25; Weather.FOG -> 0.7; Weather.SANDSTORM -> 0.6; Weather.RAIN -> 0.85; Weather.HOT, Weather.SCORCHING -> 0.9; else -> 1.0
            }
            return 92.0 * 1.45 * w * (1.0 + 0.03 * max(0, skill(s, Skill.NAVIGATION) - 2)) * pct(s, Stat.SPEED_PCT)
        }
        val camels = s.caravan.camels
        if (camels.isEmpty()) return 30.0
        var slowest = 9.0
        var avgHealth = 0.0
        for (c in camels) {
            val b = db.breedById[c.breed] ?: continue
            slowest = min(slowest, b.speed)
            avgHealth += c.health
        }
        avgHealth /= camels.size
        val weather = s.weather[route.biome] ?: Weather.CLEAR
        val weatherSpeed = if (weather == Weather.SANDSTORM) (weather.speed + 0.15 * stat(s, Stat.STORM_PROTECT)).coerceAtMost(0.8) else weather.speed
        val load = loadRatio(s)
        val loadFactor = if (load <= 1.0) 1.0 else max(0.3, 1.0 - (load - 1.0) * 1.6)
        val healthFactor = 0.6 + 0.4 * (avgHealth / 100.0)
        val nav = 1.0 + 0.03 * max(0, skill(s, Skill.NAVIGATION) - 2)
        return 92.0 * route.biome.speed * weatherSpeed * slowest * loadFactor * healthFactor * nav * pct(s, Stat.SPEED_PCT)
    }

    /** Dhow fare for a sea lane: passengers, camels and cargo. */
    fun seaFare(s: GameState, route: Route): Int =
        (6 + people(s) * 2 + s.caravan.camels.size * 3 + cargoWeight(s, includeSupplies = false) * 0.03 + route.length * 0.02).roundToInt()

    /** Ports have tides; a sailing from a low-tide port waits a day. */
    fun lowTide(s: GameState, node: Int): Boolean = ((s.day + node * 3) % 6) >= 4

    fun travelDays(s: GameState, route: Route): Int = kotlin.math.ceil(route.length / speed(s, route)).toInt().coerceAtLeast(1)

    fun wagesPerWeek(s: GameState): Int {
        val mul = pct(s, Stat.WAGE_PCT) * modifiers(s).fold(1.0) { a, m -> a * m.wageMul }
        return (s.caravan.crew.sumOf { db.crewById[it.id]?.wage ?: 8 } * mul).roundToInt()
    }

    fun standing(rep: Int): Standing = when {
        rep < -40 -> Standing.HOSTILE
        rep < -10 -> Standing.WARY
        rep < 20 -> Standing.NEUTRAL
        rep < 50 -> Standing.FRIENDLY
        else -> Standing.HONORED
    }

    fun rep(s: GameState, faction: String?): Int = if (faction == null) 0 else s.reputation[faction] ?: 0

    /** Trade spread at a node (buy is mid*(1+spread/2), sell mid*(1-spread/2)). */
    fun spread(s: GameState, node: Int): Double {
        val n = s.map.nodes[node]
        var sp = s.config.difficulty.priceSpread
        sp -= 0.012 * max(0, skill(s, Skill.TRADE) - 1)
        sp += when (standing(rep(s, n.faction))) {
            Standing.HOSTILE -> 0.06; Standing.WARY -> 0.025; Standing.NEUTRAL -> 0.0; Standing.FRIENDLY -> -0.015; Standing.HONORED -> -0.03
        }
        sp *= pct(s, Stat.PRICE_SPREAD_PCT)
        return sp.coerceIn(0.035, 0.3)
    }

    fun camelValue(s: GameState): Double = s.caravan.camels.sumOf { (db.breedById[it.breed]?.price ?: 60) * (0.4 + 0.4 * it.health / 100.0) }

    /** Net worth: gold − debt + cargo at base value + half camel value. */
    fun netWorth(s: GameState): Int {
        var cargo = 0.0
        for ((id, lot) in s.caravan.cargo) if (lot.contract < 0) cargo += (db.goodById[id]?.basePrice ?: 0.0) * lot.qty
        return (s.caravan.gold - s.caravan.debt + cargo + camelValue(s)).roundToInt()
    }

    fun dangerMul(s: GameState): Double {
        var m = s.config.difficulty.dangerMul * pct(s, Stat.DANGER_PCT) * qafila.meta.Legacy.dangerMultiplier(s.config.legacyRank)
        for (mod in modifiers(s)) m *= mod.encounterMul
        val wardens = rep(s, "road_wardens")
        if (wardens >= 30) m *= 0.85
        return m
    }
}

enum class Standing(val label: qafila.core.L) {
    HOSTILE(qafila.core.L("عداء", "Hostile")),
    WARY(qafila.core.L("حذر", "Wary")),
    NEUTRAL(qafila.core.L("محايد", "Neutral")),
    FRIENDLY(qafila.core.L("ودّ", "Friendly")),
    HONORED(qafila.core.L("مكانة", "Honored")),
}
