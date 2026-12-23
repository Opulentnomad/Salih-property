package qafila.content

import qafila.content.base.*
import qafila.content.data.*
import qafila.content.events.ALL_EVENTS

class ContentDb(
    val goods: List<GoodDef>,
    val archetypes: List<ArchetypeDef>,
    val places: List<PlaceName>,
    val factions: List<FactionDef>,
    val breeds: List<CamelBreed>,
    val traits: List<TraitDef>,
    val crew: List<CrewDef>,
    val items: List<ItemDef>,
    val enemies: List<EnemyDef>,
    val contracts: List<ContractTemplate>,
    val achievements: List<AchievementDef>,
    val caravans: List<CaravanDef>,
    val modifiers: List<ModifierDef>,
    val events: List<EventDef>,
    val tutorial: List<TutorialStep>,
) {
    val goodById = goods.associateBy { it.id }
    val archetypeById = archetypes.associateBy { it.id }
    val placeById = places.associateBy { it.id }
    val factionById = factions.associateBy { it.id }
    val breedById = breeds.associateBy { it.id }
    val traitById = traits.associateBy { it.id }
    val crewById = crew.associateBy { it.id }
    val itemById = items.associateBy { it.id }
    val enemyById = enemies.associateBy { it.id }
    val contractById = contracts.associateBy { it.id }
    val achievementById = achievements.associateBy { it.id }
    val caravanById = caravans.associateBy { it.id }
    val modifierById = modifiers.associateBy { it.id }
    val eventById = events.associateBy { it.id }
    val eventsByTrigger = events.groupBy { it.trigger }

    fun good(id: String) = goodById[id] ?: error("unknown good $id")
    fun archetype(id: String) = archetypeById[id] ?: error("unknown archetype $id")
    fun place(id: String) = placeById[id] ?: error("unknown place $id")
    fun faction(id: String) = factionById[id] ?: error("unknown faction $id")
    fun breed(id: String) = breedById[id] ?: error("unknown breed $id")
    fun crewDef(id: String) = crewById[id] ?: error("unknown crew $id")
    fun item(id: String) = itemById[id] ?: error("unknown item $id")
    fun enemy(id: String) = enemyById[id] ?: error("unknown enemy $id")
    fun contract(id: String) = contractById[id] ?: error("unknown contract $id")
    fun caravan(id: String) = caravanById[id] ?: error("unknown caravan $id")
    fun modifier(id: String) = modifierById[id] ?: error("unknown modifier $id")
    fun event(id: String) = eventById[id] ?: error("unknown event $id")

    /** Merges a mod pack: new goods/crew/items/enemies/events, and market hints that place new goods in towns. */
    fun withExtra(extra: ContentPack): ContentDb {
        val arch = archetypes.map { a ->
            val hints = extra.archetypeGoods[a.id] ?: return@map a
            a.copy(
                produces = a.produces + hints.filterValues { it > 1.0 },
                consumes = a.consumes + hints.filterValues { it < 1.0 },
                trades = a.trades + hints.filterValues { it == 1.0 }.keys,
            )
        }
        return ContentDb(
            goods + extra.goods, arch, places, factions, breeds, traits, crew + extra.crew, items + extra.items,
            enemies + extra.enemies, contracts, achievements, caravans, modifiers, events + extra.events, tutorial,
        )
    }
}

/** Additive content pack (used by mods). */
@kotlinx.serialization.Serializable
class ContentPack(
    val id: String,
    val name: String = id,
    val version: Int = 1,
    val goods: List<GoodDef> = emptyList(),
    val crew: List<CrewDef> = emptyList(),
    val items: List<ItemDef> = emptyList(),
    val enemies: List<EnemyDef> = emptyList(),
    val events: List<EventDef> = emptyList(),
    /** archetype id -> (good id -> equilibrium multiplier: >1 produced there, <1 in demand, =1 traded) */
    val archetypeGoods: Map<String, Map<String, Double>> = emptyMap(),
    val author: String = "",
    val description: String = "",
)

object Content {
    val base: ContentDb by lazy {
        ContentDb(
            goods = GOODS,
            archetypes = ARCHETYPES,
            places = PLACES,
            factions = FACTIONS,
            breeds = BREEDS,
            traits = TRAITS,
            crew = CREW,
            items = ITEMS,
            enemies = ENEMIES,
            contracts = CONTRACT_TEMPLATES,
            achievements = ACHIEVEMENTS,
            caravans = CARAVANS,
            modifiers = MODIFIERS,
            events = ALL_EVENTS,
            tutorial = TUTORIAL,
        )
    }
    private var override: ContentDb? = null
    val db: ContentDb get() = override ?: base
    fun install(db: ContentDb?) { override = db }
}
