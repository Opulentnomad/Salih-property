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
    val grandFrac: Double = 0.0, val feePaid: Boolean = false, val grandValue: Int = 0, val worthAt100: Int = 0,
)

object Sim {
    var dumpDeaths = 0
    private var dumped = 0
    fun record(bot: BotKind, s: GameState) = RunRecord(
        bot, s.config.difficulty, s.config.caravan, s.result!!.reason, s.day, s.result!!.netWorth, s.result!!.score,
        Rival.netWorth(s), s.rival.finished, s.stats.encounters, s.stats.victories, s.stats.defeats, s.stats.events,
        s.stats.contractsDone, s.stats.legs, s.stats.goodProfit.toMap(), s.stats.routeUse.toMap(), s.stats.choices.toList(), s.turn,
        s.counters.filterKeys { it.startsWith("spend_") || it.startsWith("income_") || it == "event_gold" || it.startsWith("legs_") }, s.stats.tradeProfit,
        s.grand.goods.entries.sumOf { (g, q) -> minOf(q, s.grand.delivered[g] ?: 0) }.toDouble() / s.grand.goods.values.sum().coerceAtLeast(1),
        s.grand.feePaid,
        (s.grand.goods.entries.sumOf { (g, q) -> q * (Content.db.goodById[g]?.basePrice ?: 0.0) } + s.grand.fee).toInt(),
        s.counter("worth_d100"),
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
                if (dumpDeaths > 0 && bot != BotKind.RANDOM && (s.result!!.reason == EndReason.THIRST || s.result!!.reason == EndReason.STARVATION)) {
                    synchronized(this) {
                        if (dumped < dumpDeaths) {
                            dumped++
                            println("---- ${s.result!!.reason} seed=$seed bot=$bot caravan=$caravan day=${s.day} gold=${s.caravan.gold} camels=${s.caravan.camels.size} crew=${s.caravan.crew.size} maxWater=${qafila.sim.Calc.maxWater(s).toInt()}")
                            for (e in s.log.takeLast(12)) println("   d${e.day} ${e.text.en}")
                        }
                    }
                }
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
            sb.append("| ${key.first.name.lowercase()} | ${key.second.name.lowercase()} | ${group.size} | ${pct { it.reason.victory }} | ${group.map { it.day }.average().roundToInt()} | ${group.map { it.netWorth }.average().roundToInt()} | ${pct { it.reason == EndReason.BANKRUPT }} | ${pct { it.reason == EndReason.THIRST }} | ${pct { it.reason == EndReason.STARVATION }} | ${pct { it.reason == EndReason.SEASON_OVER }} | ${pct { it.reason == EndReason.CARAVAN_LOST || it.reason == EndReason.ABANDONED || it.reason == EndReason.FELL_IN_BATTLE }} | ${pct { it.netWorth > it.rivalWorth }} |\n")
        }
        sb.append("\n")
        val byCaravan = records.groupBy { it.caravan }
        sb.append("| Caravan | Runs | Win % (all bots) | Avg net worth |\n|---|---|---|---|\n")
        for ((c, g) in byCaravan) sb.append("| $c | ${g.size} | ${"%.1f".format(g.count { it.reason.victory } * 100.0 / g.size)} | ${g.map { it.netWorth }.average().roundToInt()} |\n")
        sb.append("\n")
        val traders = records.filter { it.bot != BotKind.RANDOM }
        sb.append("Encounters per run: ${"%.2f".format(traders.map { it.encounters }.average())}, victories ${"%.2f".format(traders.map { it.victories }.average())}, defeats ${"%.2f".format(traders.map { it.defeats }.average())}; events per run ${"%.1f".format(traders.map { it.events }.average())}; contracts done ${"%.2f".format(traders.map { it.contracts }.average())}; legs ${"%.1f".format(traders.map { it.legs }.average())}; actions ${"%.0f".format(traders.map { it.turns }.average())}\n\n")
        val seasonOver = traders.filter { it.reason == EndReason.SEASON_OVER }
        for (d in qafila.model.Difficulty.entries) {
            val so = seasonOver.filter { it.difficulty == d }
            if (so.isNotEmpty()) sb.append("  ${d.name.lowercase()}: ${so.size} season-over losses, grand goods ${"%.0f".format(so.map { it.grandFrac }.average() * 100)}%, net worth ${so.map { it.netWorth }.average().roundToInt()} vs cost ${so.map { it.grandValue }.average().roundToInt()}\n")
        }
        if (seasonOver.isNotEmpty()) sb.append("Season-over losses (${seasonOver.size}): avg grand goods delivered ${"%.0f".format(seasonOver.map { it.grandFrac }.average() * 100)}%, fee paid ${"%.0f".format(seasonOver.count { it.feePaid } * 100.0 / seasonOver.size)}%, avg net worth ${seasonOver.map { it.netWorth }.average().roundToInt()} vs grand cost ${seasonOver.map { it.grandValue }.average().roundToInt()}\n\n")
        val keys = traders.flatMap { it.money.keys }.filter { !it.startsWith("legs_") }.toSortedSet()
        val legKeys = traders.flatMap { it.money.keys }.filter { it.startsWith("legs_") }.toSortedSet()
        sb.append("Legs by terrain per trader run: " + legKeys.joinToString(" · ") { k -> "${k.removePrefix("legs_").lowercase()} ${"%.1f".format(traders.map { it.money[k] ?: 0 }.average())}" } + "\n\n")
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
        val byEvent = traders.flatMap { it.choices }.groupBy { it.substringBefore(":") }
        sb.append("Most frequent events and how bots chose (choice index: share, failed checks in brackets):\n\n")
        for ((ev, list) in byEvent.entries.sortedByDescending { it.value.size }.take(10)) {
            val dist = list.groupBy { it.split(":")[1] }.toSortedMap().entries.joinToString(" · ") { (idx, l) ->
                "#$idx ${"%.0f".format(l.size * 100.0 / list.size)}%" + (l.count { it.endsWith(":f") }.takeIf { it > 0 }?.let { " [${"%.0f".format(it * 100.0 / l.size)}% fail]" } ?: "")
            }
            sb.append("- `$ev` (${list.size}): $dist\n")
        }
        sb.append("\n")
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
    Sim.dumpDeaths = opts["deaths"]?.toInt() ?: 0
    val t0 = System.currentTimeMillis()
    val recs = Sim.run(runs, threads, diffs, bots, caravans, seed)
    val dt = (System.currentTimeMillis() - t0) / 1000.0
    val text = Sim.report(recs, opts["title"] ?: "Simulation ($runs runs, ${"%.1f".format(dt)} s)")
    println(text)
    if (out != null) { File(out).parentFile?.mkdirs(); File(out).writeText(text) }
}
