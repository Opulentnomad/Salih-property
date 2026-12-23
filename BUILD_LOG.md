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
