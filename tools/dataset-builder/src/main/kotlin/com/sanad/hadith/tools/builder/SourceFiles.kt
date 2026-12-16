package com.sanad.hadith.tools.builder

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest

/** A problem that stops the build. */
class BuildFailure(message: String) : Exception(message)

/** One input row: column name → value (null = empty/absent). Values are kept byte-for-byte as read. */
typealias Row = Map<String, String?>

object SourceFiles {

    fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    /**
     * Strict UTF-8 decoding: malformed or unmappable bytes are an error, never replaced.
     * A leading UTF-8 byte-order mark is allowed and skipped (it is not part of any value).
     */
    fun decodeUtf8Strict(bytes: ByteArray, name: String): String {
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        val text = try {
            decoder.decode(ByteBuffer.wrap(bytes)).toString()
        } catch (e: CharacterCodingException) {
            throw BuildFailure("$name: not valid UTF-8 (${e.javaClass.simpleName})")
        }
        val body = text.removePrefix("\uFEFF")
        val bad = body.indexOfFirst { it == '�' || (it < ' ' && it != '\n' && it != '\r' && it != '\t') }
        if (bad >= 0) throw BuildFailure("$name: contains a replacement or control character at offset $bad (U+%04X)".format(body[bad].code))
        return body
    }

    fun readRows(file: File, name: String): List<Row> {
        val text = decodeUtf8Strict(file.readBytes(), name)
        return when (file.extension.lowercase()) {
            "json" -> readJson(text, name)
            "csv" -> Csv.parse(text, name)
            else -> throw BuildFailure("$name: unsupported file type '.${file.extension}' (use .json or .csv)")
        }
    }

    private fun readJson(text: String, name: String): List<Row> {
        val root = try { Json.parseToJsonElement(text) } catch (e: Exception) {
            throw BuildFailure("$name: invalid JSON (${e.message?.lineSequence()?.firstOrNull()})")
        }
        if (root !is JsonArray) throw BuildFailure("$name: JSON file must contain an array of objects")
        return root.mapIndexed { i, el ->
            if (el !is JsonObject) throw BuildFailure("$name: item ${i + 1} is not an object")
            el.mapValues { (k, v) ->
                when (v) {
                    is JsonNull -> null
                    is JsonPrimitive -> v.content
                    else -> throw BuildFailure("$name: item ${i + 1} field '$k' must be a string or number")
                }
            }
        }
    }
}

/** Minimal RFC 4180 CSV reader: header row, comma separator, "quoted" fields with "" escapes. */
object Csv {
    fun parse(text: String, name: String): List<Row> {
        val records = mutableListOf<List<String>>()
        var field = StringBuilder()
        var record = mutableListOf<String>()
        var i = 0
        var quoted = false
        var fieldWasQuoted = false
        while (i < text.length) {
            val c = text[i]
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') { field.append('"'); i++ } else quoted = false
                } else field.append(c)
            } else when (c) {
                '"' -> if (field.isEmpty()) { quoted = true; fieldWasQuoted = true } else throw BuildFailure("$name: stray quote in record ${records.size + 1}")
                ',' -> { record += field.toString(); field = StringBuilder(); fieldWasQuoted = false }
                '\r' -> {}
                '\n' -> { record += field.toString(); records += record; record = mutableListOf(); field = StringBuilder(); fieldWasQuoted = false }
                else -> field.append(c)
            }
            i++
        }
        if (quoted) throw BuildFailure("$name: unterminated quoted field")
        if (field.isNotEmpty() || record.isNotEmpty() || fieldWasQuoted) { record += field.toString(); records += record }
        if (records.isEmpty()) throw BuildFailure("$name: empty CSV file (header row required)")
        val header = records.first()
        if (header.toSet().size != header.size) throw BuildFailure("$name: duplicate column names in header")
        return records.drop(1).filterNot { it.size == 1 && it[0].isEmpty() }.mapIndexed { idx, r ->
            if (r.size != header.size) throw BuildFailure("$name: record ${idx + 2} has ${r.size} fields, header has ${header.size}")
            header.zip(r).associate { (k, v) -> k to v.ifEmpty { null } }
        }
    }
}
