package com.saudinomad.towercontrol.engine

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Local save file (DataStore, never leaves the device). Versioned: older files are migrated
 * forward step by step in [SaveCodec.migrate] so progress is never lost.
 */
@Serializable
data class SaveData(
    val version: Int = SaveCodec.CURRENT_VERSION,
    val settings: Settings = Settings(),
    /** Campaign records keyed by stage id. */
    val stages: Map<String, StageRecord> = emptyMap(),
)

@Serializable
data class Settings(
    /** "ar", "en", or "" = follow the device on first launch. */
    val language: String = "",
    val sound: Boolean = true,
    val haptics: Boolean = true,
    val reduceFlashing: Boolean = false,
)

@Serializable
data class StageRecord(
    val best: Int = 0,
    /** Star bits (see [StageResult.starBits]); stars are never lost once earned. */
    val stars: Int = 0,
    val done: Boolean = false,
    val plays: Int = 0,
)

object SaveCodec {
    const val CURRENT_VERSION = 1

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    fun encode(data: SaveData): String = json.encodeToString(SaveData.serializer(), data.copy(version = CURRENT_VERSION))

    /** Decodes any known version, migrating it to the current one. Throws on unreadable data. */
    fun decode(text: String): SaveData {
        if (text.isBlank()) return SaveData()
        val root = json.parseToJsonElement(text).jsonObject
        val migrated = migrate(root)
        return json.decodeFromJsonElement(SaveData.serializer(), migrated)
    }

    fun versionOf(obj: JsonObject): Int = obj["version"]?.jsonPrimitive?.intOrNull ?: 1

    /** Applies migrations vN -> vN+1 until current. Each step only adds/reshapes; it never drops progress. */
    fun migrate(obj: JsonObject): JsonObject {
        var cur = obj
        var v = versionOf(cur)
        while (v < CURRENT_VERSION) {
            cur = when (v) {
                else -> cur
            }
            v++
            cur = JsonObject(cur + ("version" to JsonPrimitive(v)))
        }
        return cur
    }
}
