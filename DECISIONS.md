# DECISIONS — «قافلة: دروب الجزيرة»

Choices made autonomously during the build, with the reasoning. Newest at the bottom of each section.

## Technology
- **Kotlin Multiplatform + Compose Multiplatform** (as specified). Versions pinned to a known-good stack:
  Kotlin 2.2.21, Compose MP 1.9.3, AGP 8.13.2, Gradle 8.14.3, JDK 21 host (bytecode target 17).
  Newer releases exist (Kotlin 2.5, CMP 1.13, AGP 9.5) but AGP 9 changes how KMP Android apps are
  structured; the 8.x stack is proven and builds offline-reproducibly. Upgrade path noted in HANDOFF.
- **Two modules**: `:engine` (pure Kotlin, KMP `jvm()` target, zero UI deps, fully headless-testable) and
  `:composeApp` (Compose UI for Android + Desktop). The Android app consumes the engine's JVM variant.
- **Content as a typed Kotlin DSL** (not JSON) for the base game: compile-time checking of structure,
  plus a runtime `ContentValidator` for references (ids, chains, dead ends). The same schema classes
  are `@Serializable`, so JSON mod packs (stretch S4) reuse them.
- **Mutable game state + action log.** `GameState` is a serializable mutable object; every change goes
  through `Engine.apply(state, action)`. Determinism comes from three serialized xoshiro256** RNG streams
  (world, events, combat) stored in the state. Replays = seed + action list.

## Design
- **Win condition = the Grand Contract**: deliver 3 high-value goods (produced ≥2 hops from the Great Market)
  and pay the charter fee at the Great Market before the season ends. It forces route planning and capital
  growth (trading is the path to the fee). The rival races for the same charter; if it finishes first the
  reward is halved but you can still win — tension without a cheap loss.
- **Loss conditions**: season end, bankruptcy (debt > 400 + assets, or 45 days in debt), thirst (5 dry days or
  leader collapse), hunger (14 days), caravan lost (no camels, no money, no cargo).
- **Prices**: `base × (stock / (refStock × marketSize))^(−elasticity) × shock`, walked unit by unit so big
  trades slide the price. Stocks mean-revert 4.5%/day toward each market's equilibrium (producers hold 2–4× the
  reference stock → cheap; consumers 0.4–0.6× → dear). Buy/sell spread 10–14% by difficulty, narrowed by
  Trade skill and reputation. This makes immediate round-trips lossy and repeated single-route hauling decay.
- **Water and food weigh** (1 per unit) and share camel capacity with cargo — the central trade-off.
  At towns/wells the caravan draws daily water/food from the town (paid automatically) so resting has no
  micromanagement; stocks are only consumed on the road or at dry stops.
- **Skill checks show their odds** (`50% + 13% × (skill − difficulty)`, clamped 5–95%) so choices are judgment,
  not gambling.
- **Encounters** always offer Negotiate, Bribe (gold, or provisions for beasts), Flee and Surrender alongside
  guard abilities; enemy intents are telegraphed one round ahead. Defeat costs cargo/gold, rarely a life.
- **Contraband**: 4 goods are restricted by specific factions (daggers, ambergris, salt in the south, indigo in
  the highlands). Entering their towns risks an inspection event with bribe/talk/submit options.
- **Fictional geography**: three coast layouts (west escarpment, east gulf with salt flats + inland ridge,
  south incense coast). Place names are invented or generic Arabic words; no real cities, no religious sites.
- **Tone guardrails**: no religious figures/rituals as mechanics, no alcohol, no tobacco, no slavery or ivory;
  the coral description avoids prayer beads.

## Presentation (Phase 5)
- **Ambient motion default = "low": 20 seconds of motion after a screen appears, then rest.** Measured 0.4% idle
  CPU after rest vs 34% for continuous animation in software rendering. Players can choose off/low/full.
- **Audio is synthesised at runtime** (Karplus–Strong, FM, filtered noise) instead of shipping files: zero
  licensing questions, ~0 bytes of install size, and quarter-tone maqam scales come for free. Default volumes are
  moderate (master 70%, music 35%); a missing audio device degrades to silence.
- **Gender agreement token `[[m|f]]`** in content text, because crew are women and men and Arabic verbs agree.
- **Landscape orientation on Android** (sensorLandscape): the map and side panel need width; handhelds, tablets
  and phones held sideways all fit 16:9/16:10 layouts.
- **Maven Central mirrors** in settings: the build proxy here returned spurious 404s; mirrors make builds
  reproducible anyway.

## Release (Phase 8)
- **Windows portable zip assembled cross-platform** (jars + Skia Windows natives + Temurin JRE, checksum
  verified) because jpackage cannot build Windows installers from Linux; `packageMsi` is wired for a Windows host.
- **Release builds signed with the debug key** so they can be sideloaded for testing; real signing is an
  [OWNER] step. Package id `app.qafila.game` is a placeholder.
- **Test artifacts are committed under `release/`** (≈90 MB) because the build container is ephemeral.

## Stretch S1 — Pearl Coast
- Sea travel is a **different cost structure**, not a skin: fares instead of camel wear, wind instead of camel
  speed, tides as a visible timing puzzle, pirates instead of raiders. Offshore stops have no land roads.
- Pearl diving is deliberately modest (~3 pearls per 10 diving days on a fresh bed, declining) so it complements
  trade instead of replacing it; it costs days, food and water (pearl beds have no well) and can hurt divers.

## Code review follow-ups
- Abandoning a season before day 20 earns nothing (stops renown farming); later abandons still count, since
  they represent real play.
- Shared seeds (daily, challenges, share codes) always use base content and base goods so every player gets
  the same world; profile unlocks only change which items, crew and contracts are offered, through private
  RNG streams that never shift the world stream.
- Minimum season length 70 days; legacy rank capped at 10 (perks still accumulate past the cap).
