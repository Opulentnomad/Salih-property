package qafila.meta

import qafila.content.Content
import qafila.model.Difficulty

/**
 * Shareable season codes: `QF1-<SEED>-<caravan>-<difficulty>-<conditions hex>`.
 * Pasting a code into the seed field reproduces the exact same season (map, markets, events) offline.
 */
object ShareCode {
    data class Parsed(val seed: String, val caravan: String, val difficulty: Difficulty, val modifiers: List<String>)

    fun encode(seed: String, caravan: String, difficulty: Difficulty, modifiers: List<String>): String {
        val db = Content.db
        val ci = db.caravans.indexOfFirst { it.id == caravan }.coerceAtLeast(0)
        var mask = 0
        for (m in modifiers) { val i = db.modifiers.indexOfFirst { it.id == m }; if (i >= 0) mask = mask or (1 shl i) }
        return "QF1-${seed.uppercase().filter { it.isLetterOrDigit() }}-$ci-${difficulty.ordinal}-${mask.toString(16).uppercase()}"
    }

    fun decode(code: String): Parsed? {
        val parts = code.trim().uppercase().split("-")
        if (parts.size != 5 || parts[0] != "QF1") return null
        val db = Content.db
        val seed = parts[1].ifBlank { return null }
        val caravan = parts[2].toIntOrNull()?.let { db.caravans.getOrNull(it)?.id } ?: return null
        val diff = parts[3].toIntOrNull()?.let { Difficulty.entries.getOrNull(it) } ?: return null
        val mask = parts[4].toIntOrNull(16) ?: return null
        val mods = db.modifiers.filterIndexed { i, _ -> mask and (1 shl i) != 0 }.map { it.id }
        return Parsed(seed, caravan, diff, mods)
    }
}
