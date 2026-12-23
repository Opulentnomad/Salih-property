package qafila.save

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import qafila.sim.Calc
import qafila.state.GameState
import qafila.state.SAVE_VERSION

/** Small header shown in the slot list without decoding the whole state. */
@Serializable
data class SaveHeader(
    val version: Int,
    val seedText: String,
    val caravan: String,
    val difficulty: String,
    val day: Int,
    val seasonDays: Int,
    val gold: Int,
    val netWorth: Int,
    val savedAt: Long,
    val ended: Boolean,
)

@Serializable
data class SaveEnvelope(val format: String = "qafila-save", val header: SaveHeader, val state: GameState)

object SaveCodec {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        allowStructuredMapKeys = true
        classDiscriminator = "type"
    }

    fun header(s: GameState, now: Long) = SaveHeader(
        SAVE_VERSION, s.config.seedText, s.config.caravan, s.config.difficulty.name, s.day, s.seasonDays,
        s.caravan.gold, Calc.netWorth(s), now, s.result != null,
    )

    fun encode(s: GameState, now: Long): String = json.encodeToString(SaveEnvelope.serializer(), SaveEnvelope(header = header(s, now), state = s))

    fun decode(text: String): GameState {
        val root = json.parseToJsonElement(text).jsonObject
        val migrated = migrate(root)
        return json.decodeFromJsonElement(SaveEnvelope.serializer(), migrated).state
    }

    fun decodeHeader(text: String): SaveHeader? = runCatching {
        val root = json.parseToJsonElement(text).jsonObject
        json.decodeFromJsonElement(SaveHeader.serializer(), root["header"]!!)
    }.getOrNull()

    /** Upgrade older save layouts to the current one. */
    fun migrate(root: JsonObject): JsonObject {
        val v = root["header"]?.jsonObject?.get("version")?.jsonPrimitive?.int ?: 1
        require(v <= SAVE_VERSION) { "save from a newer version ($v > $SAVE_VERSION)" }
        // v1 is current; future migrations transform `root` step by step here.
        return root
    }
}
