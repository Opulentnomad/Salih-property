package qafila.tools

import qafila.mods.ModLoader
import java.io.File
import kotlin.system.exitProcess

/** CLI: ./gradlew :engine:validateMod --args="path/to/pack.json" */
fun main(args: Array<String>) {
    if (args.isEmpty()) { println("usage: validateMod <pack.json> [...]"); exitProcess(2) }
    var bad = 0
    for (path in args) {
        val f = File(path)
        val r = ModLoader.parse(f.readText())
        if (r.ok) println("OK   $path — ${r.pack!!.name}: ${r.pack.goods.size} goods, ${r.pack.events.size} events, ${r.pack.items.size} items, ${r.pack.enemies.size} enemies, ${r.pack.crew.size} crew")
        else { bad++; println("FAIL $path"); r.errors.forEach { println("  - $it") } }
    }
    exitProcess(if (bad == 0) 0 else 1)
}
