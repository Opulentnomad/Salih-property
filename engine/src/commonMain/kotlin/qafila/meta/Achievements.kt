package qafila.meta

import qafila.state.GameState

/** Achievement predicates, evaluated when a season ends. Ids must match AchievementDef ids. */
object Achievements {
    val rules: Map<String, (Profile, GameState) -> Boolean> = mapOf(
        "first_charter" to { _, s -> s.result?.reason?.victory == true },
        "first_trade" to { _, s -> s.counter("profitable_sales") >= 1 },
    )

    fun evaluate(p: Profile, s: GameState): List<String> = rules.filter { (_, f) -> runCatching { f(p, s) }.getOrDefault(false) }.keys.toList()
}
