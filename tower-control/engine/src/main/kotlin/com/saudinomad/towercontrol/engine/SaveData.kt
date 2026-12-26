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
    /** v2: upgrade levels and unspent progression points. */
    val upgrades: Upgrades = Upgrades(),
    val points: Int = 0,
    /** v2: lifetime points earned (stars + bonuses), for display. */
    val pointsEarned: Int = 0,
    /** v3: local endless leaderboard (best first). */
    val endless: List<ScoreEntry> = emptyList(),
    /** v3: daily challenge best score per date key. */
    val dailyBest: Map<String, Int> = emptyMap(),
    val dailyStreak: Int = 0,
    val dailyBestStreak: Int = 0,
    val lastDaily: String = "",
)

@Serializable
data class ScoreEntry(
    val score: Int,
    val date: String,
    val airportId: String,
    /** Total upgrade levels when the score was set, shown beside it for fairness. */
    val upgradeLevel: Int,
    val mode: String = "endless",
)

@Serializable
data class Settings(
    /** "ar", "en", or "" = follow the device on first launch. */
    val language: String = "",
    val sound: Boolean = true,
    /** Added in 1.1.0; older files simply get the default. */
    val music: Boolean = true,
    val haptics: Boolean = true,
    /** Relaxed campaign difficulty (1.2.0). */
    val relaxed: Boolean = false,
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
    const val CURRENT_VERSION = 3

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

    /**
     * v1 -> v2: upgrades arrive. Players keep every star and are credited one upgrade point
     * per star they had already earned, so nobody loses out by updating.
     */
    private fun v1to2(obj: JsonObject): JsonObject {
        var stars = 0
        val stages = obj["stages"] as? JsonObject
        stages?.values?.forEach { rec ->
            val bits = (rec as? JsonObject)?.get("stars")?.jsonPrimitive?.intOrNull ?: 0
            stars += Integer.bitCount(bits)
        }
        return JsonObject(
            obj + mapOf(
                "upgrades" to JsonObject(mapOf("reserveFuel" to JsonPrimitive(0), "radar" to JsonPrimitive(0), "lighting" to JsonPrimitive(0))),
                "points" to JsonPrimitive(stars),
                "pointsEarned" to JsonPrimitive(stars),
            ),
        )
    }

    /** v2 -> v3: endless leaderboard and daily records start empty; nothing else changes. */
    private fun v2to3(obj: JsonObject): JsonObject = JsonObject(
        obj + mapOf(
            "endless" to kotlinx.serialization.json.JsonArray(emptyList()),
            "dailyBest" to JsonObject(emptyMap()),
            "dailyStreak" to JsonPrimitive(0),
            "dailyBestStreak" to JsonPrimitive(0),
            "lastDaily" to JsonPrimitive(""),
        ),
    )

    /** Applies migrations vN -> vN+1 until current. Each step only adds/reshapes; it never drops progress. */
    fun migrate(obj: JsonObject): JsonObject {
        var cur = obj
        var v = versionOf(cur)
        while (v < CURRENT_VERSION) {
            cur = when (v) {
                1 -> v1to2(cur)
                2 -> v2to3(cur)
                else -> cur
            }
            v++
            cur = JsonObject(cur + ("version" to JsonPrimitive(v)))
        }
        return cur
    }
}
