package qafila.content

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import qafila.core.L
import qafila.model.*

@Serializable
data class Mod(val stat: Stat, val value: Double)

@Serializable
data class GoodDef(
    val id: String,
    val name: L,
    val desc: L,
    val category: GoodCategory,
    val basePrice: Double,
    /** weight per unit (camel carries ~100) */
    val weight: Double,
    /** volume per unit (camel carries ~30) */
    val volume: Double,
    /** reference stock: a market holding exactly this many units prices the good at basePrice */
    val refStock: Double,
    val elasticity: Double = 0.7,
    /** fraction of quantity lost per travel day */
    val perish: Double = 0.0,
    /** breakage factor on rough legs */
    val fragile: Double = 0.0,
    /** faction ids whose towns treat this good as contraband */
    val restrictedBy: List<String> = emptyList(),
    val unlock: String? = null,
    val glyph: String = "",
)

enum class Service(val label: L) {
    MARKET(L("السوق", "Market")),
    WATER(L("الماء", "Water")),
    FOOD(L("المؤونة", "Provisions")),
    REST(L("الاستراحة", "Rest")),
    HIRE(L("الرجال", "Hire Crew")),
    CAMELS(L("سوق الإبل", "Camel Market")),
    OUTFITTER(L("العُدّة", "Outfitter")),
    CONTRACTS(L("العقود", "Contracts")),
    HEALER(L("المداواة", "Healer")),
    MONEYLENDER(L("الصرّاف", "Money-changer")),
    COFFEEHOUSE(L("المقهى", "Coffeehouse")),
}

@Serializable
data class ArchetypeDef(
    val id: String,
    val kind: NodeKind,
    val name: L,
    val biomes: List<Biome>,
    /** goodId -> equilibrium stock multiplier (>1 cheap, produced locally) */
    val produces: Map<String, Double> = emptyMap(),
    /** goodId -> equilibrium stock multiplier (<1 dear, in demand) */
    val consumes: Map<String, Double> = emptyMap(),
    /** goods traded without strong bias */
    val trades: List<String> = emptyList(),
    val services: Set<Service>,
    val waterPrice: Double = 0.3,
    val foodPrice: Double = 1.0,
    val size: Double = 1.0,
    val weight: Double = 10.0,
)

@Serializable
data class PlaceName(val id: String, val name: L, val kinds: Set<NodeKind>, val biomes: Set<Biome> = emptySet())

@Serializable
data class TraitDef(val id: String, val name: L, val desc: L, val mods: List<Mod> = emptyList())

@Serializable
data class CrewDef(
    val id: String,
    val name: L,
    val role: Role,
    val skills: Map<Skill, Int>,
    val wage: Int,
    val hireCost: Int,
    val traits: List<String> = emptyList(),
    val bio: L,
    /** personal story events (CREW trigger), in order */
    val story: List<String> = emptyList(),
    val unlock: String? = null,
    val homeBiomes: Set<Biome> = emptySet(),
    val female: Boolean = false,
)

enum class ItemCategory(val label: L) {
    SADDLE(L("رحال", "Saddlery")),
    WATER(L("قِرَب", "Water Gear")),
    TENT(L("خيام", "Tents")),
    NAVIGATION(L("هداية", "Wayfinding")),
    ARMS(L("سلاح", "Arms")),
    ARMOR(L("دروع", "Protection")),
    MEDICAL(L("دواء", "Medicine")),
    KITCHEN(L("مطبخ", "Kitchen")),
    TRADE(L("تجارة", "Trade Tools")),
    DOCUMENT(L("وثائق", "Documents")),
    ANIMAL(L("رفاق", "Companions")),
    COMFORT(L("سمر", "Comforts")),
    CARGO(L("حفظ", "Cargo Care")),
}

@Serializable
data class ItemDef(
    val id: String,
    val name: L,
    val desc: L,
    val category: ItemCategory,
    val price: Int,
    val weight: Double = 0.0,
    val mods: List<Mod> = emptyList(),
    val tier: Int = 1,
    val unlock: String? = null,
    /** special engine hooks, e.g. "bow" enables Volley, "falcon" enables hunting */
    val tags: Set<String> = emptySet(),
)

enum class EnemyKind(val label: L) {
    RAIDERS(L("غزاة", "Raiders")),
    BEAST(L("وحش", "Beast")),
    TOLL(L("جباة", "Toll-takers")),
    PIRATES(L("قراصنة", "Pirates")),
    THUGS(L("مأجورون", "Hired Thugs")),
    OUTLAWS(L("خارجون", "Outlaws")),
}

enum class IntentType(val label: L) {
    ATTACK(L("هجوم", "Attack")),
    HEAVY_ATTACK(L("هجمة عنيفة", "Heavy Attack")),
    RAID_CARGO(L("نهب الحمولة", "Raid Cargo")),
    MAIM_CAMELS(L("استهداف الإبل", "Target Camels")),
    INTIMIDATE(L("تهديد", "Intimidate")),
    DEMAND(L("مطالبة", "Demand Toll")),
    BRACE(L("تحصّن", "Brace")),
    CALL_HELP(L("استنجاد", "Call for Help")),
    PROWL(L("تربّص", "Prowl")),
}

@Serializable
data class IntentWeight(val type: IntentType, val weight: Double, val power: Double = 1.0)

@Serializable
data class EnemyDef(
    val id: String,
    val name: L,
    val desc: L,
    val kind: EnemyKind,
    val tier: Int,
    val hp: Int,
    val attack: Int,
    val resolve: Int,
    val biomes: Set<Biome> = emptySet(),
    val intents: List<IntentWeight>,
    val bribe: Int,
    val negotiateDifficulty: Int,
    val negotiateSkill: Skill = Skill.TRADE,
    val canNegotiate: Boolean = true,
    val fleeDifficulty: Int,
    val lootGold: Int = 0,
    val victoryRep: Map<String, Int> = emptyMap(),
    val minDay: Int = 0,
    val art: String = "raiders",
    val seaOnly: Boolean = false,
)

enum class FactionKind { TERRITORIAL, GUILD }

@Serializable
data class FactionDef(
    val id: String,
    val name: L,
    val desc: L,
    val kind: FactionKind,
    val color: Long,
    val perks: L,
    /** archetype ids whose towns favour this faction when territories are assigned */
    val seats: List<String> = emptyList(),
)

enum class ContractKind(val label: L) {
    DELIVERY(L("توريد", "Delivery")),
    COURIER(L("بريد", "Courier")),
    PROCURE(L("شراء", "Procurement")),
    ESCORT(L("مرافقة", "Escort")),
    SURVEY(L("استطلاع", "Survey")),
    BOUNTY(L("تأمين درب", "Road Bounty")),
    RELIEF(L("إغاثة", "Relief")),
}

@Serializable
data class ContractTemplate(
    val id: String,
    val kind: ContractKind,
    val title: L,
    val desc: L,
    val factions: List<String> = emptyList(),
    val categories: List<GoodCategory> = emptyList(),
    val goods: List<String> = emptyList(),
    val qtyMin: Int = 0,
    val qtyMax: Int = 0,
    val hopsMin: Int = 1,
    val hopsMax: Int = 4,
    val rewardMul: Double = 1.0,
    val rep: Int = 5,
    val minRep: Int = -100,
    val unlock: String? = null,
    val weight: Double = 10.0,
)

@Serializable
data class AchievementDef(val id: String, val name: L, val desc: L, val renown: Int, val hidden: Boolean = false)

@Serializable
data class CaravanDef(
    val id: String,
    val name: L,
    val desc: L,
    val gold: Int,
    val camels: List<String>,
    val crew: List<String>,
    val items: List<String> = emptyList(),
    val cargo: Map<String, Int> = emptyMap(),
    val water: Int = 30,
    val food: Int = 30,
    val leaderSkills: Map<Skill, Int>,
    val startKinds: List<NodeKind> = listOf(NodeKind.TOWN),
    val startArchetypes: List<String> = emptyList(),
    val mods: List<Mod> = emptyList(),
    val rep: Map<String, Int> = emptyMap(),
    val unlock: String? = null,
    val unlockHint: L = L.EMPTY,
)

@Serializable
data class ModifierDef(
    val id: String,
    val name: L,
    val desc: L,
    val renownPct: Int,
    val mods: List<Mod> = emptyList(),
    val seasonDays: Int = 0,
    val productionMul: Double = 1.0,
    val encounterMul: Double = 1.0,
    val volatility: Double = 1.0,
    val wageMul: Double = 1.0,
    val rivalBoost: Double = 1.0,
    val falseRumors: Double = 0.0,
    val fogOfWar: Boolean = false,
    val stormMul: Double = 1.0,
    val unlock: String? = null,
)

@Serializable
data class CamelBreed(
    val id: String,
    val name: L,
    val desc: L,
    val capacity: Double,
    val volume: Double,
    val speed: Double,
    val hardiness: Double,
    val price: Int,
)

// ---------------------------------------------------------------- events

@Serializable
sealed class Cond {
    @Serializable @SerialName("biome") data class OnBiome(val biomes: Set<Biome>) : Cond()
    @Serializable @SerialName("nodeKind") data class AtNodeKind(val kinds: Set<NodeKind>) : Cond()
    @Serializable @SerialName("season") data class InSeason(val phases: Set<SeasonPhase>) : Cond()
    @Serializable @SerialName("weather") data class WeatherIs(val weathers: Set<Weather>) : Cond()
    @Serializable @SerialName("minDay") data class MinDay(val day: Int) : Cond()
    @Serializable @SerialName("maxDay") data class MaxDay(val day: Int) : Cond()
    @Serializable @SerialName("flag") data class HasFlag(val flag: String) : Cond()
    @Serializable @SerialName("noFlag") data class NoFlag(val flag: String) : Cond()
    @Serializable @SerialName("counter") data class CounterAtLeast(val name: String, val value: Int) : Cond()
    @Serializable @SerialName("good") data class HasGood(val good: String, val qty: Int = 1) : Cond()
    @Serializable @SerialName("goodCat") data class HasCategory(val category: GoodCategory, val qty: Int = 1) : Cond()
    @Serializable @SerialName("anyCargo") data class CargoAtLeast(val units: Int = 1) : Cond()
    @Serializable @SerialName("role") data class HasRole(val role: Role) : Cond()
    @Serializable @SerialName("crew") data class HasCrew(val crew: String) : Cond()
    @Serializable @SerialName("noCrew") data class LacksCrew(val crew: String) : Cond()
    @Serializable @SerialName("crewCount") data class CrewAtLeast(val n: Int) : Cond()
    @Serializable @SerialName("item") data class HasItem(val item: String) : Cond()
    @Serializable @SerialName("noItem") data class LacksItem(val item: String) : Cond()
    @Serializable @SerialName("gold") data class GoldAtLeast(val gold: Int) : Cond()
    @Serializable @SerialName("debt") data class DebtAtLeast(val debt: Int) : Cond()
    @Serializable @SerialName("waterBelow") data class WaterBelow(val units: Int) : Cond()
    @Serializable @SerialName("water") data class WaterAtLeast(val units: Int) : Cond()
    @Serializable @SerialName("food") data class FoodAtLeast(val units: Int) : Cond()
    @Serializable @SerialName("foodBelow") data class FoodBelow(val units: Int) : Cond()
    @Serializable @SerialName("moraleBelow") data class MoraleBelow(val value: Int) : Cond()
    @Serializable @SerialName("morale") data class MoraleAtLeast(val value: Int) : Cond()
    @Serializable @SerialName("rep") data class RepAtLeast(val faction: String, val value: Int) : Cond()
    @Serializable @SerialName("repBelow") data class RepBelow(val faction: String, val value: Int) : Cond()
    @Serializable @SerialName("camels") data class CamelsAtLeast(val n: Int) : Cond()
    @Serializable @SerialName("skill") data class SkillAtLeast(val skill: Skill, val value: Int) : Cond()
    @Serializable @SerialName("rivalNear") data object RivalNear : Cond()
    @Serializable @SerialName("danger") data class DangerAtLeast(val value: Int) : Cond()
    @Serializable @SerialName("modifier") data class HasModifier(val modifier: String) : Cond()
    @Serializable @SerialName("caravan") data class StartedAs(val caravan: String) : Cond()
    @Serializable @SerialName("contract") data object HasContract : Cond()
    @Serializable @SerialName("territory") data class InTerritory(val faction: String) : Cond()
    @Serializable @SerialName("wounded") data object AnyWounded : Cond()
    @Serializable @SerialName("anyOf") data class AnyOf(val conds: List<Cond>) : Cond()
    @Serializable @SerialName("not") data class Not(val cond: Cond) : Cond()
    @Serializable @SerialName("chance") data class Chance(val p: Double) : Cond()
}

@Serializable
sealed class Effect {
    @Serializable @SerialName("gold") data class Gold(val amount: Int) : Effect()
    @Serializable @SerialName("goldPct") data class GoldPct(val pct: Int) : Effect()
    @Serializable @SerialName("good") data class Good(val good: String, val qty: Int) : Effect()
    @Serializable @SerialName("goodCat") data class GoodCat(val category: GoodCategory, val qty: Int) : Effect()
    @Serializable @SerialName("loseCargoPct") data class LoseCargoPct(val pct: Int) : Effect()
    @Serializable @SerialName("water") data class Water(val units: Int) : Effect()
    @Serializable @SerialName("food") data class Food(val units: Int) : Effect()
    @Serializable @SerialName("morale") data class Morale(val amount: Int) : Effect()
    @Serializable @SerialName("actorMorale") data class ActorMorale(val amount: Int) : Effect()
    @Serializable @SerialName("health") data class Health(val amount: Int) : Effect()
    @Serializable @SerialName("actorHealth") data class ActorHealth(val amount: Int) : Effect()
    @Serializable @SerialName("injure") data class Injure(val days: Int) : Effect()
    @Serializable @SerialName("camelHealth") data class CamelHealth(val amount: Int) : Effect()
    @Serializable @SerialName("camels") data class Camels(val n: Int, val breed: String = "") : Effect()
    @Serializable @SerialName("rep") data class Rep(val faction: String, val amount: Int) : Effect()
    @Serializable @SerialName("repLocal") data class RepLocal(val amount: Int) : Effect()
    @Serializable @SerialName("setFlag") data class SetFlag(val flag: String) : Effect()
    @Serializable @SerialName("clearFlag") data class ClearFlag(val flag: String) : Effect()
    @Serializable @SerialName("counter") data class Counter(val name: String, val delta: Int) : Effect()
    @Serializable @SerialName("chain") data class Chain(val event: String, val delayDays: Int = 0) : Effect()
    @Serializable @SerialName("encounter") data class Encounter(val enemy: String) : Effect()
    @Serializable @SerialName("days") data class Days(val n: Int) : Effect()
    @Serializable @SerialName("reveal") data class Reveal(val n: Int) : Effect()
    @Serializable @SerialName("rumor") data class Rumor(val category: GoodCategory? = null, val up: Boolean = true) : Effect()
    @Serializable @SerialName("itemGain") data class ItemGain(val item: String) : Effect()
    @Serializable @SerialName("itemLose") data class ItemLose(val item: String) : Effect()
    @Serializable @SerialName("recruit") data class Recruit(val crew: String) : Effect()
    @Serializable @SerialName("actorLeaves") data object ActorLeaves : Effect()
    @Serializable @SerialName("actorSkill") data class ActorSkill(val skill: Skill, val amount: Int = 1) : Effect()
    @Serializable @SerialName("priceShock") data class PriceShock(val category: GoodCategory, val mul: Double, val days: Int) : Effect()
    @Serializable @SerialName("contract") data class OfferContract(val template: String) : Effect()
    @Serializable @SerialName("debt") data class Debt(val amount: Int) : Effect()
    @Serializable @SerialName("healAll") data object HealAll : Effect()
    @Serializable @SerialName("renown") data class Renown(val amount: Int) : Effect()
    /** confiscate all contraband for the local faction and fine a % of its value */
    @Serializable @SerialName("confiscate") data class Confiscate(val finePct: Int) : Effect()
    /** pay a % of the contraband's value (bribe); confiscation if gold is short */
    @Serializable @SerialName("payContraband") data class PayContraband(val pct: Int) : Effect()
}

@Serializable
data class Outcome(val text: L, val effects: List<Effect> = emptyList())

@Serializable
data class Check(val skill: Skill, val difficulty: Int)

@Serializable
data class ChoiceDef(
    val label: L,
    val requires: List<Cond> = emptyList(),
    val hiddenIfLocked: Boolean = false,
    val check: Check? = null,
    val success: Outcome,
    val failure: Outcome? = null,
)

@Serializable
data class EventDef(
    val id: String,
    val trigger: Trigger,
    val title: L,
    val text: L,
    val conds: List<Cond> = emptyList(),
    val weight: Double = 10.0,
    val once: Boolean = true,
    val actorRole: Role? = null,
    val crew: String? = null,
    val art: String = "desert",
    val choices: List<ChoiceDef>,
)

enum class TutorialGoal {
    CONTINUE, OPEN_MARKET, BUY_ANY, BUY_WATER, CLOSE_SCREEN, OPEN_CARAVAN, OPEN_CONTRACTS, ACCEPT_CONTRACT,
    SELECT_ROUTE, TRAVEL, RESOLVE_EVENT, ARRIVE, SELL_ANY, DELIVER_CONTRACT, REST, OPEN_JOURNAL, WIN_ENCOUNTER_OR_EXIT, HIRE_OR_SKIP,
    OPEN_HALL, BUY_CAMEL, ARRIVE_AGAIN,
}

@Serializable
data class TutorialStep(val id: String, val text: L, val anchor: String, val goal: TutorialGoal)
