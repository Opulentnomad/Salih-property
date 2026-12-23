package qafila.mods

import kotlinx.serialization.json.Json
import qafila.content.Content
import qafila.content.ContentDb
import qafila.content.ContentPack
import qafila.content.ContentValidator

/** Loads and validates JSON content packs (see docs/MODDING.md). */
object ModLoader {
    val json = Json { ignoreUnknownKeys = false; classDiscriminator = "type"; prettyPrint = true; encodeDefaults = false }

    class Result(val pack: ContentPack?, val errors: List<String>) {
        val ok get() = pack != null && errors.isEmpty()
    }

    fun parse(text: String): Result = try {
        val pack = json.decodeFromString(ContentPack.serializer(), text)
        Result(pack, validate(pack))
    } catch (e: Exception) {
        Result(null, listOf("JSON error: ${e.message?.lineSequence()?.firstOrNull() ?: e::class.simpleName}"))
    }

    /** Pack-level rules plus the full content validator on base + pack. */
    fun validate(pack: ContentPack, base: ContentDb = Content.base): List<String> {
        val errs = mutableListOf<String>()
        if (!Regex("[a-z0-9_]{3,40}").matches(pack.id)) errs += "pack id must be 3–40 chars of a–z, 0–9, _"
        val baseIds = buildSet {
            addAll(base.goods.map { it.id }); addAll(base.events.map { it.id }); addAll(base.items.map { it.id })
            addAll(base.enemies.map { it.id }); addAll(base.crew.map { it.id })
        }
        for (id in pack.goods.map { it.id } + pack.events.map { it.id } + pack.items.map { it.id } + pack.enemies.map { it.id } + pack.crew.map { it.id })
            if (id in baseIds) errs += "id '$id' collides with base content (prefix your ids, e.g. ${pack.id}_...)"
        for ((arch, goods) in pack.archetypeGoods) {
            if (base.archetypeById[arch] == null) errs += "archetypeGoods: unknown archetype '$arch'"
            for ((g, mul) in goods) {
                if (pack.goods.none { it.id == g } && base.goodById[g] == null) errs += "archetypeGoods: unknown good '$g'"
                if (mul <= 0.0 || mul > 5.0) errs += "archetypeGoods: multiplier for '$g' must be in (0, 5]"
            }
        }
        if (errs.isNotEmpty()) return errs
        return ContentValidator.validate(base.withExtra(pack)).map { "content: $it" }
    }

    fun merge(packs: List<ContentPack>, base: ContentDb = Content.base): ContentDb = packs.fold(base) { db, p -> db.withExtra(p) }

    fun encode(pack: ContentPack): String = json.encodeToString(ContentPack.serializer(), pack)
}
