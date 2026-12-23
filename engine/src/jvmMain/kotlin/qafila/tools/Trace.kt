package qafila.tools

import qafila.bot.BotKind
import qafila.bot.makeBot
import qafila.content.Content
import qafila.model.Difficulty
import qafila.sim.*
import qafila.state.*

/** Prints a single bot run action by action (debugging aid). */
fun main(args: Array<String>) {
    val seed = args.getOrNull(0)?.toLong() ?: 1L
    val kind = BotKind.valueOf((args.getOrNull(1) ?: "greedy").uppercase())
    val diff = Difficulty.valueOf((args.getOrNull(3) ?: "normal").uppercase())
    val s = NewRun.create(RunConfig(seed, "S$seed", diff, args.getOrNull(2) ?: "peddler"))
    val bot = makeBot(kind, seed)
    var n = 0
    println("start node=${s.caravan.node} gm=${s.grand.target} grand=${s.grand.goods} fee=${s.grand.fee}")
    while (s.phase != Phase.ENDED && n < 4000) {
        val a = bot.decide(s)
        val grandHave = s.grand.goods.entries.joinToString(",") { (g, q) -> "${g.take(4)}${s.grand.delivered[g] ?: 0}+${s.caravan.cargo[g]?.qty ?: 0}/$q" }
        val before = "d${s.day} ${s.phase} node=${s.caravan.node}(${s.node.kind}) nw=${Calc.netWorth(s)} [$grandHave] g=${s.caravan.gold} w=${"%.0f".format(s.caravan.water)}/${"%.0f".format(Calc.maxWater(s))} f=${"%.0f".format(s.caravan.food)} load=${"%.2f".format(Calc.loadRatio(s))} camels=${s.caravan.camels.size} crew=${s.caravan.crew.size}"
        val r = Engine.apply(s, a)
        println("$before -> $a ${if (r.ok) "" else "FAIL " + r.message?.en}")
        if (!r.ok) break
        n++
    }
    println("END ${s.result?.reason} day=${s.day} nw=${s.result?.netWorth}")
}
