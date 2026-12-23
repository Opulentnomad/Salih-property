package qafila.tools

fun main(args: Array<String>) {
    (if (args.firstOrNull() == "initial") CrossCheck.initial() else CrossCheck.run()).forEach { println(it) }
}
