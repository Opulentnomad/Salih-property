# BUILD LOG

## Checkpoint 1 — Phase 1: Engine core ✅
Shipped
- Gradle KMP project (`:engine`), wrapper 8.14.3, version catalog.
- `Rng` (xoshiro256** + SplitMix64, serializable, forkable streams), bilingual text type `L`.
- Complete serializable state model (`GameState`, caravan, markets, contracts, rival, journey, events, encounters, stats).
- Map generation: 3 coast layouts, 8 biomes from value-noise fields, dart-throwing node placement (40–60),
  Gabriel-graph routes thinned with connectivity guarantees, archetype assignment with producer coverage,
  faction territories by multi-source BFS, route terrain/danger, 94 place names.
- Turn loop: day tick (weather Markov chains per biome and season, water/food, spoilage/breakage, camels, crew
  morale/health/desertion, wages, debt), travel with daily interruptions, arrival processing.
- Save codec: versioned envelope with header, migration hook, JSON; decode rejects corrupt input.
- Headless bots (random + configurable trader) and `playSeason` harness.

Tests: 9/9 passing (`./gradlew :engine:jvmTest`)
- Content validation; 150 map seeds valid (connected, 1 Great Market, unique names, every good has a producer).
- Same seed + same bot = byte-identical final save (3 seeds); action-log replay matches; save→load mid-run then
  continuing yields byte-identical state; truncated save rejected.

Measured
- Map nodes over 150 seeds: min 40, max 60, avg 49.8.
- End-of-season save size: 73 KiB.

## Checkpoint 2 — Phase 2: Economy + caravan ✅
Shipped
- Markets: per-node equilibrium stocks from archetype production/consumption, unit-by-unit pricing evaluated at
  midpoint stock (buy rounds up, sell rounds down), 4.5%/day mean reversion, volatility noise, demand shocks,
  per-good market depth, spreads by difficulty/skill/reputation/guild.
- Caravan: camels (6 breeds: capacity/volume/speed/hardiness, health, death), crew (roles, skills, morale, health,
  wounds, wages, desertion), water/food weight sharing capacity, spoilage + breakage by terrain, leader health.
- Contracts: 7 kinds (delivery, courier, procure, escort, survey, bounty, relief), boards refreshing every 9 days,
  deadlines, rep rewards/penalties; grand contract (3 far-produced goods + charter fee).
- Reputation with 12 factions (standing tiers → spreads, contract rewards, camel/gear discounts, loan rates,
  raid frequency), contraband + inspection event, rumours (true/false, credibility), price memory that spreads
  from neighbouring markets, money-changer loans with interest, healer, hospitality when penniless.
- Rival caravan AI trading on the same markets with the same price model, grabbing contracts, racing for the
  charter (halves your reward if first).
- Simulation runner `./gradlew :engine:runSim --args="runs=N out=…"` and trace tool `:engine:runTrace`.

Tests: 12/12 passing. Economy invariants (EconomyTest)
- Immediate buy→sell round trips: 40,291 checks across 20 seeds, every one loses money.
- Repeated hauling of the single best good on the best adjacent route (40 units, 12 trips, 12 seeds): profit per
  trip decays; tail(last 4)/first ≤ 0.22 in the worst seed, negative in most (markets saturate).
- Markets never go non-positive over 140 simulated days with the rival trading.

Measured
- Average route 193 units (effort 242); base speed retuned to 92 → typical leg ≈ 3 days.
- Early bot sim (300 runs): greedy trader 20% wins on easy, 5% normal; random bot 0% — tuning continues in Phase 7.
