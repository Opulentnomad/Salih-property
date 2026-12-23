package qafila.sim

import qafila.content.Content
import qafila.core.L
import qafila.model.Stat
import qafila.state.*
import kotlin.math.max
import kotlin.math.roundToInt

object Smuggling {
    private val db get() = Content.db

    fun isContrabandHere(s: GameState, good: String): Boolean {
        val f = s.node.faction ?: return false
        return f in (db.goodById[good]?.restrictedBy ?: emptyList())
    }

    fun contraband(s: GameState): List<String> {
        val f = s.node.faction ?: return emptyList()
        return s.caravan.cargo.filter { (id, lot) -> lot.contract < 0 && lot.qty > 0 && f in (db.goodById[id]?.restrictedBy ?: emptyList()) }.keys.toList()
    }

    fun value(s: GameState): Double = contraband(s).sumOf { (db.goodById[it]?.basePrice ?: 0.0) * (s.caravan.cargo[it]?.qty ?: 0) * 1.5 }

    fun inspectionChance(s: GameState): Double {
        val rep = Calc.rep(s, s.node.faction)
        var p = 0.4 - Calc.stat(s, Stat.INSPECTION_EVASION) * 0.08 - (if (rep >= 20) 0.1 else 0.0) + (if (rep < -10) 0.15 else 0.0)
        if (s.node.kind == qafila.model.NodeKind.GREAT_MARKET) p += 0.1
        return p.coerceIn(0.05, 0.85)
    }

    /** Returns true if an inspection event started. */
    fun inspect(s: GameState): Boolean {
        if (!s.rngWorld.chance(inspectionChance(s))) return false
        val def = db.eventById["inspection"] ?: return false
        Events.start(s, def, null)
        s.seenEvents.remove("inspection")
        return true
    }

    fun confiscate(s: GameState, finePct: Int, summary: MutableList<L>) {
        val v = value(s)
        for (id in contraband(s)) {
            val q = s.caravan.cargo[id]?.qty ?: 0
            s.caravan.cargo.remove(id)
            summary += L("صودر {q} {g}", "Confiscated {q} {g}").fill("g" to Names.good(id)).fillRaw("q" to "$q")
        }
        val fine = (v * finePct / 100.0).roundToInt()
        if (fine > 0) {
            val pay = minOf(fine, s.caravan.gold)
            s.caravan.gold -= pay
            if (fine > pay) s.caravan.debt += fine - pay
            summary += L("غرامة {n} دينار", "Fine of {n} dinars").fillRaw("n" to "$fine")
        }
        s.node.faction?.let { Events.changeRep(s, it, -8, summary) }
        s.stats.confiscations++
    }

    fun payBribe(s: GameState, pct: Int, summary: MutableList<L>) {
        val cost = max(10, (value(s) * pct / 100.0).roundToInt())
        if (s.caravan.gold >= cost) {
            s.caravan.gold -= cost
            summary += L("دفعت للمفتش {n} دينار", "Paid the inspector {n} dinars").fillRaw("n" to "$cost")
        } else confiscate(s, 0, summary)
    }

    fun bribeCost(s: GameState, pct: Int): Int = max(10, (value(s) * pct / 100.0).roundToInt())
}
