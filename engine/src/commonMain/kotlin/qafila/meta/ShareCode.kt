package qafila.meta

import qafila.content.Content
import qafila.core.Rng
import qafila.model.Difficulty
import qafila.sim.Regions
import qafila.state.RunConfig

/**
 * Shareable season codes:
 * `QF2-<seed base36>-<caravan>-<difficulty>-<conditions hex>-<region>-<map size>-<legacy rank>-<perks hex>`.
 * The numeric seed is carried exactly (seed text may contain characters a code cannot), so pasting a code
 * reproduces the same season (map, markets, events, grand contract) on any device, with base content.
 * Older `QF1-<SEED>-<caravan>-<difficulty>-<conditions>` codes still decode (peninsula, medium map).
 */
object ShareCode {
    data class Parsed(
        val seed: Long, val seedText: String, val caravan: String, val difficulty: Difficulty, val modifiers: List<String>,
        val region: String = "peninsula", val nodeTarget: Int = 50, val legacyRank: Int = 0, val legacies: List<String> = emptyList(),
    ) {
        fun toConfig(): RunConfig = RunConfig(seed, seedText, difficulty, caravan, modifiers, nodeTarget = nodeTarget, region = region,
            legacyRank = legacyRank, legacies = legacies)
    }

    fun encode(cfg: RunConfig): String {
        val db = Content.db
        val ci = db.caravans.indexOfFirst { it.id == cfg.caravan }.coerceAtLeast(0)
        var mask = 0
        for (m in cfg.modifiers) { val i = db.modifiers.indexOfFirst { it.id == m }; if (i >= 0) mask = mask or (1 shl i) }
        val ri = Regions.all.indexOfFirst { it.id == cfg.region }.coerceAtLeast(0)
        var perks = 0
        if (cfg.legacyRank > 0) for (p in cfg.legacies) { val i = Legacy.perks.indexOfFirst { it.id == p }; if (i >= 0) perks = perks or (1 shl i) }
        val seed = cfg.seed.toULong().toString(36).uppercase()
        return "QF2-$seed-$ci-${cfg.difficulty.ordinal}-${hex(mask)}-$ri-${cfg.nodeTarget}-${cfg.legacyRank}-${hex(perks)}"
    }

    private fun hex(v: Int) = v.toString(16).uppercase()

    fun decode(code: String): Parsed? {
        val parts = code.trim().uppercase().split("-")
        val db = Content.db
        fun caravan(s: String) = s.toIntOrNull()?.let { db.caravans.getOrNull(it)?.id }
        fun diff(s: String) = s.toIntOrNull()?.let { Difficulty.entries.getOrNull(it) }
        fun mods(s: String) = s.toIntOrNull(16)?.let { mask -> db.modifiers.filterIndexed { i, _ -> mask and (1 shl i) != 0 }.map { it.id } }
        return when {
            parts.size == 9 && parts[0] == "QF2" -> {
                val seed = parts[1].lowercase().toULongOrNull(36)?.toLong() ?: return null
                val perkMask = parts[8].toIntOrNull(16) ?: return null
                val rank = parts[7].toIntOrNull()?.takeIf { it in 0..Legacy.MAX_RANK } ?: return null
                Parsed(
                    seed, "#${parts[1]}", caravan(parts[2]) ?: return null, diff(parts[3]) ?: return null, mods(parts[4]) ?: return null,
                    Regions.all.getOrNull(parts[5].toIntOrNull() ?: return null)?.id ?: return null,
                    parts[6].toIntOrNull()?.takeIf { it in 40..60 } ?: return null,
                    rank, Legacy.perks.filterIndexed { i, _ -> perkMask and (1 shl i) != 0 }.map { it.id },
                )
            }
            parts.size == 5 && parts[0] == "QF1" -> {
                val text = parts[1].ifBlank { return null }
                Parsed(Rng.hashString(text), text, caravan(parts[2]) ?: return null, diff(parts[3]) ?: return null, mods(parts[4]) ?: return null)
            }
            else -> null
        }
    }
}
