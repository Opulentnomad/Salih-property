package com.sanad.hadith.tools.builder

import com.sanad.hadith.core.arabic.ArabicNormalizer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.sql.Connection
import java.text.Normalizer
import java.util.UUID

/**
 * Validates a source package and writes a content database.
 *
 * Guarantees:
 *  - Text is stored exactly as read (no trimming, no Unicode normalization, no edits).
 *  - Any error → no output database is created or replaced (staging file + atomic move).
 *  - Every record carries dataset provenance; licence metadata is mandatory.
 *  - The schema is created from the Room export, so the app opens the file unchanged.
 */
class DatasetBuilder(private val clock: () -> Long = System::currentTimeMillis) {

    data class Result(val report: ImportReport, val outputSha256: String?)

    fun build(input: File, output: File, allowFixture: Boolean = false): Result {
        val report = ImportReport(builderVersion = BUILDER_VERSION, normalizerVersion = ArabicNormalizer.VERSION, createdAt = clock())
        try {
            val manifest = Manifest.read(input)
            report.manifest = manifest
            if (manifest.datasetId.startsWith(FIXTURE_PREFIX) && !allowFixture) {
                throw BuildFailure("dataset_id '${manifest.datasetId}' is a test fixture; refusing to build it without --allow-fixture")
            }
            val tables = loadFiles(input, manifest, report)
            val data = validate(manifest, tables, report)
            if (report.errors.isNotEmpty()) throw BuildFailure("${report.errors.size} validation error(s)")
            val sha = write(data, manifest, report, output)
            report.status = "PASSED"
            report.outputSha256 = sha
            return Result(report, sha)
        } catch (e: BuildFailure) {
            if (report.errors.isEmpty() || e.message?.endsWith("validation error(s)") != true) report.errors += e.message ?: "unknown error"
            report.status = "FAILED"
            return Result(report, null)
        }
    }

    // ------------------------------------------------------------------ loading
    private fun loadFiles(dir: File, m: Manifest, report: ImportReport): Map<String, List<Row>> {
        val canonicalDir = dir.canonicalFile
        val hashes = sortedMapOf("manifest.json" to SourceFiles.sha256(File(dir, "manifest.json").readBytes()))
        val result = m.files.mapValues { (name, entry) ->
            val (path, expected) = entry
            val f = File(dir, path).canonicalFile
            if (!f.path.startsWith(canonicalDir.path + File.separator)) throw BuildFailure("files.$name: path escapes the package")
            if (!f.isFile) throw BuildFailure("files.$name: file '$path' not found")
            val bytes = f.readBytes()
            val actual = SourceFiles.sha256(bytes)
            if (actual != expected) throw BuildFailure("files.$name: SHA-256 mismatch (manifest $expected, file $actual)")
            hashes[path] = actual
            SourceFiles.readRows(f, path)
        }
        // Checksum of the whole source package: SHA-256 over "path:sha256\n" lines, sorted by path.
        report.sourcePackageSha256 = SourceFiles.sha256(hashes.entries.joinToString("") { "${it.key}:${it.value}\n" }.toByteArray())
        return result
    }

    // ------------------------------------------------------------------ validation
    class Data(
        val collections: List<Row>, val chapters: List<Row>, val hadiths: List<Row>, val references: List<Row>,
        val narrators: List<Row>, val hadithNarrators: List<Row>, val gradings: List<Row>,
        val chapterLevels: Map<Long, Int>,
    )

    private fun validate(m: Manifest, t: Map<String, List<Row>>, r: ImportReport): Data {
        val collections = t["collections"].orEmpty()
        val chapters = t["chapters"].orEmpty()
        val hadiths = t["hadiths"].orEmpty()
        val references = t["references"].orEmpty()
        val narrators = t["narrators"].orEmpty()
        val hadithNarrators = t["hadith_narrators"].orEmpty()
        val gradings = t["gradings"].orEmpty()

        fun need(table: String, row: Int, rowData: Row, vararg cols: String) = cols.forEach { c ->
            if (rowData[c].isNullOrBlank()) r.error("$table row $row: required field '$c' is missing")
        }
        fun int(table: String, row: Int, v: String?, col: String): Long? =
            v?.let { it.trim().toLongOrNull() ?: run { r.error("$table row $row: '$col' must be an integer"); null } }

        // collections
        val collectionIds = mutableSetOf<String>()
        collections.forEachIndexed { i, c ->
            need("collections", i + 1, c, "id", "name_ar", "author", "numbering_scheme", "licensing_reference", "sort_index")
            int("collections", i + 1, c["sort_index"], "sort_index")
            c["id"]?.let { if (!collectionIds.add(it)) r.duplicate("collections row ${i + 1}: duplicate id '$it'") }
        }
        if (collections.isEmpty()) r.error("collections: at least one collection is required")

        // chapters (tree): parent must exist, same collection, no cycles
        val chapterById = mutableMapOf<Long, Row>()
        chapters.forEachIndexed { i, c ->
            need("chapters", i + 1, c, "id", "collection_id", "name_ar", "order_index")
            int("chapters", i + 1, c["order_index"], "order_index")
            val id = int("chapters", i + 1, c["id"], "id") ?: return@forEachIndexed
            if (chapterById.put(id, c) != null) r.duplicate("chapters row ${i + 1}: duplicate id $id")
            if (c["collection_id"] != null && c["collection_id"] !in collectionIds) r.missingRef("chapters row ${i + 1}: unknown collection_id '${c["collection_id"]}'")
        }
        val levels = mutableMapOf<Long, Int>()
        for ((id, c) in chapterById) {
            var depth = 1
            var cur = c
            val seen = mutableSetOf(id)
            while (true) {
                val p = cur["parent_id"]?.trim()?.toLongOrNull() ?: run {
                    if (cur["parent_id"] != null) r.error("chapters id $id: parent_id must be an integer")
                    null
                } ?: break
                val parent = chapterById[p] ?: run { r.missingRef("chapters id $id: unknown parent_id $p"); null } ?: break
                if (parent["collection_id"] != c["collection_id"]) { r.error("chapters id $id: parent $p belongs to another collection"); break }
                if (!seen.add(p)) { r.error("chapters id $id: parent cycle"); break }
                cur = parent; depth++
            }
            levels[id] = depth
        }

        // hadiths
        val keys = mutableSetOf<String>()
        val sortIdx = mutableSetOf<Pair<String, Long>>()
        val textSeen = mutableMapOf<Pair<String, String>, String>()
        hadiths.forEachIndexed { i, h ->
            val n = i + 1
            need("hadiths", n, h, "collection_id", "hadith_number", "sort_index", "text", "canonical_reference")
            val col = h["collection_id"] ?: return@forEachIndexed
            if (col !in collectionIds) r.missingRef("hadiths row $n: unknown collection_id '$col'")
            val num = h["hadith_number"] ?: return@forEachIndexed
            if (num != num.trim()) r.error("hadiths row $n: hadith_number has leading/trailing spaces")
            if (!keys.add("$col:$num")) r.duplicate("hadiths row $n: duplicate hadith_number '$num' in collection '$col'")
            int("hadiths", n, h["sort_index"], "sort_index")?.let { if (!sortIdx.add(col to it)) r.duplicate("hadiths row $n: duplicate sort_index $it in collection '$col'") }
            h["chapter_id"]?.let { cid ->
                val id = int("hadiths", n, cid, "chapter_id") ?: return@let
                val ch = chapterById[id]
                if (ch == null) r.missingRef("hadiths row $n: unknown chapter_id $id")
                else if (ch["collection_id"] != col) r.error("hadiths row $n: chapter $id belongs to another collection")
            }
            val text = h["text"]
            if (text != null) {
                if (text.isBlank()) r.error("hadiths row $n: text is blank")
                if (ArabicNormalizer.normalize(text).isEmpty()) r.error("hadiths row $n: text has no searchable letters")
                if (!Normalizer.isNormalized(text, Normalizer.Form.NFC)) r.warn("hadiths row $n ($col:$num): text is not in Unicode NFC form (stored unchanged)")
                textSeen.put(col to text, "$col:$num")?.let { r.warn("hadiths row $n ($col:$num): identical text to $it in the same collection") }
            }
        }
        m.expectedRecordCount?.let { if (it != hadiths.size) r.error("record count ${hadiths.size} does not match expected_record_count $it") }

        // references
        references.forEachIndexed { i, x ->
            need("references", i + 1, x, "hadith_key", "collection_id", "source_identifier")
            if (x["hadith_key"] != null && x["hadith_key"] !in keys) r.missingRef("references row ${i + 1}: unknown hadith_key '${x["hadith_key"]}'")
            if (x["collection_id"] != null && x["collection_id"] !in collectionIds) r.missingRef("references row ${i + 1}: unknown collection_id '${x["collection_id"]}'")
        }
        // narrators
        val narratorIds = mutableSetOf<Long>()
        narrators.forEachIndexed { i, x ->
            need("narrators", i + 1, x, "id", "name_ar")
            int("narrators", i + 1, x["id"], "id")?.let { if (!narratorIds.add(it)) r.duplicate("narrators row ${i + 1}: duplicate id $it") }
        }
        val hn = mutableSetOf<Triple<String, Long, String>>()
        hadithNarrators.forEachIndexed { i, x ->
            need("hadith_narrators", i + 1, x, "hadith_key", "narrator_id", "role", "position")
            int("hadith_narrators", i + 1, x["position"], "position")
            if (x["hadith_key"] != null && x["hadith_key"] !in keys) r.missingRef("hadith_narrators row ${i + 1}: unknown hadith_key '${x["hadith_key"]}'")
            val nid = int("hadith_narrators", i + 1, x["narrator_id"], "narrator_id")
            if (nid != null && nid !in narratorIds) r.missingRef("hadith_narrators row ${i + 1}: unknown narrator_id $nid")
            if (nid != null && x["hadith_key"] != null && x["role"] != null && !hn.add(Triple(x["hadith_key"]!!, nid, x["role"]!!)))
                r.duplicate("hadith_narrators row ${i + 1}: duplicate (hadith_key, narrator_id, role)")
        }
        // gradings: never stored without a named scholar and a reference
        gradings.forEachIndexed { i, x ->
            need("gradings", i + 1, x, "hadith_key", "scholar_name", "grading_text", "grading_reference")
            if (x["hadith_key"] != null && x["hadith_key"] !in keys) r.missingRef("gradings row ${i + 1}: unknown hadith_key '${x["hadith_key"]}'")
        }
        r.counts = linkedMapOf(
            "collections" to collections.size, "chapters" to chapters.size, "hadiths" to hadiths.size,
            "references" to references.size, "narrators" to narrators.size,
            "hadith_narrators" to hadithNarrators.size, "gradings" to gradings.size,
        )
        return Data(collections, chapters, hadiths, references, narrators, hadithNarrators, gradings, levels)
    }

    // ------------------------------------------------------------------ writing
    private fun write(d: Data, m: Manifest, r: ImportReport, output: File): String {
        val dir = output.absoluteFile.parentFile ?: throw BuildFailure("invalid output path")
        dir.mkdirs()
        val staging = File(dir, ".${output.name}.staging-${UUID.randomUUID()}")
        try {
            // Driver created directly (not via DriverManager service lookup), so it also works in sandboxed test class loaders.
            org.sqlite.JDBC().connect("jdbc:sqlite:${staging.path}", java.util.Properties()).use { db ->
                db.createStatement().use { it.execute("PRAGMA foreign_keys = ON") }
                db.autoCommit = false
                RoomSchema.create(db)
                insertAll(db, d, m, r)
                db.commit()
                db.autoCommit = true
                check(db, "PRAGMA integrity_check") { it == "ok" }
                db.createStatement().use { st ->
                    st.executeQuery("PRAGMA foreign_key_check").use { rs -> if (rs.next()) throw BuildFailure("foreign key check failed on table ${rs.getString(1)}") }
                    st.execute("PRAGMA user_version = ${RoomSchema.version}")
                    st.execute("VACUUM")
                }
            }
            val sha = SourceFiles.sha256(staging.readBytes())
            Files.move(staging.toPath(), output.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            return sha
        } catch (e: java.sql.SQLException) {
            throw BuildFailure("database error: ${e.message}")
        } finally {
            staging.delete()
            File(staging.path + "-journal").delete()
        }
    }

    private fun check(db: Connection, sql: String, ok: (String) -> Boolean) {
        db.createStatement().use { st -> st.executeQuery(sql).use { rs -> rs.next(); val v = rs.getString(1); if (!ok(v)) throw BuildFailure("$sql: $v") } }
    }

    private fun insertAll(db: Connection, d: Data, m: Manifest, r: ImportReport) {
        val now = clock()
        fun exec(sql: String, rows: List<List<Any?>>) = db.prepareStatement(sql).use { ps ->
            for (row in rows) { row.forEachIndexed { i, v -> ps.setObject(i + 1, v) }; ps.addBatch() }
            ps.executeBatch()
        }
        exec(
            "INSERT INTO dataset_metadata (dataset_id,dataset_version,source_name,source_reference,source_version,retrieved_at,license,license_evidence,import_date,checksum_sha256,record_count,expected_record_count,validation_status,builder_version) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
            listOf(listOf(m.datasetId, m.datasetVersion, m.sourceName, m.sourceReference, m.sourceVersion, m.retrievedAt, m.license, m.licenseEvidence, now, r.sourcePackageSha256, d.hadiths.size, m.expectedRecordCount, "PASSED", BUILDER_VERSION)),
        )
        exec(
            "INSERT INTO collection (id,dataset_id,name_ar,name_en,author,description,edition,publisher,numbering_scheme,licensing_reference,sort_index) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
            d.collections.map { listOf(it["id"], m.datasetId, it["name_ar"], it["name_en"], it["author"], it["description"], it["edition"], it["publisher"], it["numbering_scheme"], it["licensing_reference"], it["sort_index"]!!.trim().toInt()) },
        )
        // parents before children
        val chapters = d.chapters.sortedBy { d.chapterLevels[it["id"]!!.trim().toLong()] }
        exec(
            "INSERT INTO chapter (id,collection_id,parent_id,level,source_number,name_ar,name_en,order_index) VALUES (?,?,?,?,?,?,?,?)",
            chapters.map { val id = it["id"]!!.trim().toLong(); listOf(id, it["collection_id"], it["parent_id"]?.trim()?.toLong(), d.chapterLevels[id], it["source_number"], it["name_ar"], it["name_en"], it["order_index"]!!.trim().toInt()) },
        )
        val idByKey = mutableMapOf<String, Long>()
        d.hadiths.forEachIndexed { i, h -> idByKey["${h["collection_id"]}:${h["hadith_number"]}"] = i + 1L }
        exec(
            "INSERT INTO hadith (id,key,collection_id,chapter_id,hadith_number,sort_index,canonical_text,canonical_text_sha256,isnad_text,matn_text,normalized_search_text,language,canonical_reference,dataset_version,created_at) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
            d.hadiths.mapIndexed { i, h ->
                val text = h["text"]!!
                listOf(i + 1L, "${h["collection_id"]}:${h["hadith_number"]}", h["collection_id"], h["chapter_id"]?.trim()?.toLong(), h["hadith_number"], h["sort_index"]!!.trim().toInt(),
                    text, SourceFiles.sha256(text.toByteArray(Charsets.UTF_8)), h["isnad_text"], h["matn_text"], ArabicNormalizer.normalize(text),
                    h["language"] ?: "ar", h["canonical_reference"], m.datasetVersion, now)
            },
        )
        exec(
            "INSERT INTO source_reference (id,hadith_id,collection_id,volume,page,hadith_number,edition,numbering_scheme,source_identifier) VALUES (?,?,?,?,?,?,?,?,?)",
            d.references.mapIndexed { i, x -> listOf(i + 1L, idByKey[x["hadith_key"]], x["collection_id"], x["volume"], x["page"], x["hadith_number"], x["edition"], x["numbering_scheme"], x["source_identifier"]) },
        )
        exec(
            "INSERT INTO narrator (id,name_ar,name_normalized,biographical_reference) VALUES (?,?,?,?)",
            d.narrators.map { listOf(it["id"]!!.trim().toLong(), it["name_ar"], ArabicNormalizer.normalize(it["name_ar"]!!), it["biographical_reference"]) },
        )
        exec(
            "INSERT INTO hadith_narrator (hadith_id,narrator_id,role,position) VALUES (?,?,?,?)",
            d.hadithNarrators.map { listOf(idByKey[it["hadith_key"]], it["narrator_id"]!!.trim().toLong(), it["role"], it["position"]!!.trim().toInt()) },
        )
        exec(
            "INSERT INTO scholarly_grading (id,hadith_id,scholar_name,grading_text,grading_reference,source_reference_id,date_or_edition,dataset_id) VALUES (?,?,?,?,?,?,?,?)",
            d.gradings.mapIndexed { i, x -> listOf(i + 1L, idByKey[x["hadith_key"]], x["scholar_name"], x["grading_text"], x["grading_reference"], null, x["date_or_edition"], m.datasetId) },
        )
        val summary = r.summaryJson()
        exec(
            "INSERT INTO import_report (id,dataset_id,created_at,imported,rejected,duplicates,missing_refs,warnings_json,report_sha256) VALUES (?,?,?,?,?,?,?,?,?)",
            listOf(listOf(1L, m.datasetId, now, d.hadiths.size, 0, 0, 0, r.warningsJson(), SourceFiles.sha256(summary.toByteArray()))),
        )
    }

    companion object {
        const val BUILDER_VERSION = "1.0.0"
        /** Test fixtures use this prefix; the app refuses to install such datasets. */
        const val FIXTURE_PREFIX = "fixture-"
    }
}

/** Creates tables exactly as exported by Room (core/database/schemas/…/<version>.json). */
object RoomSchema {
    private const val RESOURCE = "/com.sanad.hadith.core.database.content.ContentDatabase/1.json"
    private val db: JsonObject by lazy {
        val text = RoomSchema::class.java.getResourceAsStream(RESOURCE)?.readBytes()?.toString(Charsets.UTF_8)
            ?: error("Room schema resource $RESOURCE not found")
        Json.parseToJsonElement(text).jsonObject["database"]!!.jsonObject
    }
    val version: Int get() = db["version"]!!.jsonPrimitive.content.toInt()
    val identityHash: String get() = db["identityHash"]!!.jsonPrimitive.content

    fun create(c: Connection) = c.createStatement().use { st ->
        for (e in db["entities"]!!.jsonArray.map { it.jsonObject }) {
            val table = e["tableName"]!!.jsonPrimitive.content
            st.execute(e["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table))
            (e["indices"] as? JsonArray)?.forEach { st.execute(it.jsonObject["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", table)) }
            (e["contentSyncTriggers"] as? JsonArray)?.forEach { st.execute((it as JsonPrimitive).content) }
        }
        (db["views"] as? JsonArray)?.forEach { st.execute(it.jsonObject["createSql"]!!.jsonPrimitive.content) }
        db["setupQueries"]!!.jsonArray.forEach { st.execute(it.jsonPrimitive.content) }
    }
}
