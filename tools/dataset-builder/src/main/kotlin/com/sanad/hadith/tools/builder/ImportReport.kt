package com.sanad.hadith.tools.builder

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.time.Instant

/** Collects everything that happened in one build run, and writes it as JSON and Markdown. */
class ImportReport(val builderVersion: String, val normalizerVersion: Int, val createdAt: Long) {
    var status = "RUNNING"
    var manifest: Manifest? = null
    var sourcePackageSha256: String? = null
    var outputSha256: String? = null
    var counts: Map<String, Int> = emptyMap()
    val errors = mutableListOf<String>()
    val warnings = mutableListOf<String>()
    var duplicates = 0; private set
    var missingRefs = 0; private set

    fun error(msg: String) { if (errors.size < MAX_MESSAGES) errors += msg else if (errors.size == MAX_MESSAGES) errors += "… more errors not shown" }
    fun duplicate(msg: String) { duplicates++; error(msg) }
    fun missingRef(msg: String) { missingRefs++; error(msg) }
    fun warn(msg: String) { if (warnings.size < MAX_MESSAGES) warnings += msg }

    fun warningsJson(): String = JsonArray(warnings.map(::JsonPrimitive)).toString()

    /** Deterministic summary (no timestamps or output hash) stored inside the database. */
    fun summaryJson(): String = JsonObject(
        mapOf(
            "builder_version" to JsonPrimitive(builderVersion),
            "normalizer_version" to JsonPrimitive(normalizerVersion),
            "source_package_sha256" to str(sourcePackageSha256),
            "counts" to JsonObject(counts.mapValues { JsonPrimitive(it.value) }),
            "warnings" to JsonArray(warnings.map(::JsonPrimitive)),
        ),
    ).toString()

    fun toJson(): String {
        val m = manifest
        return JsonObject(
            mapOf(
                "status" to JsonPrimitive(status),
                "created_at" to JsonPrimitive(Instant.ofEpochMilli(createdAt).toString()),
                "builder_version" to JsonPrimitive(builderVersion),
                "normalizer_version" to JsonPrimitive(normalizerVersion),
                "dataset_id" to str(m?.datasetId),
                "dataset_version" to str(m?.datasetVersion),
                "source_name" to str(m?.sourceName),
                "source_reference" to str(m?.sourceReference),
                "license" to str(m?.license),
                "license_evidence" to str(m?.licenseEvidence),
                "source_package_sha256" to str(sourcePackageSha256),
                "output_sha256" to str(outputSha256),
                "counts" to JsonObject(counts.mapValues { JsonPrimitive(it.value) }),
                "duplicates" to JsonPrimitive(duplicates),
                "missing_references" to JsonPrimitive(missingRefs),
                "errors" to JsonArray(errors.map(::JsonPrimitive)),
                "warnings" to JsonArray(warnings.map(::JsonPrimitive)),
            ),
        ).toString()
    }

    fun toMarkdown(): String = buildString {
        val m = manifest
        appendLine("# SANAD dataset import report")
        appendLine()
        appendLine("| Field | Value |")
        appendLine("|---|---|")
        appendLine("| Status | **$status** |")
        appendLine("| Created | ${Instant.ofEpochMilli(createdAt)} |")
        appendLine("| Builder / normalizer | $builderVersion / v$normalizerVersion |")
        appendLine("| Dataset | ${m?.datasetId ?: "—"} ${m?.datasetVersion ?: ""} |")
        appendLine("| Source | ${m?.sourceName ?: "—"} (${m?.sourceReference ?: "—"}) |")
        appendLine("| License | ${m?.license ?: "—"} — evidence: ${m?.licenseEvidence ?: "—"} |")
        appendLine("| Source package SHA-256 | `${sourcePackageSha256 ?: "—"}` |")
        appendLine("| Output database SHA-256 | `${outputSha256 ?: "— (no database written)"}` |")
        appendLine()
        if (counts.isNotEmpty()) {
            appendLine("## Records")
            counts.forEach { (k, v) -> appendLine("- $k: $v") }
            appendLine()
        }
        appendLine("## Errors (${errors.size}) — duplicates: $duplicates, missing references: $missingRefs")
        if (errors.isEmpty()) appendLine("None.") else errors.forEach { appendLine("- $it") }
        appendLine()
        appendLine("## Warnings (${warnings.size})")
        if (warnings.isEmpty()) appendLine("None.") else warnings.forEach { appendLine("- $it") }
        appendLine()
        appendLine("> A matching SHA-256 proves a file is unchanged. It does not prove where the data came from;")
        appendLine("> provenance and licensing are documented in docs/DATA_SOURCES_AND_LICENSES.md.")
    }

    fun writeTo(output: File) {
        output.absoluteFile.parentFile?.mkdirs()
        File(output.path + ".import-report.json").writeText(toJson() + "\n")
        File(output.path + ".import-report.md").writeText(toMarkdown())
    }

    private fun str(v: String?) = v?.let(::JsonPrimitive) ?: JsonNull

    companion object { const val MAX_MESSAGES = 200 }
}
