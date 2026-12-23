package qafila.dsl

import qafila.content.*
import qafila.core.L
import qafila.model.*

/**
 * Authoring DSL for narrative events. Example:
 *
 * event("dune_wall", Trigger.TRAVEL) {
 *     title("جدار من رمل", "A Wall of Sand")
 *     text("...", "...")
 *     cond(biome(Biome.SAND))
 *     choice("نحتمي خلف الكثيب", "Shelter behind the dune") {
 *         check(Skill.NAVIGATION, 3)
 *         success("...", "...") { days(1) }
 *         failure("...", "...") { days(2); water(-4) }
 *     }
 * }
 */
@DslMarker
annotation class QafilaDsl

@QafilaDsl
class EventBuilder(private val id: String, private val trigger: Trigger) {
    private var title = L.EMPTY
    private var text = L.EMPTY
    private val conds = mutableListOf<Cond>()
    private val choices = mutableListOf<ChoiceDef>()
    var weight = 10.0
    var once = true
    var actor: Role? = null
    var crew: String? = null
    var art = "desert"

    fun title(ar: String, en: String) { title = L(ar, en) }
    fun text(ar: String, en: String) { text = L(ar, en) }
    fun cond(vararg c: Cond) { conds.addAll(c) }
    fun choice(ar: String, en: String, block: ChoiceBuilder.() -> Unit) {
        choices.add(ChoiceBuilder(L(ar, en)).apply(block).build(id, choices.size))
    }

    fun build(): EventDef {
        require(choices.isNotEmpty()) { "event $id has no choices" }
        return EventDef(id, trigger, title, text, conds.toList(), weight, once, actor, crew, art, choices.toList())
    }
}

@QafilaDsl
class ChoiceBuilder(private val label: L) {
    private val requires = mutableListOf<Cond>()
    private var hidden = false
    private var check: Check? = null
    private var success: Outcome? = null
    private var failure: Outcome? = null

    fun requires(vararg c: Cond) { requires.addAll(c) }
    fun hiddenIfLocked() { hidden = true }
    fun check(skill: Skill, difficulty: Int) { check = Check(skill, difficulty) }
    fun success(ar: String, en: String, block: EffectsBuilder.() -> Unit = {}) {
        success = Outcome(L(ar, en), EffectsBuilder().apply(block).effects)
    }
    /** Alias of [success] for choices without a skill check. */
    fun outcome(ar: String, en: String, block: EffectsBuilder.() -> Unit = {}) = success(ar, en, block)
    fun failure(ar: String, en: String, block: EffectsBuilder.() -> Unit = {}) {
        failure = Outcome(L(ar, en), EffectsBuilder().apply(block).effects)
    }

    fun build(eventId: String, index: Int): ChoiceDef {
        val s = requireNotNull(success) { "event $eventId choice $index has no outcome" }
        require(check == null || failure != null) { "event $eventId choice $index has a check but no failure outcome" }
        return ChoiceDef(label, requires.toList(), hidden, check, s, failure)
    }
}

@QafilaDsl
class EffectsBuilder {
    val effects = mutableListOf<Effect>()
    fun gold(n: Int) { effects += Effect.Gold(n) }
    fun goldPct(pct: Int) { effects += Effect.GoldPct(pct) }
    fun good(id: String, qty: Int) { effects += Effect.Good(id, qty) }
    fun goodCat(cat: GoodCategory, qty: Int) { effects += Effect.GoodCat(cat, qty) }
    fun loseCargoPct(pct: Int) { effects += Effect.LoseCargoPct(pct) }
    fun water(n: Int) { effects += Effect.Water(n) }
    fun food(n: Int) { effects += Effect.Food(n) }
    fun morale(n: Int) { effects += Effect.Morale(n) }
    fun actorMorale(n: Int) { effects += Effect.ActorMorale(n) }
    fun health(n: Int) { effects += Effect.Health(n) }
    fun actorHealth(n: Int) { effects += Effect.ActorHealth(n) }
    fun injure(days: Int) { effects += Effect.Injure(days) }
    fun camelHealth(n: Int) { effects += Effect.CamelHealth(n) }
    fun camels(n: Int, breed: String = "") { effects += Effect.Camels(n, breed) }
    fun rep(faction: String, n: Int) { effects += Effect.Rep(faction, n) }
    fun repLocal(n: Int) { effects += Effect.RepLocal(n) }
    fun flag(f: String) { effects += Effect.SetFlag(f) }
    fun clearFlag(f: String) { effects += Effect.ClearFlag(f) }
    fun counter(name: String, delta: Int = 1) { effects += Effect.Counter(name, delta) }
    fun chain(event: String, delayDays: Int = 0) { effects += Effect.Chain(event, delayDays) }
    fun encounter(enemy: String) { effects += Effect.Encounter(enemy) }
    fun days(n: Int) { effects += Effect.Days(n) }
    fun reveal(n: Int) { effects += Effect.Reveal(n) }
    fun rumor(cat: GoodCategory? = null, up: Boolean = true) { effects += Effect.Rumor(cat, up) }
    fun item(id: String) { effects += Effect.ItemGain(id) }
    fun loseItem(id: String) { effects += Effect.ItemLose(id) }
    fun recruit(crew: String) { effects += Effect.Recruit(crew) }
    fun actorLeaves() { effects += Effect.ActorLeaves }
    fun actorSkill(skill: Skill, n: Int = 1) { effects += Effect.ActorSkill(skill, n) }
    fun priceShock(cat: GoodCategory, mul: Double, days: Int) { effects += Effect.PriceShock(cat, mul, days) }
    fun offerContract(template: String) { effects += Effect.OfferContract(template) }
    fun debt(n: Int) { effects += Effect.Debt(n) }
    fun healAll() { effects += Effect.HealAll }
    fun renown(n: Int) { effects += Effect.Renown(n) }
    fun confiscate(finePct: Int) { effects += Effect.Confiscate(finePct) }
    fun payContraband(pct: Int) { effects += Effect.PayContraband(pct) }
}

fun event(id: String, trigger: Trigger, block: EventBuilder.() -> Unit): EventDef =
    EventBuilder(id, trigger).apply(block).build()

// ---- condition helpers
fun biome(vararg b: Biome): Cond = Cond.OnBiome(b.toSet())
fun nodeKind(vararg k: NodeKind): Cond = Cond.AtNodeKind(k.toSet())
fun season(vararg s: SeasonPhase): Cond = Cond.InSeason(s.toSet())
fun weather(vararg w: Weather): Cond = Cond.WeatherIs(w.toSet())
fun minDay(d: Int): Cond = Cond.MinDay(d)
fun maxDay(d: Int): Cond = Cond.MaxDay(d)
fun flag(f: String): Cond = Cond.HasFlag(f)
fun noFlag(f: String): Cond = Cond.NoFlag(f)
fun counterAtLeast(name: String, v: Int): Cond = Cond.CounterAtLeast(name, v)
fun hasGood(id: String, qty: Int = 1): Cond = Cond.HasGood(id, qty)
fun hasCategory(cat: GoodCategory, qty: Int = 1): Cond = Cond.HasCategory(cat, qty)
fun cargoAtLeast(units: Int = 1): Cond = Cond.CargoAtLeast(units)
fun role(r: Role): Cond = Cond.HasRole(r)
fun crew(id: String): Cond = Cond.HasCrew(id)
fun lacksCrew(id: String): Cond = Cond.LacksCrew(id)
fun crewAtLeast(n: Int): Cond = Cond.CrewAtLeast(n)
fun item(id: String): Cond = Cond.HasItem(id)
fun lacksItem(id: String): Cond = Cond.LacksItem(id)
fun gold(n: Int): Cond = Cond.GoldAtLeast(n)
fun debtAtLeast(n: Int): Cond = Cond.DebtAtLeast(n)
fun waterBelow(n: Int): Cond = Cond.WaterBelow(n)
fun waterAtLeast(n: Int): Cond = Cond.WaterAtLeast(n)
fun foodAtLeast(n: Int): Cond = Cond.FoodAtLeast(n)
fun foodBelow(n: Int): Cond = Cond.FoodBelow(n)
fun moraleBelow(n: Int): Cond = Cond.MoraleBelow(n)
fun moraleAtLeast(n: Int): Cond = Cond.MoraleAtLeast(n)
fun rep(faction: String, n: Int): Cond = Cond.RepAtLeast(faction, n)
fun repBelow(faction: String, n: Int): Cond = Cond.RepBelow(faction, n)
fun camelsAtLeast(n: Int): Cond = Cond.CamelsAtLeast(n)
fun skill(s: Skill, n: Int): Cond = Cond.SkillAtLeast(s, n)
fun rivalNear(): Cond = Cond.RivalNear
fun danger(n: Int): Cond = Cond.DangerAtLeast(n)
fun modifier(id: String): Cond = Cond.HasModifier(id)
fun startedAs(caravan: String): Cond = Cond.StartedAs(caravan)
fun hasContract(): Cond = Cond.HasContract
fun territory(faction: String): Cond = Cond.InTerritory(faction)
fun anyWounded(): Cond = Cond.AnyWounded
fun anyOf(vararg c: Cond): Cond = Cond.AnyOf(c.toList())
fun not(c: Cond): Cond = Cond.Not(c)
fun chance(p: Double): Cond = Cond.Chance(p)
