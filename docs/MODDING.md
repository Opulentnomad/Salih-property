# Modding Qafila — JSON content packs

A content pack is one JSON file that **adds** goods, events, items, enemies and crew, and can place new goods
in towns. Packs never change or remove base content, so a bad pack can only be rejected, not break the game.

- Validate: `./gradlew :engine:validateMod --args="docs/mods/saffron_route.json"`
- Install in game: Settings → Mods → *Import pack*, then enable it. Enabled packs apply to new seasons.
- Desktop folder: `%APPDATA%\Qafila\mods` (Windows) or `~/.qafila/mods`; Android: imported through the dialog.
- A complete, validated example: [`docs/mods/saffron_route.json`](mods/saffron_route.json) (the test suite
  loads it, so it always matches the current schema).

## File layout
```json
{
  "id": "my_pack",              // 3–40 chars a–z 0–9 _ ; prefix all your ids with it
  "name": "Shown in the game", "version": 1, "author": "you", "description": "…",
  "goods":   [ GoodDef … ],     "events": [ EventDef … ],
  "items":   [ ItemDef … ],     "enemies": [ EnemyDef … ],   "crew": [ CrewDef … ],
  "archetypeGoods": { "<archetype id>": { "<good id>": multiplier } }
}
```
Every text is bilingual: `{ "ar": "…", "en": "…" }`. Field names and enums match the Kotlin classes in
`engine/src/commonMain/kotlin/qafila/content/Defs.kt` (enums are written in UPPER_CASE strings).

### Goods
`id, name, desc, category (STAPLE|LUXURY|AROMATIC|SPICE|TEXTILE|METAL|CRAFT|ANIMAL|KNOWLEDGE|SEA), basePrice,
weight, volume, refStock` and optional `elasticity (0.7), perish, fragile, restrictedBy [faction ids]`.
A market holding `refStock` units prices the good at `basePrice`.

### Placing goods in towns — `archetypeGoods`
Multiplier > 1 means the archetype **produces** it (cheap there), < 1 means it is **in demand** (dear), 1.0 means
simply traded. Archetype ids: great_market, trade_city, scholar_city, port_pearl, port_spice, fishing_village,
oasis_dates, oasis_town, herb_valley, highland_town, rose_terraces, mining_town, incense_grove, weaver_town,
camp_bedouin, horse_town, salt_town, khan, island_village.

### Events
`id, trigger (TRAVEL|ARRIVAL|TOWN|CAMP|RUINS|SEA|CHAIN|CREW), title, text, conds [], weight (10), once (true),
actorRole, art, choices []`. A choice: `label, requires [], check {skill, difficulty}, success {text, effects},
failure {…}` (failure is required when there is a check). At least one choice must have no `requires`.
Conditions and effects are objects with a `"type"`; e.g. `{ "type": "minDay", "day": 30 }`,
`{ "type": "gold", "gold": 60 }`, `{ "type": "good", "good": "dates", "qty": 5 }`; effects
`{ "type": "gold", "amount": -20 }`, `{ "type": "good", "good": "pearls", "qty": 1 }`,
`{ "type": "chain", "event": "my_pack_next", "delayDays": 3 }`. The full list (40 conditions, 38 effects)
is in `docs/CONTENT_SPEC.md` (DSL helper names) and `Defs.kt` (`@SerialName` values are the JSON types).
Text may use `{actor} {node} {dest} {rival} {faction}` and `[[masculine|feminine]]` for the acting crew member.

## Rules the validator enforces
Unique ids that don't collide with base content; every referenced good/item/crew/enemy/faction/event exists;
no dead-end events; checks have failure outcomes; bilingual texts present; archetype hints reference known
archetypes and goods with multipliers in (0, 5].

## Tone
Packs that ship with the game follow the same rules as the base content: family-friendly, respectful, no
religious figures or rituals as mechanics, no alcohol, no caricatures (see `docs/CONTENT_SPEC.md`).
