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

## Checkpoint 3 — Phase 3: Playable vertical slice ✅
Shipped (`:composeApp`, Compose Multiplatform, Android + Desktop from one codebase)
- Full run loop: title → new season (caravan, difficulty, modifiers, seed) or daily season → save slot →
  map → trade / supplies / contracts / hiring / camels / gear / healer / money-changer / coffeehouse rumours /
  rest / ruins → travel with day-by-day resolution → events and encounters → arrival → … → victory or defeat →
  season summary with renown → records.
- Procedural map renderer: terrain painted once from the run's geography field (biome colours, noise shading,
  dunes/mountains/lava/salt/grass/sea glyphs), danger-coded routes, node icons per kind, faction colours,
  labels, caravan and rival camel markers with travel animation, pinch/drag/scroll zoom, tap to inspect.
- HUD (day/season/weather, gold/debt, water and food in "days left", morale, load), context side panel with
  roads showing days · terrain · danger · water needed (red if short), grand-contract tracker.
- Market with unit-by-unit quotes, colour-blind-safe price indicators (▲/▼/■ + teal/amber), best known price
  elsewhere, capacity/bulk bars; caravan, contracts, hall, outfitter, journal (log, rumours, known prices,
  standings, rival), pause menu (settings, export, save & quit, abandon).
- Event cards with procedural illustration, skill-check odds and readable requirement reasons; encounter screen
  with telegraphed intent, strength/resolve bars, guard abilities with cooldowns, and peaceful exits.
- Saves: 3 slots, atomic writes with `.bak` fallback, autosave after every action on a background writer,
  export/import (desktop file dialog / Android SAF).
- Input: touch, mouse, keyboard (arrows/WASD, Enter/Space, Esc, Q/E tabs, M menu), Android D-pad/gamepad
  key events, Windows XInput polling via JNA (60 Hz focused, 4 Hz unfocused).
- Arabic RTL by default with full English; IBM Plex Sans Arabic + Aref Ruqaa (OFL) fonts bundled.
- Offscreen screenshot harness `./gradlew :composeApp:screenshots --args="out=… lang=ar|en w= h="`.

Verified
- `./gradlew :engine:jvmTest` 12/12 green (replay test now records fallback actions too).
- `./gradlew :composeApp:assembleDebug` → `composeApp-debug.apk` 9.4 MB (minSdk 26, target 36).
- Desktop app launched under Xvfb (software Skia fallback) and rendered the title screen; 11 real screens
  rendered offscreen to `docs/screenshots/dev/`.

Build environment note
- Maven Central via the session proxy returns spurious 404s (~20% of requests). `settings.gradle.kts` lists two
  Central mirrors so a flaky 404 falls through. If a build reports "Could not find …jar", rerun with
  `--refresh-dependencies --max-workers=2`.

## Checkpoint 4 — Phase 4: Events + encounters ✅
Shipped
- Event engine: 40 condition types, 38 effect types, skill checks with visible odds, requirement-gated choices
  (shown greyed with the reason), memory flags and counters, chained follow-ups with delays, repeatable events
  with cooldowns, crew personal storylines (two beats per crew member, timed by days in the caravan), contraband
  inspection event, `[[masculine|feminine]]` gender agreement for the acting crew member, actor/node/rival/
  faction placeholders in text and choice labels.
- Turn-based encounters: 30 enemy types with personalities (intent weights/powers), telegraphed intents, guard
  abilities with cooldowns (strike, shield wall, intimidate, volley with bows, rally, feint), and always the
  non-violent exits (negotiate with odds, bribe in gold or provisions for beasts, flee with odds, surrender
  cargo); victory loot and reputation, defeat costs cargo/coin, rare crew loss.
- Items now matter in the road model: SCOUT lowers encounter odds, STORM_PROTECT softens sandstorms.
- Content (validated by ContentTest + EventTextTest): **252 events** (85 travel, 17 arrival, 22 town, 15 camp,
  15 ruins, 80 crew, 18 chain), **40 crew** each with a 2-part storyline, 22 traits, **80 items**, **30 enemies**,
  **60 contract templates**, 8 caravans, 10 modifiers, 12 factions, 40 goods.

Verified
- `./gradlew :engine:jvmTest` all green (content schema, gender tokens, trigger coverage, determinism, economy).
- 300-run sim: 35.9 events per run, 205/252 distinct events reached, 12.9% skill-check failure share,
  2.6 encounters per run; no crashes.
- Money flow (bot average): trade +1,854, contracts +567, events +51; spend gear 821, food 555, wages 551,
  water 283 → too little growth for the grand contract; this is the main Phase 7 target.

## Checkpoint 5 — Phase 5: Presentation ✅
Shipped
- Art pass: new walking camel silhouettes (two-segment legs, hump, neck, packs, rider), wolf/hyena silhouettes,
  mounted raiders, robed toll-takers at a gate, palms, per-biome landscape palettes with dawn/day/dusk/night and
  weather (sandstorm, rain, fog, scorching haze), geometric star bands and ornamental frames.
- Animations: journey vignette per leg (landscape of the route's terrain, sky cycling through the day while the
  day counter runs, sandstorm particles; skippable with tap/A/B), market bustle strip (awnings and passers-by,
  animates ~6 s after opening or trading), map caravan movement, title caravan. All respect reduced motion.
- Audio, 100% synthesised at runtime (no audio files): Karplus–Strong oud-like plucks, FM camel bells and coins,
  frame drum, filtered-noise wind/storm/sea/town murmur, crickets at night, and a 31 s music loop that walks
  maqam Bayati with its three-quarter-tone second over a drone. 10 effects + 5 ambient beds + music; separate
  master/effects/ambience/music volumes and mute; ambience follows context (town, port, camp, storm, road).
  Generation of all 16 clips: 245 ms total on the build host.
- Gamepad-first: visible focus ring only when navigating by pad/keyboard, pad hint bar, shoulder buttons switch
  tabs, Start opens the menu, XInput polling on Windows, Android gamepad keys; remappable desktop keys
  (Settings → Keyboard, press "Change" then a key).
- Text: `[[m|f]]` gender agreement, choice labels resolve placeholders, readable "A or B" requirement text,
  English pluralisation fixes, coin glyph for prices, coastal place names restricted to coastal towns.

Measured (packaged desktop app, Linux, Xvfb, **software** Skia rasterizer — a GPU is cheaper)
- Idle on the map screen: **0.5 %** of one core; RSS 292 MiB.
- Title with ambient motion "low" (default): 18.6 % while animating for the first 20 s, **0.4 %** after it rests.
  "Full" (continuous 30 fps): 34 %. Off: 0.5 %.
- Before caching the static landscape, "low" cost 38 %; the cached-bitmap backdrop halved it.
- Android debug APK 10.5 MB; desktop app image (with bundled runtime) 138 MB.

## Checkpoint 6 — Phase 6: Meta + modes ✅
Shipped
- **40 achievements** with predicates evaluated at season end (wins by difficulty, peaceful/combat styles,
  speed, fortune, goods specialities, contracts, exploration, standings, crew stories, lifetime milestones,
  hidden ones); renown rewards; MetaTest checks every achievement has a rule and vice versa.
- Meta-progression: renown currency; deed-based unlocks (7 caravans, 2 map regions) and a renown shop for crew
  (16), items (12), contract templates, goods (astrolabes) and 5 season conditions; history (60 seasons),
  lifetime statistics, achievements and unlocks screens.
- Modes: daily season (date-derived seed, caravan and conditions; best score kept), custom seeds,
  **share codes** `QF1-SEED-caravan-difficulty-conditions` that reproduce a season exactly, 4 map regions
  (any / western escarpment / gulf coast / incense coast), 3 map sizes (40/50/60 stops), 10 season conditions.
- **20-step interactive tutorial** (fixed easy season; steps advance on the real action — open market, buy,
  fill water, accept contract, pick a road, travel, resolve an event, sell, rest, open journal — and can be
  skipped at any time).
- Settings (language, text size 90–150%, volumes + mute, reduced motion, Arabic-Indic digits, ambient motion,
  fullscreen, key remapping), credits screen with an in-app viewer for the full licence texts (OFL ×2,
  Apache-2.0, Skia BSD-3).

Verified: engine tests green (achievements, share-code round trip, meta recording); desktop + Android compile;
New Season and tutorial screens rendered offscreen.

## Checkpoint 7 — Phase 7: Balance by simulation ✅
- Bots: greedy, cautious, contractor, gambler (route planners using only UI-visible information) and random.
- 10,000-run baseline vs 10,000-run final, full reports in `balance/`; summary and tuning rationale in
  `balance/BALANCE.md`.
- Result: greedy wins 55% easy / 31% normal / 7% hard (was 1.8 / 0.1 / 0.0); contractor 52 / 33 / 13;
  random 0%. Winning seasons end around day 125–130 of 150; losses are mostly "season over" with the contract
  partly done (the intended tension).
- Tuning: grand contract sizes, market depth ×1.8, rival upkeep and capacity, encounter defeat rule, partial
  delivery UX + cheapest-known-source hints, starting caravan boosts.
- Simulator also reports money flow, legs by terrain, rival performance, goods profitability and event-choice
  distributions. Engine tests all green after tuning.

## Checkpoint 8 — Phase 8: Release pack ✅ (prepared, nothing published)
Artifacts (`release/`, with SHA256SUMS and RELEASE_NOTES.md)
- Android: R8-minified release APK **2.3 MB** and AAB **4.5 MB**, debug-signed for testing (debug APK 10.5 MB).
- Windows: portable x64 zip **83 MB** (game jars + Skia Windows natives + Temurin JRE 21.0.13.1, checksum
  verified) with `Qafila.bat`; `.msi`/`.exe` installers documented (`packageMsi` on Windows).
- Desktop (current OS) app image via `createDistributable`: 138 MB including runtime.
Assets and documents
- Procedural icons: Android adaptive + monochrome vectors; desktop PNG/ICO rendered from the game's own art code
  (`:composeApp:generateIcons`); window icon.
- Store drafts AR+EN for Google Play and Steam (`docs/store/`), privacy statement AR+EN (`docs/PRIVACY.md`),
  README with build/run/simulation commands, controls, layout, release checklist with [OWNER] placeholders,
  and every licence (texts in `licenses/` and in-game).
- Screenshot sets from the real game at 1920×1080, Arabic and English, 13 screens each (`docs/screenshots/`).
Last fixes in this phase: place names respect their biome in every fallback (new test, 462 placements checked);
event/encounter illustrations scale with screen height.

## Stretch S1 — Second region: the Pearl Coast ✅
- New selectable region (unlocked by a first win): a wider gulf sea with 6 offshore stops per map — island
  villages (pearl, fish, coral producers that crave dates and rice) and pearl beds — joined to coastal towns and
  to each other by **sea lanes**, plus coastal sailing lanes between mainland ports.
- Sailing: a dhow fare at departure (people, camels, cargo, distance), **tides** (a low-tide port makes you wait
  a day; shown in the road list), wind-driven speed (windy fast, fog slow) independent of camels, camels rest
  aboard, sea-only perils (pirate dhows, wreckers), and **12 sea events** (fog, becalmed, squall, dolphins,
  black sail, passing sambuk, flying fish, turtles, reef, oysters on the anchor, the ship-singer's chant, an
  island spring).
- **Pearl diving** at pearl beds: daily yield odds from crew size, provisioning skill and season; beds tire with
  use; 2.5% chance of ambergris; 8% daily risk of a diver needing rest.
- Renderer: islets, curved dashed sea lanes, pearl-bed icon; side panel shows fares/tides and dive buttons.
- Tests: 60 Pearl Coast maps valid (connected, offshore stops reachable only by sea; 180 islands, 178 beds,
  848 lanes); 24 bot seasons complete (19 easy wins, 56 sailings). Content now 264 events, 23 archetypes,
  104 place names.

## Stretch S3 — New Game+ legacies and a challenge ladder ✅
- **Legacies**: after a won season (not daily/tutorial/challenge) the summary offers three of eight perks
  (family fortune, old companion — your best crew member returns more skilled, inherited herd, friends of the
  road, heirloom gear, price ledger, water wisdom, charter seal). Choosing one raises the **legacy rank**.
  New seasons can be played at your legacy rank: −5 days, +12% grand contract and +10% danger per rank, all
  earned perks applied, +25% renown per rank.
- **Challenge ladder**: 10 fixed seasons (seed, caravan, difficulty, conditions, region) from "The Salt Road" to
  "The Last Charter"; each victory unlocks the next; best scores recorded; reachable from the title screen.
- Tests: legacy hardening and perks (rank 2: 140 vs 150 days, 60 vs 48 grand goods), ladder references valid.

## Stretch S4 — Mod support (JSON content packs) ✅
- `ContentPack` JSON format (goods, events, items, enemies, crew, and `archetypeGoods` market hints that place
  new goods in towns as produced/in-demand/traded) using the same serializable schema as the base content.
- `ModLoader`: parse + pack rules (id format, no collisions with base ids, known archetypes/goods, sane
  multipliers) + the full `ContentValidator` on base+pack. CLI: `./gradlew :engine:validateMod --args="pack.json"`.
- In game: Settings → Content packs (import through the file dialog, enable/disable, validation errors shown).
  Seasons record the packs they started with and refuse to load if one is missing (no corrupted state).
- Docs `docs/MODDING.md`; example pack `docs/mods/saffron_route.json` (2 goods, 3 events with a chain).
- Tests: the example pack validates, its goods appear in 7 generated markets, a bot season completes with it;
  malformed JSON, id collisions and dead-end events are rejected with reasons.

## Stretch S5 — iOS (engine verified; app shell documented) and cross-platform determinism ✅
- Engine compiles for **iosArm64 / iosSimulatorArm64** (klib cross-compilation) and **linuxX64** native.
- **Cross-platform determinism check**: 40 fixed bot seasons, bit-exact end-state hashes identical between JVM
  and a native binary. The first run diverged in 39/40 seasons; cause: `makeGrand` sorted with a key that called
  the RNG (draws depended on the sort algorithm). Fixed (jitter drawn once per element); `pow`/`hypot` replaced by
  `DetMath` (basic IEEE operations only; worst relative error vs `Math.pow` 1.75e-15).
- iOS app shell not built (no macOS/Xcode host): exact remaining steps in `docs/IOS.md`.

## Stretch S2 — 150 more events and 10 more crew ✅
- **Crew C** (10, all unlockable in the renown shop, all 7 roles): late-season and Pearl Coast specialists, each
  with a two-part personal story (20 events).
- **Faction storylines** (60 events): one 5-part arc per faction, branching through flags, each with a walk-away
  exit and a real payoff (standing ±10–15 with a counter-effect, items, recruits, contracts, rumours, renown);
  every arc is completable without violence.
- **Late-season events** (70, day ≥ 70): heat, the charter race, 11 rival-proximity scenes, 5 multi-part arcs,
  loans and premium sellers for players racing to finish the grand contract.
- New condition `debtAtLeast` (an early-repayment choice could otherwise take gold with no debt).
- Totals: **414 events, 50 crew**. Tests green; 1,500-season sim: 309/414 events seen, normal win rates
  greedy 24 / cautious 24 / contractor 25 / gambler 20 % (within noise of the Phase-7 report).

## Release pack refresh — v0.10.0 (versionCode 2)
- Rebuilt `release/`: release APK 2,607,970 B (debug-signed, R8), AAB 4,905,594 B, Windows portable zip
  83,220,367 B (Temurin JRE 21.0.13.1+2, SHA-256 e15ee1e5…fffc6c1 re-verified against Adoptium's API).
- Windows jar set smoke-tested again (Linux Skia natives, software rendering, Xvfb): auto-started a season, wrote
  settings and a save, no exceptions. Still not run on Windows hardware or an Android device.

## Code review fixes (12 findings, all fixed)
1. **Mod import path traversal**: packs are stored only after validation, under their checked id; `FileStorage`
   now refuses any name that is absolute, contains `..` or escapes the save folder (desktop test).
2. **Season import**: no silent overwrite when the slots are full (the player picks the slot and confirms);
   a season that needs a missing content pack is refused with the pack's name.
3. **Save queue**: unbounded queue; the writer coalesces to the newest text per slot (no cross-slot loss).
4. **Overload soft-lock**: new Caravan → Load tab to leave goods, pour out water or leave food anywhere; the
   overload message points to it.
5. **Daily/challenge/tutorial with mods**: always generated and stored with base content (`createState` installs
   exactly the packs a season records).
6. **Share codes**: new `QF2` format carries the numeric seed, region, map size, legacy rank and perks (QF1 still
   decodes); test proves a decoded code regenerates the identical season.
7. **Unlocks changed the world**: markets, contract boards and offers use private forked RNG streams (one draw
   from the world stream each); daily/challenge use base goods; unlock flags are set before the first board.
8. **Contract unlocks**: locked templates are offered only once bought.
9. **Double hire**: refused; a hired person leaves every hiring board.
10. **Combat**: defeat only when this turn's blow struck the leader; a leader killed in combat ends the season as
    the new `FELL_IN_BATTLE`. Also fixed combat log agreement ("You strike", feminine verbs for women crew).
11. **Renown farming**: seasons abandoned before day 20 earn no renown, records or achievements.
12. **Season length**: floor of 70 days; legacy rank capped at 10.
- Verification: engine tests green (+8 regression tests), desktop storage test green, JVM/native cross-check
  still bit-identical over 40 seasons, 1,500-season sim win rates unchanged within noise.

## Release binaries moved to Git LFS
- `.gitattributes` tracks `release/*.apk`, `*.aab`, `*.zip`; the v0.10.1 files were re-added as LFS objects
  (91 MB uploaded). Verified from a fresh clone: `git lfs pull` restores all three, `sha256sum -c` OK.
- History then rewritten (on request) with `git lfs migrate import` for this branch only (`main` untouched):
  27 commits, identical code and messages in every commit, all 9 release binaries (0.9.0, 0.10.0, 0.10.1)
  became LFS objects (271 MB uploaded); force-pushed with lease. Fresh-clone history: ~270 MB → 11 MB.

## Onboarding, Caravan Guide, first-time tips — v0.10.3
- **Phone freeze fixed**: at phone size (~873×393 dp) a squeezed `PatternBand` had height 0, so its star loop
  stepped by 0 forever — the New Season screen froze and native memory grew without bound (13 GB in the
  renderer). Same guard for zero-size landscape canvases. Found by rendering every screen at phone size.
- Phone layout: New Season settings scroll with a pinned Start button; title menu and event choices scroll.
- **First-launch introduction**: language and text size, seven illustrated pages (goal, trade, survival, crew,
  dangers, after the season), then: guided season (recommended), normal season, the guide, or the menu.
  Replayable from Settings.
- **Caravan Guide**: 17 topics covering every system; terrain, weather, breeds, roles, seasons, difficulties,
  standing, check odds, intents and moves are generated from game data. Opened from the title, the pause menu,
  a "?" on every game screen, and from tips.
- **First-time tips** (15): event, encounter, market, caravan, contracts, journal, low water, overload, sea lanes,
  pearl bed, Great Market, debt, contraband, low morale, rival. Remembered per profile; switch in Settings.
- Verified by rendering all screens at phone size (Arabic) and desktop size (English); all tests green.

## Stronger guided season — v0.10.4 (versionCode 6)
- 28 steps (was 20): adds the crew hall, hiring a guard, buying a camel, and a second leg with a real encounter.
- `TutorialFlow` scripts the first two legs: leg 1 always brings a teaching event (safe choice, skill check, choice
  that needs the hired guard), leg 2 an easy encounter (30% weaker raiders, first intent Attack); nothing random
  interrupts until both are done. The starting town always has an affordable guard and camel.
- The lesson keeps up with players who act out of order and passes over steps a stop can't offer.
- The lesson card can be folded and stays clear of side-panel buttons, event choices and the enemy's intent.
- First-time tips now start once the lesson ends or is skipped (they were off for the whole guided season).
- Tests: 48 paths (every first road x every choice x every second road) reach the end of the lesson; 40 seeds have a
  suitable start. Checked by rendering at phone size.
- `release/` still holds the 0.10.3 pack; the 0.10.4 APK was built but not added to LFS.

## Game feel — v0.11.0 (versionCode 7)
- **Fixed: screens showing old values after an action.** Compose's strong skipping compares parameters by identity; the
  season is one object mutated in place, so the market's gold, stock and prices, the log strip and other parts were
  skipped until reopened. Strong skipping is off for `composeApp`; `RefreshTest` failed before and passes after.
- Motion (`Feel.kt`): numbers count to their new value with the change shown beside them, traded rows glow, bars glide,
  buttons give when pressed, panels settle in, a blow shakes the encounter, an arrival banner. All finite: `MotionTest`
  checks that the idle map asks for no frames. Off under reduced motion. Optional phone vibration (no permission).
- Music: seven synthesised pieces (two for the road, two for towns, camp, sea, danger) in A A B A phrases, equal
  loudness, cross-faded, looping on whole bars (the old loop was 62 beats and stumbled).
- Sounds: own sounds for buying, selling, water, camels, deals, rest, refusals and blows; no doubled sounds; arrival and
  event sounds wait for the journey vignette.
- Audio layer: synthesis moved off the UI thread; overlapping one-shots on both platforms (they used to queue up);
  Android music now starts when the volume is raised from zero.
- The lesson uses a free slot, and asks before replacing a season when none is free.
- Not verified: how it sounds and vibrates on a real phone. `release/` still holds the 0.10.3 pack.
