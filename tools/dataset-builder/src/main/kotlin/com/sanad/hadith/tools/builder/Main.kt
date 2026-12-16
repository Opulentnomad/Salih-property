package com.sanad.hadith.tools.builder

import java.io.File
import kotlin.system.exitProcess

private const val USAGE = """SANAD dataset builder
Usage:
  ./gradlew :tools:dataset-builder:run --args="--input <source-package-dir> --output <content.db>"
Options:
  --allow-fixture   allow dataset ids starting with "fixture-" (tests only; never ship the result)
Exit codes: 0 = database written, 1 = validation failed (no database written), 2 = usage error"""

fun main(args: Array<String>) {
    var input: String? = null
    var output: String? = null
    var allowFixture = false
    var i = 0
    while (i < args.size) {
        when (args[i]) {
            "--input" -> input = args.getOrNull(++i)
            "--output" -> output = args.getOrNull(++i)
            "--allow-fixture" -> allowFixture = true
            "-h", "--help" -> { println(USAGE); return }
            else -> { System.err.println("Unknown argument: ${args[i]}\n\n$USAGE"); exitProcess(2) }
        }
        i++
    }
    if (input == null || output == null) { System.err.println(USAGE); exitProcess(2) }
    val out = File(output)
    val result = DatasetBuilder().build(File(input), out, allowFixture)
    result.report.writeTo(out)
    println(result.report.toMarkdown())
    println("Report: ${out.path}.import-report.md / .json")
    exitProcess(if (result.outputSha256 != null) 0 else 1)
}
