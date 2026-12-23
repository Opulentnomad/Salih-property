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
        return save.copy(stages = save.stages + (result.stageId to rec)) to newStars
    }

    fun nextStage(stage: StageDef): StageDef? {
        val list = Campaign.stages(stage.airportId)
        val i = list.indexOfFirst { it.id == stage.id }
        if (i >= 0 && i + 1 < list.size) return list[i + 1]
        return null
    }
}
