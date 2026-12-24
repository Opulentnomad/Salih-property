package com.saudinomad.towercontrol.engine

/** Unlock rules and result merging. Pure functions over [SaveData]. */
object Progression {
    fun totalStars(save: SaveData): Int = save.stages.values.sumOf { Integer.bitCount(it.stars) }

    fun airportStars(save: SaveData, airportId: String): Int =
        Campaign.stages(airportId).sumOf { Integer.bitCount(save.stages[it.id]?.stars ?: 0) }

    fun airportFinished(save: SaveData, airportId: String): Boolean =
        Campaign.stages(airportId).all { save.stages[it.id]?.done == true }

    /** Stars needed to open each airport (in campaign order). */
    val AIRPORT_STAR_GATES = mapOf(
        "madinah" to 0,
        "taif" to 5,
        "abha" to 12,
        "jeddah" to 20,
        "dammam" to 28,
        "riyadh" to 36,
    )

    fun airportUnlocked(save: SaveData, airportId: String): Boolean {
        val order = Campaign.airports.map { it.id }
        val idx = order.indexOf(airportId)
        if (idx <= 0) return idx == 0
        val prevDone = airportFinished(save, order[idx - 1])
        return prevDone && totalStars(save) >= (AIRPORT_STAR_GATES[airportId] ?: 0)
    }

    fun stageUnlocked(save: SaveData, stage: StageDef): Boolean {
        if (!airportUnlocked(save, stage.airportId)) return false
        if (stage.hajj) return airportFinished(save, stage.airportId)
        if (stage.number <= 1) return true
        val prev = Campaign.stages(stage.airportId).firstOrNull { it.number == stage.number - 1 } ?: return true
        return save.stages[prev.id]?.done == true
    }

    /** Merges a campaign result into the save. Returns the new save and the number of newly earned stars. */
    fun applyResult(save: SaveData, result: StageResult): Pair<SaveData, Int> {
        if (result.mode != GameMode.CAMPAIGN) return save to 0
        val old = save.stages[result.stageId] ?: StageRecord()
        val bits = old.stars or result.starBits
        val newStars = Integer.bitCount(bits) - Integer.bitCount(old.stars)
        val rec = StageRecord(
            best = maxOf(old.best, result.score),
            stars = bits,
            done = old.done || result.completed,
            plays = old.plays + 1,
        )
        return save.copy(
            stages = save.stages + (result.stageId to rec),
            points = save.points + newStars,
            pointsEarned = save.pointsEarned + newStars,
        ) to newStars
    }

    enum class UpgradeLine { RESERVE_FUEL, RADAR, LIGHTING }

    fun level(u: Upgrades, line: UpgradeLine) = when (line) {
        UpgradeLine.RESERVE_FUEL -> u.reserveFuel
        UpgradeLine.RADAR -> u.radar
        UpgradeLine.LIGHTING -> u.lighting
    }

    /** Cost of the next level, or null when maxed. */
    fun nextCost(u: Upgrades, line: UpgradeLine): Int? {
        val lvl = level(u, line)
        return if (lvl >= Balance.UPGRADE_MAX_LEVEL) null else Balance.UPGRADE_COSTS[lvl]
    }

    /** Buys the next level if affordable; returns null otherwise. */
    fun buy(save: SaveData, line: UpgradeLine): SaveData? {
        val cost = nextCost(save.upgrades, line) ?: return null
        if (save.points < cost) return null
        val u = save.upgrades
        val nu = when (line) {
            UpgradeLine.RESERVE_FUEL -> u.copy(reserveFuel = u.reserveFuel + 1)
            UpgradeLine.RADAR -> u.copy(radar = u.radar + 1)
            UpgradeLine.LIGHTING -> u.copy(lighting = u.lighting + 1)
        }
        return save.copy(upgrades = nu, points = save.points - cost)
    }

    /** Stars needed to unlock each aircraft class in the hangar collection. */
    val CLASS_STAR_GATES = linkedMapOf(
        AircraftClass.LIGHT to 0,
        AircraftClass.REGIONAL to 1,
        AircraftClass.JET to 0,
        AircraftClass.HEAVY to 4,
        AircraftClass.SUPER to 8,
        AircraftClass.HELI to 28,
    )

    /** Emergencies are shown in the collection once this many stars are earned. */
    const val EMERGENCY_CARD_STARS = 8

    fun classUnlocked(save: SaveData, cls: AircraftClass) = totalStars(save) >= (CLASS_STAR_GATES[cls] ?: 0)

    const val LEADERBOARD_SIZE = 20

    fun endlessUnlocked(save: SaveData, airportId: String) = airportFinished(save, airportId)

    /** Records an endless run; returns the new save and the 1-based rank (or null if not ranked). */
    fun recordEndless(save: SaveData, result: StageResult, dateKey: String): Pair<SaveData, Int?> {
        if (result.score <= 0) return save to null
        val entry = ScoreEntry(result.score, dateKey, result.airportId, save.upgrades.total)
        val list = (save.endless + entry).sortedByDescending { it.score }.take(LEADERBOARD_SIZE)
        val rank = list.indexOfFirst { it === entry }.takeIf { it >= 0 }?.plus(1)
        return save.copy(endless = list) to rank
    }

    /** Records a finished daily run: best score per day and the consecutive-day streak. */
    fun recordDaily(save: SaveData, result: StageResult, dateKey: String, yesterdayKey: String): SaveData {
        val best = maxOf(save.dailyBest[dateKey] ?: 0, result.score)
        val streak = when (save.lastDaily) {
            dateKey -> save.dailyStreak
            yesterdayKey -> save.dailyStreak + 1
            else -> 1
        }
        // Keep the last 60 days of daily bests.
        val days = (save.dailyBest + (dateKey to best)).toSortedMap().entries.toList().takeLast(60).associate { it.key to it.value }
        return save.copy(
            dailyBest = days,
            dailyStreak = streak,
            dailyBestStreak = maxOf(save.dailyBestStreak, streak),
            lastDaily = dateKey,
        )
    }

    fun nextStage(stage: StageDef): StageDef? {
        val list = Campaign.stages(stage.airportId)
        val i = list.indexOfFirst { it.id == stage.id }
        if (i >= 0 && i + 1 < list.size) return list[i + 1]
        return null
    }
}
