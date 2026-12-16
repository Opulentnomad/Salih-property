package com.sanad.hadith.tools.builder

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset

/** Describes a source package (see docs/DATA_IMPORT_GUIDE.md). */
data class Manifest(
    val datasetId: String,
    val datasetVersion: String,
    val sourceName: String,
    val sourceReference: String,
    val sourceVersion: String?,
    val retrievedAt: Long,
    val license: String,
    val licenseEvidence: String,
    val expectedRecordCount: Int?,
    /** logical table name → (file relative to the package, expected SHA-256 of that file). */
    val files: Map<String, Pair<String, String>>,
) {
    companion object {
        const val FORMAT = "sanad-source/1"
        val REQUIRED_FILES = setOf("collections", "hadiths")
        val OPTIONAL_FILES = setOf("chapters", "references", "narrators", "hadith_narrators", "gradings")
        private val ID = Regex("[a-z0-9][a-z0-9._-]{1,63}")

        fun read(dir: File): Manifest {
            val f = File(dir, "manifest.json")
            if (!f.isFile) throw BuildFailure("manifest.json not found in ${dir.path}")
            val obj = try {
                Json.parseToJsonElement(SourceFiles.decodeUtf8Strict(f.readBytes(), "manifest.json")).jsonObject
            } catch (e: BuildFailure) { throw e } catch (e: Exception) { throw BuildFailure("manifest.json: invalid JSON object") }

            fun opt(k: String): String? = when (val v = obj[k]) {
                null, is JsonNull -> null
                is JsonPrimitive -> v.content.trim().ifEmpty { null }
                else -> throw BuildFailure("manifest.json: '$k' must be a string")
            }
            fun req(k: String): String = opt(k) ?: throw BuildFailure("manifest.json: required field '$k' is missing or empty")

            if (opt("format") != FORMAT) throw BuildFailure("manifest.json: 'format' must be \"$FORMAT\"")
            val id = req("dataset_id")
            if (!ID.matches(id)) throw BuildFailure("manifest.json: dataset_id '$id' must match ${ID.pattern}")
            // Licensing metadata is mandatory: nothing is imported without it.
            val license = req("license")
            val evidence = req("license_evidence")
            val retrieved = try { LocalDate.parse(req("retrieved_at")) } catch (e: Exception) {
                throw BuildFailure("manifest.json: 'retrieved_at' must be an ISO date (YYYY-MM-DD)")
            }
            val expected = opt("expected_record_count")?.let {
                it.toIntOrNull()?.takeIf { n -> n >= 0 } ?: throw BuildFailure("manifest.json: expected_record_count must be a non-negative integer")
            }
            val filesObj = obj["files"] as? JsonObject ?: throw BuildFailure("manifest.json: 'files' object is required")
            val files = filesObj.mapValues { (name, v) ->
                if (name !in REQUIRED_FILES + OPTIONAL_FILES) throw BuildFailure("manifest.json: unknown file entry '$name'")
                val o = v as? JsonObject ?: throw BuildFailure("manifest.json: files.$name must be an object")
                val path = (o["path"] as? JsonPrimitive)?.content ?: throw BuildFailure("manifest.json: files.$name.path is required")
                val sha = (o["sha256"] as? JsonPrimitive)?.content?.lowercase() ?: throw BuildFailure("manifest.json: files.$name.sha256 is required")
                if (!Regex("[0-9a-f]{64}").matches(sha)) throw BuildFailure("manifest.json: files.$name.sha256 is not a SHA-256 hex value")
                if (path.contains("..") || File(path).isAbsolute) throw BuildFailure("manifest.json: files.$name.path must stay inside the package")
                path to sha
            }
            (REQUIRED_FILES - files.keys).firstOrNull()?.let { throw BuildFailure("manifest.json: required file entry '$it' is missing") }
            return Manifest(
                datasetId = id, datasetVersion = req("dataset_version"), sourceName = req("source_name"),
                sourceReference = req("source_reference"), sourceVersion = opt("source_version"),
                retrievedAt = retrieved.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
                license = license, licenseEvidence = evidence, expectedRecordCount = expected, files = files,
            )
        }
    }
}
