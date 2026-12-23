# Content authoring spec (for all content workstreams)

Game: «قافلة: دروب الجزيرة» / *Qafila: Roads of the Peninsula* — a turn-based caravan-trading roguelite in a
**fictional** world inspired by the historic trade roads of the Arabian Peninsula (oases, dune seas, lava fields,
terraced highlands, pearling coasts, market towns). Arabic-first, full English localization.

## Tone (hard rules)
- Warm, witty, family-friendly, respectful. Light Saudi/Gulf flavour in **dialogue** (e.g. «وش رايك؟», «يا ولد»,
  «أبشر», «يعطيك العافية», «على هونك», «يا طويل العمر»), clear lively Modern Standard Arabic in narration.
- English must be natural, idiomatic, equally good — never machine-literal. Keep a little wit.
- **Forbidden**: prophets, saints, religious figures, mosques/prayer/pilgrimage/fasting as mechanics or plot,
  jinn/magic presented as real, alcohol, tobacco, drugs, slavery, gore, romance beyond a shy glance,
  caricatures of any people, real historical persons, real cities or tribes. Ordinary everyday phrases are fine
  but don't build content around religion.
- Women appear as competent professionals (cooks, healers, merchants, guides, captains), never as prizes.
- Raiders and rivals are people with reasons; violence is a cost, never glorified. Offer non-violent options.

## Ids you may reference (they are guaranteed to exist)
Goods (40): dates, wheat, barley, rice, salt, ghee, dried_fish, dried_lime, coffee, cardamom, pepper, saffron,
cinnamon, frankincense, myrrh, oud, rosewater, ambergris, pearls, coral, cotton, wool, silk, indigo, carpets,
copper, iron_tools, silver, glassware, pottery, leather, khanjar, henna, honey, sesame_oil, horses, sheep,
manuscripts, astrolabes, herbs.

Factions (12): great_market, coast_guild, highland_clans, oasis_league, sand_tribes, incense_south, cameleers,
road_wardens, scribes, money_changers, weavers, wolves (an outlaw band — good standing = fewer raids but
road_wardens dislike it).

Camel breeds: majaheem, wadh, shual, humr, omani, baladi.

Core crew (only these may be referenced by non-crew events): salem (guide), hessa (cook, f), rashid (guard),
fahad (negotiator), maryam (healer, f), ubaid (cameleer), nasser (scholar/reciter), mutlaq (archer/guard).

Items events may grant/require (the items workstream must define exactly these ids, plus others):
spears, bows, hide_waterskins, clay_water_jars, star_chart, kamal, astrolabe, route_atlas, signal_mirrors,
pack_saddles, black_tent, healer_satchel, myrrh_balm, coffee_set, copper_cookpots, rababa, poetry_diwan,
incense_burner, saluki, falcon, homing_pigeons, merchant_scales, guild_writ, letter_of_introduction,
wardens_token, sealed_jars, straw_crates, leather_shields, war_drums, sun_veils.

Enemies (the items/enemies workstream defines exactly these 30 ids; events may use any in `encounter(...)`):
raiders_small, raiders_band, raiders_veterans, wolf_band_riders, bandit_chief, desert_outlaws, deserters,
smugglers_gang, night_thieves, camel_rustlers, pass_robbers, harrah_ambushers, coastal_raiders, wreckers,
pirates_dhow (seaOnly), rival_thugs, debt_collectors, toll_men, shaykh_tax_men, fort_garrison, well_wardens,
wolves, hyenas, leopard, baboon_troop, vipers_nest, feral_dogs, camel_stampede, caracal, sand_reavers.

Contract templates usable in `offerContract(...)`: staples_run, letter_run, fetch_luxury.

Modifiers: scorching, lean_season, raiders, volatile, short_season, high_wages, relentless_rival, false_rumors,
uncharted, storms. Starting caravans: peddler, incense_runner, pearl_merchant, bookseller, cameleer, heir,
warden, nomad.

## Event DSL (package qafila.dsl) — see engine/src/commonMain/kotlin/qafila/dsl/EventDsl.kt
```kotlin
event("unique_snake_id", Trigger.TRAVEL) {
    title("عنوان", "Title")
    text("نص المشهد…", "Scene text…")      // placeholders: {actor} {node} {dest} {rival} {faction}
    cond(biome(Biome.SAND), season(SeasonPhase.QAYZ))   // optional, all must hold
    weight = 10.0      // relative frequency (default 10)
    once = true        // default; set false for repeatable (20-day cooldown)
    actor = Role.GUIDE // optional: {actor} is a crew member with this role (event needs that role)
    art = "dunes"      // illustration motif: dunes, storm, oasis, well, mountain, coast, ruins, town, camp, night, market, road, beast, raiders, toll, sea
    choice("نص الخيار", "Choice text") {
        requires(gold(50))                 // optional gating; locked choices are shown greyed
        check(Skill.NAVIGATION, 3)         // optional skill check, difficulty 1–6 (most 2–4)
        success("نتيجة النجاح", "Success text") { water(-3); morale(5) }
        failure("نتيجة الفشل", "Failure text") { days(1) }   // required if check is set
    }
    choice("…", "…") { outcome("…", "…") { gold(20) } }     // outcome = success without check
}
```
Gender agreement: crew members can be women or men. Write `[[masculine|feminine]]` anywhere in a text or
choice label and the engine picks the form matching the acting crew member (masculine when there is no actor),
e.g. `«[[عاد|عادت]] {actor} بقائمة»`, `"spotted [[him|her]]"`. Alternatively use gender-neutral constructions.

Triggers: TRAVEL (on a road, conds usually on biome/season/weather/danger), ARRIVAL (just reached a stop),
TOWN (in a town/city/port: arrival or after resting), CAMP (resting at a non-town stop), RUINS (player explores
ruins), CHAIN (only reached via `chain(...)`), CREW (personal story beat; set `crew = "id"` and list the id in
that crew's `story`).

Conditions (helpers): biome(..), nodeKind(..), season(..), weather(..), minDay(n), maxDay(n), flag("f"),
noFlag("f"), counterAtLeast("c", n), hasGood("id", qty), hasCategory(GoodCategory.X, qty), cargoAtLeast(n),
role(Role.X), crew("id"), lacksCrew("id"), crewAtLeast(n), item("id"), lacksItem("id"), gold(n), waterBelow(n),
waterAtLeast(n), foodAtLeast(n), foodBelow(n), moraleBelow(n), moraleAtLeast(n), rep("faction", n),
repBelow("faction", n), camelsAtLeast(n), skill(Skill.X, n), rivalNear(), danger(n), modifier("id"),
startedAs("caravan"), hasContract(), territory("faction"), anyWounded(), anyOf(..), not(..), chance(p).

Effects: gold(n), goldPct(pct), good("id", ±qty), goodCat(GoodCategory.X, ±qty), loseCargoPct(pct), water(±n),
food(±n), morale(±n), actorMorale(±n), health(±n), actorHealth(±n), injure(days), camelHealth(±n),
camels(±n, "breed"), rep("faction", ±n), repLocal(±n), flag("f"), clearFlag("f"), counter("c", ±n),
chain("eventId", delayDays), encounter("enemyId"), days(n), reveal(n), rumor(GoodCategory?, up), item("id"),
loseItem("id"), recruit("crewId"), actorLeaves(), actorSkill(Skill.X, ±n), priceShock(GoodCategory.X, mul, days),
offerContract("templateId"), debt(±n), healAll(), renown(n).

Enums: Biome {SAND, GRAVEL, MOUNTAIN, COAST, WADI, HARRAH, SABKHA, STEPPE}; SeasonPhase {WASM, WINTER, SPRING, QAYZ};
Weather {CLEAR, HOT, SCORCHING, WINDY, SANDSTORM, RAIN, COLD, FOG}; Skill {NAVIGATION, COMBAT, PROVISION, TRADE,
MEDICINE, LORE, ANIMALS}; Role {GUIDE, GUARD, COOK, NEGOTIATOR, HEALER, SCHOLAR, CAMELEER}; NodeKind {CITY, TOWN,
PORT, OASIS, CAMP, KHAN, WELL, PASS, RUINS, GREAT_MARKET}; GoodCategory {STAPLE, LUXURY, AROMATIC, SPICE, TEXTILE,
METAL, CRAFT, ANIMAL, KNOWLEDGE, SEA}.

## Balance guide (one caravan starts with ~400 dinars, 3 camels, 30 water, 30 food, 1–2 crew)
- gold: small ±10–40, medium ±50–120, big ±150–300 (rare, usually behind a check or a cost).
- water ±3–12 (a day costs ~3–5), food ±3–10, morale ±3–10, health ±5–20, rep ±3–10, days 1–2.
- goods: staples ±5–20, luxuries ±1–5. Prefer goods that fit the place (pearls on the coast, frankincense in the south…).
- Every event: 2–4 choices; **at least one choice without `requires`** (no dead ends). Choices should be real
  trade-offs, not one obviously best option. Use checks for risk, `requires` for situational options
  (an item, a role, cargo, gold, reputation) that reward past decisions.
- Use chains for multi-part stories (flag + chain to a CHAIN event 2–8 days later). Keep `encounter(...)` to
  at most ~1 in 8 events.

## Verification
From your worktree root run `./gradlew :engine:jvmTest --tests 'qafila.ContentTest' --console=plain -q`.
It compiles the engine and runs the ContentValidator (unique ids, every reference resolves, no dead ends,
crew story events wired both ways). It must pass. Use `--no-daemon` is not needed; do not run `./gradlew --stop`.

## Addendum (stretch S2): late-season and faction storylines
- More ids now exist: crew from CrewA/CrewB (see `content/data/CrewA.kt`, `CrewB.kt`), traits in `Traits*.kt`,
  the Pearl Coast (`NodeKind.PEARL_BANK`, `Trigger.SEA`, items/enemies unchanged), 40 achievements.
- **Late-season events** should use `cond(minDay(70))` or later (season is 135–170 days) and speak to the end
  of the season: the charter race at the Great Market, the rival's final push ({rival}), summer heat (QAYZ),
  tired camels and homesick crew, debts and favours coming due, prices before the season closes. Some should
  check grand-contract progress indirectly (e.g. `gold(800)`, `hasCategory(...)`, `rep("great_market", 20)`).
- **Faction storylines**: multi-part arcs (3–5 events) per faction, started by an event with `territory(...)`
  or `rep(...)` conditions and continued with `flag(...)` + `chain(..., days)` into `Trigger.CHAIN` events.
  Each arc should end with a meaningful payoff: a big standing change, an item, a crew recruit
  (`recruit("id")` of an existing crew id), a contract (`offerContract(...)`), a rumour, or renown.
- Every chain target must exist; every event needs at least one choice without `requires`.
- Use `[[masculine|feminine]]` tokens or gender-neutral phrasing for anything said about `{actor}`.
