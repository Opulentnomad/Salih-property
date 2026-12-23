package qafila.tools

import qafila.bot.BotKind
import qafila.bot.makeBot
import qafila.bot.playSeason
import qafila.content.Content
import qafila.model.Difficulty
import qafila.sim.Rival
import qafila.state.EndReason
import qafila.state.GameState
import qafila.state.RunConfig
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.Future
import kotlin.math.roundToInt

/**
 * Balance simulator. Usage:
 *   ./gradlew :engine:runSim --args="runs=2000 out=balance/report.md"
 */
data class RunRecord(
    val bot: BotKind, val difficulty: Difficulty, val caravan: String, val reason: EndReason, val day: Int,
    val netWorth: Int, val score: Int, val rivalWorth: Int, val rivalFinished: Boolean, val encounters: Int,
    val victories: Int, val defeats: Int, val events: Int, val contracts: Int, val legs: Int,
    val goodProfit: Map<String, Double>, val routeUse: Map<Int, Int>, val choices: List<String>, val turns: Int,
    val money: Map<String, Int> = emptyMap(), val tradeProfit: Double = 0.0,
)

object Sim {
    fun record(bot: BotKind, s: GameState) = RunRecord(
        bot, s.config.difficulty, s.config.caravan, s.result!!.reason, s.day, s.result!!.netWorth, s.result!!.score,
        Rival.netWorth(s), s.rival.finished, s.stats.encounters, s.stats.victories, s.stats.defeats, s.stats.events,
        s.stats.contractsDone, s.stats.legs, s.stats.goodProfit.toMap(), s.stats.routeUse.toMap(), s.stats.choices.toList(), s.turn,
        s.counters.filterKeys { it.startsWith("spend_") || it.startsWith("income_") || it == "event_gold" }, s.stats.tradeProfit,
    )

    fun run(runs: Int, threads: Int, difficulties: List<Difficulty>, bots: List<BotKind>, caravans: List<String>, seedBase: Long): List<RunRecord> {
        val pool = Executors.newFixedThreadPool(threads)
        val futures = mutableListOf<Future<RunRecord>>()
        for (i in 0 until runs) {
            val bot = bots[i % bots.size]
            val diff = difficulties[(i / bots.size) % difficulties.size]
            val caravan = caravans[(i / (bots.size * difficulties.size)) % caravans.size]
            val seed = seedBase + i * 104729L
            futures += pool.submit<RunRecord> {
                val s = playSeason(RunConfig(seed, "S$seed", diff, caravan), makeBot(bot, seed))
                record(bot, s)
            }
        }
        val out = futures.map { it.get() }
        pool.shutdown()
        return out
    }

    fun report(records: List<RunRecord>, title: String): String {
        val sb = StringBuilder()
        sb.append("## $title\n\n")
        sb.append("Runs: ${records.size}\n\n")
        sb.append("| Bot | Difficulty | Runs | Win % | Avg days | Avg net worth | Bankrupt | Thirst | Hunger | Season over | Lost | Beat rival % |\n")
        sb.append("|---|---|---|---|---|---|---|---|---|---|---|---|\n")
        for ((key, group) in records.groupBy { it.bot to it.difficulty }.toSortedMap(compareBy({ it.first.ordinal }, { it.second.ordinal }))) {
            val n = group.size.toDouble()
            fun pct(p: (RunRecord) -> Boolean) = "%.1f".format(group.count(p) * 100 / n)
            sb.append("| ${key.first.name.lowercase()} | ${key.second.name.lowercase()} | ${group.size} | ${pct { it.reason.victory }} | ${group.map { it.day }.average().roundToInt()} | ${group.map { it.netWorth }.average().roundToInt()} | ${pct { it.reason == EndReason.BANKRUPT }} | ${pct { it.reason == EndReason.THIRST }} | ${pct { it.reason == EndReason.STARVATION }} | ${pct { it.reason == EndReason.SEASON_OVER }} | ${pct { it.reason == EndReason.CARAVAN_LOST || it.reason == EndReason.ABANDONED }} | ${pct { it.netWorth > it.rivalWorth }} |\n")
        }
        sb.append("\n")
        val byCaravan = records.groupBy { it.caravan }
        sb.append("| Caravan | Runs | Win % (all bots) | Avg net worth |\n|---|---|---|---|\n")
        for ((c, g) in byCaravan) sb.append("| $c | ${g.size} | ${"%.1f".format(g.count { it.reason.victory } * 100.0 / g.size)} | ${g.map { it.netWorth }.average().roundToInt()} |\n")
        sb.append("\n")
        val traders = records.filter { it.bot != BotKind.RANDOM }
        sb.append("Encounters per run: ${"%.2f".format(traders.map { it.encounters }.average())}, victories ${"%.2f".format(traders.map { it.victories }.average())}, defeats ${"%.2f".format(traders.map { it.defeats }.average())}; events per run ${"%.1f".format(traders.map { it.events }.average())}; contracts done ${"%.2f".format(traders.map { it.contracts }.average())}; legs ${"%.1f".format(traders.map { it.legs }.average())}; actions ${"%.0f".format(traders.map { it.turns }.average())}\n\n")
        val keys = traders.flatMap { it.money.keys }.toSortedSet()
        sb.append("Money flow per trader run: trade profit ${traders.map { it.tradeProfit }.average().roundToInt()}; " + keys.joinToString("; ") { k -> "$k ${traders.map { it.money[k] ?: 0 }.average().roundToInt()}" } + "\n\n")
        sb.append("Rival: finished the charter in ${"%.1f".format(records.count { it.rivalFinished } * 100.0 / records.size)}% of runs; avg rival net worth ${records.map { it.rivalWorth }.average().roundToInt()}\n\n")
        // goods profitability
        val gp = mutableMapOf<String, Double>()
        for (r in traders) for ((g, p) in r.goodProfit) gp[g] = (gp[g] ?: 0.0) + p
        val sorted = gp.entries.sortedByDescending { it.value }
        sb.append("Most profitable goods (total trade profit across trader runs): ${sorted.take(8).joinToString { "${it.key} ${(it.value / traders.size).roundToInt()}/run" }}\n\n")
        sb.append("Least profitable goods: ${sorted.takeLast(6).joinToString { "${it.key} ${(it.value / traders.size).roundToInt()}/run" }}\n\n")
        // event choices
        val choiceCounts = traders.flatMap { it.choices }.groupingBy { it.substringBeforeLast(":") }.eachCount()
        val eventsSeen = traders.flatMap { it.choices }.map { it.substringBefore(":") }.toSet()
        val failRate = traders.flatMap { it.choices }.let { all -> if (all.isEmpty()) 0.0 else all.count { it.endsWith(":f") } * 100.0 / all.size }
        sb.append("Event choices recorded: ${choiceCounts.values.sum()} across ${eventsSeen.size}/${Content.db.events.size} distinct events; skill-check failure share ${"%.1f".format(failRate)}%\n\n")
        return sb.toString()
    }
}

fun main(args: Array<String>) {
    val opts = args.associate { a -> a.substringBefore("=") to a.substringAfter("=", "") }
    val runs = opts["runs"]?.toInt() ?: 500
    val threads = opts["threads"]?.toInt() ?: Runtime.getRuntime().availableProcessors()
    val out = opts["out"]
    val seed = opts["seed"]?.toLong() ?: 1L
    val bots = opts["bots"]?.split(",")?.map { BotKind.valueOf(it.uppercase()) } ?: BotKind.entries
    val diffs = opts["diff"]?.split(",")?.map { Difficulty.valueOf(it.uppercase()) } ?: Difficulty.entries
    val caravans = opts["caravans"]?.split(",") ?: Content.db.caravans.map { it.id }
    val t0 = System.currentTimeMillis()
    val recs = Sim.run(runs, threads, diffs, bots, caravans, seed)
    val dt = (System.currentTimeMillis() - t0) / 1000.0
    val text = Sim.report(recs, opts["title"] ?: "Simulation ($runs runs, ${"%.1f".format(dt)} s)")
    println(text)
    if (out != null) { File(out).parentFile?.mkdirs(); File(out).writeText(text) }
}
