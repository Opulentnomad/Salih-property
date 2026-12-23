package qafila.state

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import qafila.content.ContractKind
import qafila.content.IntentType
import qafila.core.L
import qafila.core.Rng
import qafila.model.*

const val SAVE_VERSION = 1

@Serializable
data class RunConfig(
    val seed: Long,
    val seedText: String,
    val difficulty: Difficulty,
    val caravan: String,
    val modifiers: List<String> = emptyList(),
    val daily: Boolean = false,
    val tutorial: Boolean = false,
    val nodeTarget: Int = 50,
    val region: String = "peninsula",
    /** New Game+ rank (0 = normal); each rank hardens the season and applies the chosen legacies */
    val legacyRank: Int = 0,
    val legacies: List<String> = emptyList(),
    /** challenge-ladder rung id, if this season is a challenge */
    val challenge: String? = null,
    /** content packs active when the season began (needed to load it again) */
    val mods: List<String> = emptyList(),
)

enum class CoastSide { WEST, EAST, SOUTH }

@Serializable
class MapNode(
    val id: Int,
    val x: Double,
    val y: Double,
    val kind: NodeKind,
    val archetype: String,
    val biome: Biome,
    val nameId: String,
    var faction: String? = null,
    var known: Boolean = false,
    var visited: Boolean = false,
)

@Serializable
class Route(
    val id: Int,
    val a: Int,
    val b: Int,
    val length: Double,
    val biome: Biome,
    val danger: Int,
    var known: Boolean = false,
    /** sailed by dhow between ports, islands and pearl banks */
    val sea: Boolean = false,
) {
    fun other(n: Int) = if (n == a) b else a
}

@Serializable
class WorldMap(
    val width: Double,
    val height: Double,
    val coast: CoastSide,
    val nodes: List<MapNode>,
    val routes: List<Route>,
    val greatMarket: Int,
    val start: Int,
    /** seed of the terrain field (renderer reconstructs biomes from it) */
    val geoSeed: Long = 0L,
    /** extra sea width (Pearl Coast) */
    val seaBoost: Double = 0.0,
) {
    @Transient
    private var adj: List<List<Route>>? = null

    fun routesFrom(node: Int): List<Route> {
        val a = adj ?: buildAdj().also { adj = it }
        return a[node]
    }

    private fun buildAdj(): List<List<Route>> {
        val lists = List(nodes.size) { mutableListOf<Route>() }
        for (r in routes) { lists[r.a].add(r); lists[r.b].add(r) }
        return lists
    }

    fun route(id: Int) = routes[id]
    fun node(id: Int) = nodes[id]

    /** BFS hop distances from a node. */
    fun hops(from: Int): IntArray {
        val d = IntArray(nodes.size) { -1 }
        val q = ArrayDeque<Int>()
        d[from] = 0; q.add(from)
        while (q.isNotEmpty()) {
            val n = q.removeFirst()
            for (r in routesFrom(n)) {
                val o = r.other(n)
                if (d[o] < 0) { d[o] = d[n] + 1; q.add(o) }
            }
        }
        return d
    }

    /** Dijkstra over route length. */
    fun distances(from: Int): DoubleArray {
        val d = DoubleArray(nodes.size) { Double.MAX_VALUE }
        val done = BooleanArray(nodes.size)
        d[from] = 0.0
        repeat(nodes.size) {
            var best = -1
            var bd = Double.MAX_VALUE
            for (i in nodes.indices) if (!done[i] && d[i] < bd) { bd = d[i]; best = i }
            if (best < 0) return d
            done[best] = true
            for (r in routesFrom(best)) {
                val o = r.other(best)
                val nd = bd + r.length / r.biome.speed
                if (nd < d[o]) d[o] = nd
            }
        }
        return d
    }

    /** Shortest path (node ids, inclusive) weighted by travel effort. */
    fun path(from: Int, to: Int): List<Int> {
        val d = DoubleArray(nodes.size) { Double.MAX_VALUE }
        val prev = IntArray(nodes.size) { -1 }
        val done = BooleanArray(nodes.size)
        d[from] = 0.0
        while (true) {
            var best = -1
            var bd = Double.MAX_VALUE
            for (i in nodes.indices) if (!done[i] && d[i] < bd) { bd = d[i]; best = i }
            if (best < 0 || best == to) break
            done[best] = true
            for (r in routesFrom(best)) {
                val o = r.other(best)
                val nd = bd + r.length / r.biome.speed
                if (nd < d[o]) { d[o] = nd; prev[o] = best }
            }
        }
        if (from != to && prev[to] < 0) return emptyList()
        val out = ArrayList<Int>()
        var c = to
        while (c >= 0) { out.add(c); if (c == from) break; c = prev[c] }
        out.reverse()
        return out
    }

    fun routeBetween(a: Int, b: Int): Route? = routesFrom(a).firstOrNull { it.other(a) == b }
}

@Serializable
class Camel(val id: Int, val breed: String, val nameIdx: Int, var health: Double = 100.0)

@Serializable
class CrewMember(
    val id: String,
    var morale: Double = 70.0,
    var health: Double = 100.0,
    var wounded: Int = 0,
    val skillBonus: MutableMap<Skill, Int> = mutableMapOf(),
    var joinedDay: Int = 0,
    var storyStage: Int = 0,
    var unpaid: Int = 0,
)

@Serializable
class CargoLot(
    var qty: Int,
    var cost: Double,
    var decay: Double = 0.0,
    /** courier parcels belong to a contract and cannot be sold */
    val contract: Int = -1,
)

@Serializable
class Caravan(
    var node: Int,
    var gold: Int,
    val leaderSkills: Map<Skill, Int>,
    var debt: Int = 0,
    val cargo: MutableMap<String, CargoLot> = linkedMapOf(),
    val camels: MutableList<Camel> = mutableListOf(),
    val crew: MutableList<CrewMember> = mutableListOf(),
    val items: MutableList<String> = mutableListOf(),
    var water: Double = 30.0,
    var food: Double = 30.0,
    var nextCamelId: Int = 1,
    var thirstDays: Int = 0,
    var hungerDays: Int = 0,
    var leaderHealth: Double = 100.0,
    var lastWageDay: Int = 0,
)

@Serializable
class MarketGood(val good: String, var stock: Double, val eq: Double, var shockMul: Double = 1.0, var shockDays: Int = 0)

@Serializable
class Market(
    val node: Int,
    val goods: MutableList<MarketGood>,
    var waterPrice: Double,
    var foodPrice: Double,
    val camelsForSale: MutableList<String> = mutableListOf(),
    val itemsForSale: MutableList<String> = mutableListOf(),
    val crewForHire: MutableList<String> = mutableListOf(),
    var restockDay: Int = 0,
) {
    fun find(good: String): MarketGood? = goods.firstOrNull { it.good == good }
}

enum class KnowledgeSource { VISITED, RUMOR, SCOUT }

@Serializable
class PriceSnapshot(val day: Int, val buy: Map<String, Int>, val sell: Map<String, Int>, val source: KnowledgeSource)

@Serializable
class Rumor(
    val id: Int,
    val node: Int,
    val good: String,
    val up: Boolean,
    val mul: Double,
    val startDay: Int,
    val endDay: Int,
    val reliable: Boolean,
    val heardDay: Int,
    val credibility: Int,
)

enum class ContractStatus { OFFERED, ACTIVE, DONE, FAILED, TAKEN_BY_RIVAL, EXPIRED }

@Serializable
class Contract(
    val id: Int,
    val template: String,
    val kind: ContractKind,
    val issuer: Int,
    val target: Int,
    val good: String? = null,
    val qty: Int = 0,
    var delivered: Int = 0,
    val deadline: Int,
    val reward: Int,
    val rep: Int,
    val faction: String? = null,
    var status: ContractStatus = ContractStatus.OFFERED,
    val enemy: String? = null,
    var progress: Int = 0,
)

@Serializable
class GrandContract(
    val target: Int,
    val goods: Map<String, Int>,
    val fee: Int,
    val reward: Int,
    val delivered: MutableMap<String, Int> = linkedMapOf(),
    var feePaid: Boolean = false,
    var rivalFirst: Boolean = false,
)

@Serializable
class RivalState(
    val nameIdx: Int,
    var node: Int,
    var gold: Int,
    var capacity: Double,
    var speed: Double,
    val cargo: MutableMap<String, Int> = linkedMapOf(),
    val costBasis: MutableMap<String, Double> = linkedMapOf(),
    var route: Int = -1,
    var dest: Int = -1,
    var progress: Double = 0.0,
    var restDays: Int = 0,
    val grandDelivered: MutableMap<String, Int> = linkedMapOf(),
    var finished: Boolean = false,
    var finishedDay: Int = -1,
    var tradesMade: Int = 0,
    var profit: Double = 0.0,
    var mood: Int = 0,
)

@Serializable
class Journey(
    val route: Int,
    val from: Int,
    val to: Int,
    var progress: Double = 0.0,
    var days: Int = 0,
    var events: Int = 0,
    var encounterRolled: Boolean = false,
)

enum class LogKind { INFO, TRADE, TRAVEL, EVENT, COMBAT, WARN, GOOD, CONTRACT }

@Serializable
class LogEntry(val day: Int, val text: L, val kind: LogKind = LogKind.INFO)

@Serializable
class Scheduled(val event: String, val day: Int, val actor: String? = null)

@Serializable
class EventInstance(
    val event: String,
    val actor: String? = null,
    var chosen: Int = -1,
    var success: Boolean = true,
    var outcomeText: L? = null,
    var effectsSummary: MutableList<L> = mutableListOf(),
    val node: Int,
    var followEncounter: String? = null,
)

@Serializable
class Encounter(
    val enemy: String,
    var hp: Double,
    val maxHp: Double,
    var resolve: Double,
    val maxResolve: Double,
    var intent: IntentType,
    var intentPower: Double,
    var round: Int = 1,
    val cooldowns: MutableMap<String, Int> = linkedMapOf(),
    var braced: Boolean = false,
    var guardBraced: Double = 0.0,
    var feinted: Boolean = false,
    var anger: Int = 0,
    var negotiateTries: Int = 0,
    val log: MutableList<L> = mutableListOf(),
    var finished: Boolean = false,
    var outcome: EncounterOutcome? = null,
    val lootSummary: MutableList<L> = mutableListOf(),
    val atSea: Boolean = false,
)

enum class EncounterOutcome { VICTORY, NEGOTIATED, BRIBED, FLED, SURRENDERED, DEFEATED, ENEMY_FLED }

enum class Phase { AT_NODE, TRAVELING, EVENT, ENCOUNTER, ENDED }

enum class EndReason(val label: L, val victory: Boolean) {
    GRAND_CONTRACT(L("أُنجز العقد الكبير", "Grand contract fulfilled"), true),
    SEASON_OVER(L("انقضى الموسم", "The season ended"), false),
    BANKRUPT(L("أفلست القافلة", "Bankruptcy"), false),
    THIRST(L("هلكت القافلة عطشًا", "Lost to thirst"), false),
    STARVATION(L("هلكت القافلة جوعًا", "Lost to hunger"), false),
    CARAVAN_LOST(L("ضاعت القافلة", "The caravan was lost"), false),
    FELL_IN_BATTLE(L("سقط سيّد القافلة في القتال", "The caravan master fell in battle"), false),
    ABANDONED(L("تخلّيت عن الموسم", "Season abandoned"), false),
}

@Serializable
class RunResult(
    val reason: EndReason,
    val day: Int,
    val score: Int,
    val netWorth: Int,
    val renown: Int,
    val beatRival: Boolean,
    val achievements: List<String> = emptyList(),
)

@Serializable
class RunStats(
    var bought: Int = 0,
    var sold: Int = 0,
    var spent: Double = 0.0,
    var earned: Double = 0.0,
    var tradeProfit: Double = 0.0,
    var distance: Double = 0.0,
    var legs: Int = 0,
    var events: Int = 0,
    var encounters: Int = 0,
    var victories: Int = 0,
    var negotiated: Int = 0,
    var bribed: Int = 0,
    var fled: Int = 0,
    var surrendered: Int = 0,
    var defeats: Int = 0,
    var contractsDone: Int = 0,
    var contractsFailed: Int = 0,
    var maxGold: Int = 0,
    var maxNetWorth: Int = 0,
    var crewLost: Int = 0,
    var camelsLost: Int = 0,
    var smuggled: Int = 0,
    var confiscations: Int = 0,
    var restDays: Int = 0,
    var thirstDays: Int = 0,
    val goodProfit: MutableMap<String, Double> = linkedMapOf(),
    val routeUse: MutableMap<Int, Int> = linkedMapOf(),
    val choices: MutableList<String> = mutableListOf(),
    val visited: MutableSet<Int> = linkedSetOf(),
    var hostVisits: Int = 0,
)

@Serializable
class GameState(
    val version: Int = SAVE_VERSION,
    val config: RunConfig,
    val map: WorldMap,
    val caravan: Caravan,
    val markets: MutableMap<Int, Market>,
    val reputation: MutableMap<String, Int>,
    val grand: GrandContract,
    val rival: RivalState,
    val seasonDays: Int,
    var day: Int = 0,
    var phase: Phase = Phase.AT_NODE,
    var journey: Journey? = null,
    var event: EventInstance? = null,
    var encounter: Encounter? = null,
    var result: RunResult? = null,
    val contracts: MutableList<Contract> = mutableListOf(),
    val rumors: MutableList<Rumor> = mutableListOf(),
    val knownPrices: MutableMap<Int, PriceSnapshot> = linkedMapOf(),
    val weather: MutableMap<Biome, Weather> = linkedMapOf(),
    val flags: MutableSet<String> = linkedSetOf(),
    val counters: MutableMap<String, Int> = linkedMapOf(),
    val seenEvents: MutableSet<String> = linkedSetOf(),
    val scheduled: MutableList<Scheduled> = mutableListOf(),
    val log: MutableList<LogEntry> = mutableListOf(),
    val stats: RunStats = RunStats(),
    val rngWorld: Rng,
    val rngEvents: Rng,
    val rngCombat: Rng,
    var nextId: Int = 1,
    var restedHere: Int = 0,
    var tutorialStep: Int = 0,
    var turn: Int = 0,
) {
    fun newId(): Int = nextId++

    val node: MapNode get() = map.nodes[caravan.node]

    fun seasonPhase(d: Int = day): SeasonPhase {
        val q = seasonDays / 4.0
        return when {
            d < q -> SeasonPhase.WASM
            d < 2 * q -> SeasonPhase.WINTER
            d < 3 * q -> SeasonPhase.SPRING
            else -> SeasonPhase.QAYZ
        }
    }

    fun log(text: L, kind: LogKind = LogKind.INFO) {
        log.add(LogEntry(day, text, kind))
        if (log.size > 400) log.removeAt(0)
    }

    fun flag(f: String) = f in flags
    fun counter(name: String) = counters[name] ?: 0
}
