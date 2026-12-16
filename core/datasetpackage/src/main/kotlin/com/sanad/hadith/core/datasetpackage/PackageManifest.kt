package com.sanad.hadith.core.datasetpackage

import com.sanad.hadith.domain.dataset.DatasetCheckStep
import com.sanad.hadith.domain.dataset.DatasetRejected
import com.sanad.hadith.domain.dataset.PackageInfo
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/**
 * package.json: the signed description of a dataset package (format "sanad-dataset/1").
 * The signature covers the exact bytes of this file, so every value here is protected by it,
 * including the expected size and SHA-256 of content.db.
 */
data class PackageManifest(
    val datasetId: String,
    val datasetVersion: String,
    val sourceName: String,
    val license: String,
    val recordCount: Int,
    val contentSize: Long,
    val contentSha256: String,
    val schemaVersion: Int,
    val schemaIdentityHash: String,
    val normalizerVersion: Int,
    val builderVersion: String,
    val createdAt: String,
    val keyId: String,
) {
    fun toJsonBytes(): ByteArray {
        val o = buildJsonObject {
            put("format", FORMAT)
            put("dataset_id", datasetId)
            put("dataset_version", datasetVersion)
            put("source_name", sourceName)
            put("license", license)
            put("record_count", recordCount)
            put("content_file", PackageFormat.CONTENT_ENTRY)
            put("content_size", contentSize)
            put("content_sha256", contentSha256)
            put("schema_version", schemaVersion)
            put("schema_identity_hash", schemaIdentityHash)
            put("normalizer_version", normalizerVersion)
            put("builder_version", builderVersion)
            put("created_at", createdAt)
            put("key_id", keyId)
        }
        return Json { prettyPrint = true; prettyPrintIndent = "  " }.encodeToString(JsonObject.serializer(), o).toByteArray(Charsets.UTF_8)
    }

    fun toInfo() = PackageInfo(datasetId, datasetVersion, sourceName, license, recordCount, contentSha256, contentSize, keyId, createdAt)

    companion object {
        const val FORMAT = "sanad-dataset/1"
        private val SHA = Regex("[0-9a-f]{64}")
        private val ID = Regex("[a-z0-9][a-z0-9._-]{1,63}")

        fun parse(bytes: ByteArray): PackageManifest {
            fun bad(why: String): Nothing = throw DatasetRejected(DatasetCheckStep.MANIFEST, why)
            val o = try {
                Json.parseToJsonElement(bytes.toString(Charsets.UTF_8)) as? JsonObject
            } catch (e: Exception) {
                null
            } ?: bad("package.json is not a JSON object")
            fun str(k: String): String {
                val p = o[k] as? JsonPrimitive ?: bad("'$k' is missing")
                if (!p.isString || p.content.isBlank() || p.content.length > 500) bad("'$k' must be a non-empty string")
                return p.content
            }
            fun long(k: String): Long = (o[k] as? JsonPrimitive)?.takeIf { !it.isString }?.longOrNull?.takeIf { it >= 0 } ?: bad("'$k' must be a non-negative integer")
            fun int(k: String): Int = (o[k] as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull?.takeIf { it >= 0 } ?: bad("'$k' must be a non-negative integer")

            if (str("format") != FORMAT) bad("unsupported format")
            if (str("content_file") != PackageFormat.CONTENT_ENTRY) bad("content_file must be ${PackageFormat.CONTENT_ENTRY}")
            val m = PackageManifest(
                datasetId = str("dataset_id").also { if (!ID.matches(it)) bad("dataset_id is not valid") },
                datasetVersion = str("dataset_version"),
                sourceName = str("source_name"),
                license = str("license"),
                recordCount = int("record_count"),
                contentSize = long("content_size").also { if (it == 0L || it > PackageFormat.MAX_CONTENT_BYTES) bad("content_size out of range") },
                contentSha256 = str("content_sha256").also { if (!SHA.matches(it)) bad("content_sha256 is not a lower-case SHA-256") },
                schemaVersion = int("schema_version"),
                schemaIdentityHash = str("schema_identity_hash"),
                normalizerVersion = int("normalizer_version"),
                builderVersion = str("builder_version"),
                createdAt = str("created_at"),
                keyId = str("key_id"),
            )
            return m
        }
    }
}
