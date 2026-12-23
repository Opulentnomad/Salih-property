package qafila.meta

import qafila.content.Content
import qafila.model.Difficulty
import qafila.state.GameState

/** Achievement predicates, evaluated when a season ends. Ids must match AchievementDef ids. */
object Achievements {
    private fun won(s: GameState) = s.result?.reason?.victory == true
    private fun rep(s: GameState, f: String) = s.reputation[f] ?: 0

    val rules: Map<String, (Profile, GameState) -> Boolean> = mapOf(
        "first_charter" to { _, s -> won(s) },
        "first_trade" to { _, s -> s.counter("profitable_sales") >= 1 },
        "win_normal" to { _, s -> won(s) && s.config.difficulty >= Difficulty.NORMAL },
        "win_hard" to { _, s -> won(s) && s.config.difficulty == Difficulty.HARD },
        "beat_rival" to { _, s -> won(s) && !s.grand.rivalFirst && s.result?.beatRival == true },
        "peacemaker" to { _, s -> won(s) && s.stats.victories == 0 && s.stats.negotiated + s.stats.bribed + s.stats.fled >= 3 },
        "silver_tongue" to { _, s -> s.stats.negotiated >= 5 },
        "road_warden" to { _, s -> s.stats.victories >= 5 },
        "swift_season" to { _, s -> won(s) && s.day < 100 },
        "last_minute" to { _, s -> won(s) && s.seasonDays - s.day <= 5 },
        "fortune_5000" to { _, s -> (s.result?.netWorth ?: 0) >= 5000 },
        "fortune_10000" to { _, s -> (s.result?.netWorth ?: 0) >= 10000 },
        "pearl_baron" to { _, s -> s.counter("pearl_sales") >= 1500 },
        "incense_road" to { _, s -> (s.stats.goodProfit["frankincense"] ?: 0.0) >= 800 },
        "coffee_lord" to { _, s -> (s.stats.goodProfit["coffee"] ?: 0.0) >= 600 },
        "shadow_trader" to { _, s -> s.stats.smuggled >= 20 },
        "honest_ledger" to { _, s -> won(s) && s.stats.smuggled == 0 && s.stats.confiscations == 0 },
        "contractor" to { _, s -> s.stats.contractsDone >= 8 },
        "well_connected" to { _, s -> s.flags.count { it.startsWith("cfac:") } >= 4 },
        "explorer" to { _, s -> s.stats.visited.size >= 30 },
        "ruin_seeker" to { _, s -> s.counter("ruins_explored") >= 3 },
        "camel_lord" to { _, s -> maxOf(s.counter("max_camels"), s.caravan.camels.size) >= 10 },
        "full_house" to { _, s -> maxOf(s.counter("max_crew"), s.caravan.crew.size) >= 8 },
        "beloved" to { _, s -> s.reputation.values.any { it >= 50 } },
        "friend_of_all" to { _, s -> s.reputation.values.count { it >= 20 } >= 6 },
        "wolf_truce" to { _, s -> rep(s, "wolves") >= 20 },
        "warden_friend" to { _, s -> rep(s, "road_wardens") >= 50 },
        "story_keeper" to { _, s -> s.counter("stories_completed") >= 3 },
        "no_thirst" to { _, s -> won(s) && s.stats.thirstDays == 0 },
        "storm_rider" to { _, s -> s.counter("storm_days") >= 5 },
        "event_100" to { p, s -> (p.eventsSeen + s.seenEvents).size >= 100 },
        "event_200" to { p, s -> (p.eventsSeen + s.seenEvents).size >= 200 },
        "many_caravans" to { p, s -> (p.history.filter { it.victory }.map { it.caravan } + (if (won(s)) listOf(s.config.caravan) else emptyList())).toSet().size >= 4 },
        "daily_regular" to { p, s -> p.history.count { it.daily != null } + (if (s.config.daily) 1 else 0) >= 5 },
        "hard_conditions" to { _, s -> won(s) && s.config.difficulty == Difficulty.HARD && s.config.modifiers.size >= 2 },
        "conditions_3" to { _, s -> won(s) && s.config.modifiers.size >= 3 },
        "master_merchant" to { _, s -> s.stats.tradeProfit >= 3000 },
        "seasons_10" to { p, _ -> p.lifetime.runs + 1 >= 10 },
        "debt_free" to { _, s -> s.counter("loan_repaid") >= 1 },
        "bargain_hunter" to { _, s -> s.counter("bargains") >= 10 },
    )

    fun evaluate(p: Profile, s: GameState): List<String> =
        Content.db.achievements.map { it.id }.filter { id -> rules[id]?.let { f -> runCatching { f(p, s) }.getOrDefault(false) } == true }
}
