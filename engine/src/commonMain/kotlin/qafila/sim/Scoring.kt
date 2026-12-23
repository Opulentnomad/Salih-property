package qafila.sim

import qafila.content.Content
import qafila.state.*
import kotlin.math.max
import kotlin.math.roundToInt

object Scoring {
    /** A season abandoned before this many days earns nothing (no renown, records or achievements). */
    const val ABANDON_MIN_DAYS = 20

    fun countsForMeta(reason: EndReason, day: Int): Boolean = reason != EndReason.ABANDONED || day >= ABANDON_MIN_DAYS

    fun finish(s: GameState, reason: EndReason) {
        if (s.phase == Phase.ENDED) return
        val nw = Calc.netWorth(s)
        var score = max(0, nw)
        if (reason.victory) {
            score += 1500 + max(0, s.seasonDays - s.day) * 20
            if (!s.grand.rivalFirst) score += 800
        } else {
            // partial credit for progress on the grand contract
            val total = s.grand.goods.values.sum().coerceAtLeast(1)
            val done = s.grand.goods.entries.sumOf { (g, q) -> minOf(q, s.grand.delivered[g] ?: 0) }
            score = (score * 0.6 + 600.0 * done / total).roundToInt()
        }
        score += s.reputation.values.filter { it > 0 }.sum() * 3
        val mods = s.config.modifiers.mapNotNull { Content.db.modifierById[it] }
        val modMul = 1.0 + mods.sumOf { it.renownPct } / 100.0
        val renownBase = if (reason.victory) score / 55.0 else score / 140.0
        val renown = (renownBase * s.config.difficulty.renownMul * modMul * qafila.meta.Legacy.renownBonus(s.config.legacyRank)).roundToInt() + s.counter("bonus_renown")
        val beat = nw > Rival.netWorth(s) && !(s.rival.finished && !reason.victory)
        s.result = RunResult(reason, s.day, score, nw, if (countsForMeta(reason, s.day)) max(1, renown) else 0, beat)
        s.phase = Phase.ENDED
        s.journey = null
        s.log(qafila.core.L("انتهى الموسم: {r}", "The season is over: {r}").fill("r" to reason.label), LogKind.INFO)
    }
}
