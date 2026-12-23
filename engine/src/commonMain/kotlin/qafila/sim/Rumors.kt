package qafila.sim

import qafila.content.Content
import qafila.content.Service
import qafila.core.L
import qafila.model.GoodCategory
import qafila.model.Skill
import qafila.state.*
import kotlin.math.roundToInt

object Rumors {
    private val db get() = Content.db

    fun hear(s: GameState): ActionResult {
        if (s.phase != Phase.AT_NODE) return ActionResult.fail("لست في محطة.", "You're not at a stop.")
        if (Service.COFFEEHOUSE !in Engine.services(s)) return ActionResult.fail("لا مقهى هنا.", "There's no coffeehouse here.")
        val key = "rumor_${s.caravan.node}"
        if (s.counter(key) >= s.day) return ActionResult.fail("سمعت كل ما يُقال هنا اليوم.", "You've heard all the talk here today.")
        if (s.caravan.gold < 3) return ActionResult.fail("ثمن القهوة ثلاثة دنانير.", "Coffee costs three dinars.")
        s.caravan.gold -= 3
        s.counters[key] = s.day
        val r = spawn(s, null, s.rngWorld.chance(0.6), reliable = null)
        // and a merchant shares prices from a distant market
        val far = s.markets.keys.filter { it != s.caravan.node }
        s.rngWorld.pickOrNull(far)?.let { id -> s.knownPrices[id] = Markets.snapshot(s, s.markets[id]!!, KnowledgeSource.RUMOR) }
        if (r == null) s.log(L("لم يكن في المقهى إلا حديث الطقس.", "The coffeehouse talk was only about the weather."), LogKind.INFO)
        return ActionResult.OK
    }

    /** Create a rumour; when reliable (or by chance) it becomes a real demand shock in the future. */
    fun spawn(s: GameState, category: GoodCategory?, up: Boolean, reliable: Boolean?): Rumor? {
        val rng = s.rngWorld
        val here = s.journey?.to ?: s.caravan.node
        val hops = s.map.hops(here)
        val markets = s.markets.values.filter { hops[it.node] in 1..5 }
        val market = rng.pickOrNull(markets) ?: return null
        val goods = market.goods.filter { category == null || db.goodById[it.good]?.category == category }
        val mg = rng.pickOrNull(goods) ?: return null
        val falseRate = Calc.modifiers(s).sumOf { it.falseRumors } + 0.15
        val isTrue = reliable ?: !rng.chance(falseRate.coerceAtMost(0.7))
        val start = s.day + rng.range(3, 7)
        val end = start + rng.range(10, 18)
        val mul = if (up) rng.range(1.5, 2.0) else rng.range(0.55, 0.7)
        val cred = (1 + (if (Calc.skill(s, Skill.LORE) >= 3) 1 else 0) + (if (Calc.rep(s, "scribes") >= 20) 1 else 0) +
            (if (isTrue && rng.chance(0.5)) 1 else 0) - (if (!isTrue && rng.chance(0.5)) 1 else 0)).coerceIn(1, 3)
        val rumor = Rumor(s.newId(), market.node, mg.good, up, mul, start, end, isTrue, s.day, cred)
        s.rumors.add(rumor)
        if (s.rumors.size > 20) s.rumors.removeAt(0)
        s.log(text(s, rumor), LogKind.INFO)
        return rumor
    }

    fun text(s: GameState, r: Rumor): L {
        val t = if (r.up) L("يُقال إن {g} سيغلو في {n} قرابة يوم {d}.", "Word is {g} will soar in {n} around day {d}.")
        else L("يُقال إن {g} سيكسد في {n} قرابة يوم {d}.", "Word is {g} will slump in {n} around day {d}.")
        return t.fill("g" to Names.good(r.good), "n" to Names.node(s, r.node)).fillRaw("d" to "${r.startDay}")
    }

    fun daily(s: GameState) {
        for (r in s.rumors) {
            if (r.reliable && r.startDay == s.day) {
                s.markets[r.node]?.let { Markets.shock(it, r.good, r.mul, r.endDay - r.startDay) }
            }
        }
        s.rumors.removeAll { s.day > it.endDay + 5 }
        // unannounced market events
        if (s.rngWorld.chance(0.04)) {
            val m = s.rngWorld.pickOrNull(s.markets.values.toList()) ?: return
            val mg = s.rngWorld.pickOrNull(m.goods) ?: return
            Markets.shock(m, mg.good, if (s.rngWorld.chance(0.6)) s.rngWorld.range(1.3, 1.7) else s.rngWorld.range(0.6, 0.8), s.rngWorld.range(6, 14))
        }
    }

    @Suppress("unused")
    private fun pct(x: Double) = (x * 100).roundToInt()
}
