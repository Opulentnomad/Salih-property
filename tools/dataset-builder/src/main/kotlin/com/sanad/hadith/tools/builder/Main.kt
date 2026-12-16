package com.sanad.hadith.tools.builder

import com.sanad.hadith.domain.dataset.DatasetRejected
import java.io.File
import kotlin.system.exitProcess

private const val USAGE = """SANAD dataset builder
Usage (run in the project folder):
  1) Build a database from a source package:
     ./gradlew :tools:dataset-builder:run --args="--input <source-package-dir> --output <content.db>"
  2) Create a signing key pair (once; keep the private key OFFLINE and never commit it):
     ./gradlew :tools:dataset-builder:run --args="keygen --private <file.private-key> --public <file.public-key>"
  3) Sign a built database into a package for the app:
     ./gradlew :tools:dataset-builder:run --args="pack --db <content.db> --private-key <file.private-key> --output <name.sanad>"
  4) Convert one OpenITI text into a source package (see docs/DATA_IMPORT_GUIDE.md §7):
     ./gradlew :tools:dataset-builder:run --args="convert-openiti --text <openiti-file> --config <config.json> --output <new-folder>"
  5) Check a package with a public key:
     ./gradlew :tools:dataset-builder:run --args="verify-package --package <name.sanad> --public-key <file.public-key>"
Options:
  --allow-fixture   allow dataset ids starting with "fixture-" (tests only; never ship the result)
Exit codes: 0 = success, 1 = refused or failed (nothing written), 2 = usage error"""

fun main(args: Array<String>) {
    val opts = mutableMapOf<String, String>()
    var allowFixture = false
    val command = args.firstOrNull()?.takeIf { !it.startsWith("-") }
    var i = if (command != null) 1 else 0
    while (i < args.size) {
        when (val a = args[i]) {
            "--allow-fixture" -> allowFixture = true
            "-h", "--help" -> { println(USAGE); return }
            else -> if (a.startsWith("--") && i + 1 < args.size) opts[a.removePrefix("--")] = args[++i] else usage("Unknown argument: $a")
        }
        i++
    }
    fun need(k: String) = opts[k] ?: usage("--$k is required")
    try {
        when (command) {
            null -> build(File(need("input")), File(need("output")), allowFixture)
            "keygen" -> {
                val k = Packaging.keygen(File(need("private")), File(need("public")))
                println("Key pair created. Key id: ${k.keyId}")
                println("Public key (add it to the app, see docs/DATASET_PACKAGE.md): ${k.publicKeyHex}")
                println("Keep the private key file OFFLINE. Never commit it, never send it.")
            }
            "pack" -> {
                val m = Packaging.pack(File(need("db")), File(need("private-key")), File(need("output")), allowFixture)
                println("Package written: ${need("output")}")
                println("Dataset ${m.datasetId} ${m.datasetVersion}, ${m.recordCount} records, content SHA-256 ${m.contentSha256}, signed by key ${m.keyId}")
            }
            "verify-package" -> {
                val m = Packaging.verify(File(need("package")), File(need("public-key")))
                println("OK: signature and content checksum verified. Dataset ${m.datasetId} ${m.datasetVersion}, key ${m.keyId}")
            }
            "convert-openiti" -> {
                val config = com.sanad.hadith.tools.builder.openiti.OpenItiConverter.readConfig(File(need("config")))
                val r = com.sanad.hadith.tools.builder.openiti.OpenItiConverter.convert(File(need("text")), config, File(need("output")))
                println("Source package written: ${need("output")} (${r.records.size} records). Read conversion-report.md, then build it with --input.")
            }
            else -> usage("Unknown command: $command")
        }
    } catch (e: BuildFailure) {
        System.err.println("Refused: ${e.message}"); exitProcess(1)
    } catch (e: DatasetRejected) {
        System.err.println("Rejected at ${e.step}: ${e.detail}"); exitProcess(1)
    }
}

private fun build(input: File, out: File, allowFixture: Boolean) {
    val result = DatasetBuilder().build(input, out, allowFixture)
    result.report.writeTo(out)
    println(result.report.toMarkdown())
    println("Report: ${out.path}.import-report.md / .json")
    exitProcess(if (result.outputSha256 != null) 0 else 1)
}

private fun usage(msg: String): Nothing {
    System.err.println("$msg\n\n$USAGE"); exitProcess(2)
}
