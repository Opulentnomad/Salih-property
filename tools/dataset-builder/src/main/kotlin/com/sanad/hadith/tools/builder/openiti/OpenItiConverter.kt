package com.sanad.hadith.tools.builder.openiti

import com.sanad.hadith.tools.builder.BuildFailure
import com.sanad.hadith.tools.builder.Manifest
import com.sanad.hadith.tools.builder.SourceFiles
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDate

/**
 * Turns one OpenITI mARkdown text into a `sanad-source/1` package for [com.sanad.hadith.tools.builder.DatasetBuilder].
 * See docs/DATA_IMPORT_GUIDE.md §7.
 *
 * What it changes, and nothing else:
 *  - The OpenITI layout is removed: the "# " paragraph mark, the "~~" line-wrap mark (the wrapped
 *    lines are joined with one space), page markers (`PageV01P045`) and milestones (`ms12`).
 *  - Paragraphs of one record are joined with a line break.
 * Every other character, including tashkeel, punctuation and spacing inside a line, is kept as it is.
 *
 * What it refuses (no package is written):
 *  - an input whose SHA-256 differs from the one pinned in the config;
 *  - any line or markup it does not know;
 *  - a record heading whose ordinal word is not the next number (numbers are read from the
 *    edition's own headings, never counted or invented);
 *  - a sub-heading inside a record, an empty record, or a record count that differs from the config.
 */
object OpenItiConverter {
    const val CONFIG_FORMAT = "sanad-openiti/1"

    data class Config(
        val datasetId: String, val datasetVersion: String, val versionUri: String,
        val sourceName: String, val sourceReference: String, val sourceVersion: String, val retrievedAt: String,
        val license: String, val licenseEvidence: String, val inputSha256: String,
        val recordHeadingPrefix: String, val recordHeadingLevel: Int, val expectedRecordCount: Int?,
        val collection: Map<String, String?>,
    )

    data class Record(
        val number: Int, val heading: String, val headingLine: Int, val text: String,
        val volume: String?, val page: String?,
    )

    data class Result(
        val records: List<Record>,
        /** Headings of sections that are not records (for example the author's introduction), with their paragraph counts. */
        val skippedSections: List<Pair<String, Int>>,
        val removedPageMarkers: Int, val removedMilestones: Int, val warnings: List<String>,
    )

    private val HEADING = Regex("^### (\\|+) (.+)$")
    private val PAGE = Regex("^PageV(\\d+)P(\\d+)$")
    private val MILESTONE = Regex("^ms\\d+$")
    private val UNSUPPORTED = Regex("%~%|#\\$#|@[A-Z]|\\$\\$|~~|#|\\|")

    // ------------------------------------------------------------------ config
    fun readConfig(file: File): Config {
        val obj = try { Json.parseToJsonElement(SourceFiles.decodeUtf8Strict(file.readBytes(), file.name)).jsonObject }
        catch (e: BuildFailure) { throw e } catch (e: Exception) { throw BuildFailure("${file.name}: invalid JSON object") }
        fun str(o: JsonObject, k: String): String? = when (val v = o[k]) {
            null, is JsonNull -> null
            is JsonPrimitive -> v.content.trim().ifEmpty { null }
            else -> throw BuildFailure("${file.name}: '$k' must be a string")
        }
        fun req(o: JsonObject, k: String) = str(o, k) ?: throw BuildFailure("${file.name}: required field '$k' is missing or empty")
        if (str(obj, "format") != CONFIG_FORMAT) throw BuildFailure("${file.name}: 'format' must be \"$CONFIG_FORMAT\"")
        val sha = req(obj, "input_sha256").lowercase()
        if (!Regex("[0-9a-f]{64}").matches(sha)) throw BuildFailure("${file.name}: input_sha256 is not a SHA-256 hex value")
        runCatching { LocalDate.parse(req(obj, "retrieved_at")) }.getOrElse { throw BuildFailure("${file.name}: 'retrieved_at' must be YYYY-MM-DD") }
        val level = req(obj, "record_heading_level").toIntOrNull()?.takeIf { it in 1..6 } ?: throw BuildFailure("${file.name}: record_heading_level must be 1–6")
        val expected = str(obj, "expected_record_count")?.let { it.toIntOrNull()?.takeIf { n -> n > 0 } ?: throw BuildFailure("${file.name}: expected_record_count must be a positive integer") }
        val c = obj["collection"] as? JsonObject ?: throw BuildFailure("${file.name}: 'collection' object is required")
        val collection = linkedMapOf<String, String?>()
        for (k in listOf("id", "name_ar", "author", "numbering_scheme", "licensing_reference")) collection[k] = req(c, k)
        for (k in listOf("name_en", "description", "edition", "publisher")) collection[k] = str(c, k)
        return Config(
            datasetId = req(obj, "dataset_id"), datasetVersion = req(obj, "dataset_version"), versionUri = req(obj, "version_uri"),
            sourceName = req(obj, "source_name"), sourceReference = req(obj, "source_reference"), sourceVersion = req(obj, "source_version"),
            retrievedAt = req(obj, "retrieved_at"), license = req(obj, "license"), licenseEvidence = req(obj, "license_evidence"),
            inputSha256 = sha, recordHeadingPrefix = req(obj, "record_heading_prefix"), recordHeadingLevel = level,
            expectedRecordCount = expected, collection = collection,
        )
    }

    // ------------------------------------------------------------------ parsing
    private sealed interface Item
    private data class Heading(val level: Int, val title: String, val line: Int) : Item
    private data class Text(val value: String) : Item
    private data class Mark(val volume: Int, val page: Int) : Item
    private object ParagraphEnd : Item

    fun parse(bytes: ByteArray, config: Config): Result {
        val actual = SourceFiles.sha256(bytes)
        if (actual != config.inputSha256) throw BuildFailure("input SHA-256 $actual does not match the pinned ${config.inputSha256}")
        val text = SourceFiles.decodeUtf8Strict(bytes, config.versionUri)
        val lines = text.split('\n').map { it.removeSuffix("\r") }
        if (lines.firstOrNull() != "######OpenITI#") throw BuildFailure("not an OpenITI mARkdown file (first line must be ######OpenITI#)")
        val headerEnd = lines.indexOfFirst { it.trim() == "#META#Header#End#" }
        if (headerEnd < 0) throw BuildFailure("#META#Header#End# not found")

        var pageMarkers = 0
        var milestones = 0
        val items = mutableListOf<Item>()
        var paragraph: MutableList<String>? = null
        fun flush() {
            val p = paragraph ?: return
            paragraph = null
            // Wrapped lines are joined with one space; then layout tokens are taken out in order.
            var chunk = StringBuilder()
            for (token in p.joinToString(" ") { it.trim() }.split(' ')) {
                val page = PAGE.matchEntire(token)
                when {
                    page != null -> {
                        pageMarkers++
                        if (chunk.isNotBlank()) items += Text(chunk.toString().trim())
                        chunk = StringBuilder()
                        items += Mark(page.groupValues[1].toInt(), page.groupValues[2].toInt())
                    }
                    MILESTONE.matches(token) -> milestones++
                    else -> { if (chunk.isNotEmpty()) chunk.append(' '); chunk.append(token) }
                }
            }
            if (chunk.isNotBlank()) items += Text(chunk.toString().trim())
            items += ParagraphEnd
        }
        for (i in headerEnd + 1 until lines.size) {
            val line = lines[i]
            val n = i + 1
            when {
                line.isBlank() -> {}
                line.startsWith("### ") -> {
                    flush()
                    val m = HEADING.matchEntire(line) ?: throw BuildFailure("line $n: heading format not supported")
                    items += Heading(m.groupValues[1].length, m.groupValues[2].trim(), n)
                }
                line.startsWith("# ") || line == "#" -> { flush(); paragraph = mutableListOf(line.removePrefix("#")) }
                line.startsWith("~~") -> (paragraph ?: throw BuildFailure("line $n: continuation line without a paragraph")).add(line.removePrefix("~~"))
                else -> throw BuildFailure("line $n: unsupported line type")
            }
        }
        flush()
        return split(items, config, pageMarkers, milestones)
    }

    private fun split(items: List<Item>, config: Config, pageMarkers: Int, milestones: Int): Result {
        val level = config.recordHeadingLevel
        val prefix = ArabicOrdinals.fold(config.recordHeadingPrefix) + " "
        val records = mutableListOf<Record>()
        val skipped = mutableListOf<Pair<String, Int>>()
        val warnings = mutableListOf<String>()

        // Section boundaries: every heading at the record level or above starts a new section.
        val starts = items.indices.filter { (items[it] as? Heading)?.let { h -> h.level <= level } == true }
        val beforeFirst = items.subList(0, starts.firstOrNull() ?: items.size)
        beforeFirst.count { it is ParagraphEnd }.takeIf { it > 0 }?.let { skipped += "(text before the first heading)" to it }

        for ((s, start) in starts.withIndex()) {
            val end = starts.getOrNull(s + 1) ?: items.size
            val h = items[start] as Heading
            val body = items.subList(start + 1, end)
            val isRecord = h.level == level && (ArabicOrdinals.fold(h.title) + " ").startsWith(prefix) && ArabicOrdinals.fold(h.title) != prefix.trim()
            if (!isRecord) {
                skipped += h.title to body.count { it is ParagraphEnd } + body.count { it is Heading }
                continue
            }
            body.filterIsInstance<Heading>().firstOrNull()?.let { throw BuildFailure("line ${it.line}: sub-heading inside record '${h.title}' is not supported") }
            val prefixWords = prefix.trim().split(' ').size
            val ordinal = h.title.trim().split(Regex("\\s+")).drop(prefixWords).joinToString(" ")
            val number = ArabicOrdinals.parse(ordinal) ?: throw BuildFailure("line ${h.line}: cannot read the ordinal in heading '${h.title}'")
            val expected = records.size + 1
            if (number != expected) throw BuildFailure("line ${h.line}: heading '${h.title}' gives number $number, expected $expected")

            val paragraphs = mutableListOf<String>()
            val current = StringBuilder()
            for (it in body) when (it) {
                is Text -> { if (current.isNotEmpty()) current.append(' '); current.append(it.value) }
                ParagraphEnd -> { if (current.isNotEmpty()) paragraphs += current.toString(); current.clear() }
                else -> {}
            }
            val text = paragraphs.joinToString("\n")
            if (text.isBlank()) throw BuildFailure("line ${h.line}: record '${h.title}' has no text")
            UNSUPPORTED.find(text)?.let { throw BuildFailure("line ${h.line}: record '${h.title}' contains unsupported markup '${it.value}'") }

            val (volume, page) = pages(items, start, start + 1 + body.indexOfLast { it is Text })
            if (page == null) warnings += "${h.title}: page not given (unnumbered page break in the source)"
            records += Record(number, h.title, h.line, text, volume, page)
        }
        if (records.isEmpty()) throw BuildFailure("no record headings starting with '${config.recordHeadingPrefix}' at level $level")
        config.expectedRecordCount?.let { if (it != records.size) throw BuildFailure("found ${records.size} records, config expects $it") }
        return Result(records, skipped, pageMarkers, milestones, warnings)
    }

    /**
     * In OpenITI a page marker closes the page before it. A record starts on the page closed by the first
     * marker after its heading, and ends on the page closed by the first marker after its last text.
     * A marker numbered V00P000 means "page number unknown": if one comes first, the page is not given.
     */
    private fun pages(items: List<Item>, headingIndex: Int, lastTextIndex: Int): Pair<String?, String?> {
        fun closing(from: Int): Mark? = items.drop(from + 1).filterIsInstance<Mark>().firstOrNull()?.takeIf { it.volume > 0 && it.page > 0 }
        val first = closing(headingIndex) ?: return null to null
        val last = closing(lastTextIndex) ?: return null to null
        if (first.volume != last.volume) return null to null
        return first.volume.toString() to (if (first.page == last.page) "${first.page}" else "${first.page}–${last.page}")
    }

    // ------------------------------------------------------------------ writing
    /** Converts [text] with [config] into a new source package folder [output] (written atomically, never over an existing one). */
    fun convert(text: File, config: Config, output: File): Result {
        if (output.exists()) throw BuildFailure("output '${output.path}' already exists; choose a new folder")
        val result = parse(text.readBytes(), config)
        val col = config.collection
        val colId = col["id"]!!
        val files = linkedMapOf(
            "collections" to csv(
                listOf("id", "name_ar", "name_en", "author", "description", "edition", "publisher", "numbering_scheme", "licensing_reference", "sort_index"),
                listOf(listOf(colId, col["name_ar"], col["name_en"], col["author"], col["description"], col["edition"], col["publisher"], col["numbering_scheme"], col["licensing_reference"], "1")),
            ),
            "hadiths" to csv(
                listOf("collection_id", "hadith_number", "sort_index", "text", "canonical_reference"),
                result.records.map { listOf(colId, "${it.number}", "${it.number}", it.text, "${col["name_ar"]}، ${it.heading}") },
            ),
            "references" to csv(
                listOf("hadith_key", "collection_id", "volume", "page", "hadith_number", "edition", "numbering_scheme", "source_identifier"),
                result.records.map { listOf("$colId:${it.number}", colId, it.volume, it.page, "${it.number}", col["edition"], col["numbering_scheme"], "OpenITI ${config.versionUri}, line ${it.headingLine}") },
            ),
        )
        val parent = output.absoluteFile.parentFile.also { it.mkdirs() }
        val staging = Files.createTempDirectory(parent.toPath(), ".${output.name}.staging-").toFile()
        try {
            val hashes = files.mapValues { (name, body) ->
                val bytes = body.toByteArray(Charsets.UTF_8)
                File(staging, "$name.csv").writeBytes(bytes)
                SourceFiles.sha256(bytes)
            }
            val manifest = buildJsonObject {
                put("format", Manifest.FORMAT)
                put("dataset_id", config.datasetId); put("dataset_version", config.datasetVersion)
                put("source_name", config.sourceName); put("source_reference", config.sourceReference)
                put("source_version", "${config.sourceVersion}; ${config.versionUri}; input SHA-256 ${config.inputSha256}")
                put("retrieved_at", config.retrievedAt); put("license", config.license); put("license_evidence", config.licenseEvidence)
                put("expected_record_count", result.records.size)
                putJsonObject("files") { hashes.forEach { (n, sha) -> putJsonObject(n) { put("path", "$n.csv"); put("sha256", sha) } } }
            }
            File(staging, "manifest.json").writeText(Json { prettyPrint = true }.encodeToString(JsonObject.serializer(), manifest))
            File(staging, "conversion-report.md").writeText(report(config, result))
            Files.move(staging.toPath(), output.toPath(), StandardCopyOption.ATOMIC_MOVE)
        } finally {
            if (staging.exists()) staging.deleteRecursively()
        }
        return result
    }

    fun report(config: Config, r: Result): String = buildString {
        appendLine("# OpenITI conversion report")
        appendLine()
        appendLine("- Input: `${config.versionUri}`, SHA-256 `${config.inputSha256}` (matches the pinned value)")
        appendLine("- Records: ${r.records.size}, numbered ${r.records.first().number}–${r.records.last().number} from the headings' own ordinal words")
        appendLine("- Removed layout: ${r.removedPageMarkers} page markers, ${r.removedMilestones} milestones; wrapped lines joined with one space")
        appendLine("- Records with a page reference: ${r.records.count { it.page != null }} of ${r.records.size}")
        appendLine()
        appendLine("## Sections not imported (not records)")
        if (r.skippedSections.isEmpty()) appendLine("- none")
        r.skippedSections.forEach { (title, count) -> appendLine("- $title ($count paragraphs or sub-headings)") }
        appendLine()
        appendLine("## Warnings")
        if (r.warnings.isEmpty()) appendLine("- none")
        r.warnings.forEach { appendLine("- $it") }
    }

    private fun csv(header: List<String>, rows: List<List<String?>>): String = buildString {
        fun q(v: String?) = if (v == null) "" else "\"" + v.replace("\"", "\"\"") + "\""
        append(header.joinToString(",")).append('\n')
        rows.forEach { append(it.joinToString(",") { v -> q(v) }).append('\n') }
    }
}
