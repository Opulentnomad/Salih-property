package qafila.meta

import qafila.content.Content
import qafila.sim.Calc
import qafila.state.EndReason
import qafila.state.GameState

/** Meta-progression rules: records finished seasons, grants renown, achievements and unlocks. */
object Meta {
    private val db get() = Content.db

    fun isUnlocked(p: Profile, unlockId: String?): Boolean = unlockId == null || unlockId in p.unlocked

    /** Unlock ids that are granted by a renown purchase, with their price. */
    fun shopPrice(unlockId: String): Int = when {
        unlockId.startsWith("caravan_") -> 0 // caravans unlock by deeds, not renown
        unlockId.startsWith("crew_") -> 40
        unlockId.startsWith("item_") -> 35
        unlockId.startsWith("contract_") -> 25
        unlockId.startsWith("good_") -> 60
        unlockId.startsWith("mod_") -> 30
        else -> 50
    }

    fun shopItems(p: Profile): List<String> {
        val ids = mutableListOf<String>()
        db.crew.mapNotNullTo(ids) { it.unlock }
        db.items.mapNotNullTo(ids) { it.unlock }
        db.contracts.mapNotNullTo(ids) { it.unlock }
        db.goods.mapNotNullTo(ids) { it.unlock }
        db.modifiers.mapNotNullTo(ids) { it.unlock }
        return ids.distinct().filter { it !in p.unlocked && shopPrice(it) > 0 }
    }

    fun buy(p: Profile, unlockId: String): Boolean {
        val price = shopPrice(unlockId)
        if (price <= 0 || p.renown < price || unlockId in p.unlocked) return false
        p.renown -= price
        p.unlocked.add(unlockId)
        return true
    }

    /** Records a finished season. Returns newly earned achievement and unlock ids. */
    fun recordRun(p: Profile, s: GameState, now: Long): List<String> {
        val r = s.result ?: return emptyList()
        val newly = mutableListOf<String>()
        val counts = qafila.sim.Scoring.countsForMeta(r.reason, s.day)
        val earned = if (counts) Achievements.evaluate(p, s).filter { it !in p.achievements } else emptyList()
        for (a in earned) { p.achievements[a] = now; newly += "ach:$a" }
        val achRenown = earned.sumOf { db.achievementById[it]?.renown ?: 0 }
        val gain = r.renown + achRenown
        p.renown += gain
        p.renownTotal += gain
        val lt = p.lifetime
        if (counts) {
        lt.runs++
        if (r.reason.victory) lt.wins++
        lt.days += s.day
        lt.legs += s.stats.legs
        lt.distance += s.stats.distance
        lt.goodsSold += s.stats.sold
        lt.tradeProfit += s.stats.tradeProfit
        lt.encounters += s.stats.encounters
        lt.victories += s.stats.victories
        lt.peacefulExits += s.stats.negotiated + s.stats.bribed + s.stats.fled
        lt.contracts += s.stats.contractsDone
        lt.events += s.stats.events
        lt.ruins += s.counter("ruins_explored")
        lt.sandLegs += s.counter("sand_legs")
        lt.smuggled += s.stats.smuggled
        lt.bestScore = maxOf(lt.bestScore, r.score)
        lt.bestNetWorth = maxOf(lt.bestNetWorth, r.netWorth)
        lt.maxCamels = maxOf(lt.maxCamels, s.counter("max_camels"), s.caravan.camels.size)
        }
        p.eventsSeen.addAll(s.seenEvents)
        // New Game+ and challenges
        if (r.reason.victory && !s.config.tutorial && !s.config.daily) {
            s.config.challenge?.let { id -> p.challengesDone.add(id); p.challengeBest[id] = maxOf(p.challengeBest[id] ?: 0, r.score); newly += "challenge:$id" }
            if (s.config.challenge == null) {
                p.pendingLegacy.clear()
                p.pendingLegacy.addAll(Legacy.offer(s, p.legacies).map { it.id })
                p.veteranCrew = s.caravan.crew.maxByOrNull { m -> m.skillBonus.values.sum() * 10 + (s.day - m.joinedDay) }?.id
            }
        }
        if (s.config.tutorial) p.tutorialDone = true
        if (s.config.daily) {
            val key = s.config.seedText
            p.dailyBest[key] = maxOf(p.dailyBest[key] ?: 0, r.score)
        }
        p.history.add(0, RunSummary(
            s.config.seedText, s.config.caravan, s.config.difficulty.name, s.config.modifiers, r.reason.name, r.reason.victory,
            s.day, r.score, r.netWorth, gain, if (s.config.daily) s.config.seedText else null, earned, r.beatRival, now,
        ))
        if (p.history.size > 60) p.history.removeAt(p.history.size - 1)
        newly += applyAchievementUnlocks(p)
        return newly
    }

    /** Deed-based unlocks (caravans, modifiers) derived from lifetime records and achievements. */
    fun applyAchievementUnlocks(p: Profile): List<String> {
        val lt = p.lifetime
        val rules = listOf(
            "caravan_incense_runner" to (lt.wins >= 1),
            "caravan_pearl_merchant" to ("pearl_baron" in p.achievements),
            "caravan_bookseller" to (lt.ruins >= 5),
            "caravan_cameleer" to (lt.maxCamels >= 10),
            "caravan_heir" to (lt.bestNetWorth >= 8000),
            "caravan_warden" to (lt.victories >= 10),
            "caravan_nomad" to (lt.sandLegs >= 50),
            "region_gulf" to (lt.wins >= 1),
            "region_pearl" to (lt.wins >= 1),
            "region_incense" to (p.history.any { it.victory && it.difficulty != "EASY" }),
        )
        val out = mutableListOf<String>()
        for ((id, ok) in rules) if (ok && id !in p.unlocked) { p.unlocked.add(id); out += "unlock:$id" }
        return out
    }

    fun caravanUnlocked(p: Profile, caravanId: String): Boolean = isUnlocked(p, db.caravan(caravanId).unlock)

    @Suppress("unused")
    fun describe(s: GameState): String = "${s.config.caravan} d${s.day} nw=${Calc.netWorth(s)} ${s.result?.reason ?: EndReason.ABANDONED}"
}

/** Legacy choice after a victory: adds the perk and raises the legacy rank by one. */
fun Profile.chooseLegacy(perkId: String): Boolean {
    if (perkId !in pendingLegacy) return false
    legacies.add(perkId)
    if (legacyRank < Legacy.MAX_RANK) legacyRank++
    pendingLegacy.clear()
    return true
}
