# «قافلة: دروب الجزيرة» — Qafila: Roads of the Peninsula

A turn-based caravan-trading roguelite with narrative events and light tactical encounters, set in a
**fictional** world inspired by the historic trade roads of the Arabian Peninsula. Arabic-first with a full
English localisation. Android and Windows/desktop from one Kotlin Multiplatform + Compose Multiplatform
codebase. Fully offline — no accounts, ads, purchases or tracking.

![Map](docs/screenshots/en/03_map.png)

| | |
|---|---|
| ![Market](docs/screenshots/ar/04_market.png) | ![Event](docs/screenshots/ar/07_event.png) |
| ![Encounter](docs/screenshots/en/08_encounter.png) | ![Title](docs/screenshots/ar/01_title.png) |

## What's in the game
- One season = one run (45–90 minutes): a generated map of 40–60 stops in 8 biomes, seasons and weather.
- 40 goods with per-market supply/demand that reacts to your trades, rumours, spoilage, contraband.
- Caravan: 6 camel breeds, 50 crew with roles/skills/morale/wages and personal stories, 80 items.
- 414 events (incl. a 5-part storyline per faction and late-season arcs), 30 enemy types in readable turn-based encounters with peaceful exits, 12 factions,
  60 contract templates, a rival caravan AI, and a Grand Contract to win the season.
- The Pearl Coast region: islands and pearl beds joined by sea lanes, dhow fares, tides, pearl diving.
- Meta: 8 starting caravans, 5 regions, New Game+ legacy ranks (8 perks), a 10-rung challenge ladder, 10 season conditions, 40 achievements, daily season, share codes,
  history and statistics, 20-step interactive tutorial.
- Procedural vector art, synthesised audio and maqam music, gamepad-first navigation (ROG Ally X via XInput),
  remappable keys, text scaling, reduced motion, colour-blind-safe price markers.
- Onboarding: first-launch introduction, the Caravan Guide (17 topics, "?" on every screen) and first-time tips.
- Mods: JSON content packs (goods, events, items, enemies, crew) with a validator — see `docs/MODDING.md`.

## Controls
| Action | Touch / mouse | Keyboard (remappable) | Gamepad |
|---|---|---|---|
| Move focus | — | Arrows / WASD | D-pad / left stick |
| Select | tap / click | Enter / Space | A |
| Back / close | close button / Android back | Esc / Backspace | B |
| Switch tabs | tap tab | Q / E | LB / RB |
| Menu | ☰ | M / F10 | Start |
| Map | drag, pinch or wheel to zoom, tap a stop | — | roads are listed in the side panel |

## Build and run
Release binaries in `release/` (APK, AAB, Windows zip) are stored with **Git LFS**: install it once
(`git lfs install`) before cloning, or run `git lfs pull` in an existing clone. Without it those files are small
pointer files. Downloading a file from the GitHub website works without LFS.

Requirements: JDK 17+ (built with 21), Android SDK platform 36 + build-tools 36 for Android
(`local.properties`: `sdk.dir=/path/to/android-sdk`). Gradle wrapper included (8.14.3).

```bash
./gradlew :composeApp:run                                   # play on desktop
./gradlew :engine:jvmTest                                   # engine tests (determinism, economy, content, maps)
./gradlew :composeApp:assembleDebug                         # Android debug APK
./gradlew :composeApp:assembleRelease :composeApp:bundleRelease   # minified APK + AAB (debug-signed until [OWNER] keys)
./gradlew :composeApp:createDistributable                   # desktop app image for the current OS
./gradlew :composeApp:packageMsi                            # Windows installer — run on Windows
./gradlew :composeApp:packageWindowsPortable -Pqafila.winJre=<Temurin-21-JRE-windows-x64.zip>   # portable Windows zip from any OS
./gradlew :engine:runSim --args="runs=10000 out=balance/report.md"   # balance simulation (bots)
./gradlew :engine:runTrace --args="SEED greedy peddler normal"       # one bot season, action by action
./gradlew :composeApp:screenshots --args="out=docs/screenshots/en lang=en w=1920 h=1080 density=1.5"
./gradlew :composeApp:audioCheck --args="build/audio"       # synthesise every sound to WAV
./gradlew :composeApp:generateIcons                         # render the procedural app icon
```
Build-environment note: if Gradle reports `Could not find …jar` for a Maven Central artifact, rerun with
`--refresh-dependencies`; `settings.gradle.kts` lists two Central mirrors for flaky networks.

Prebuilt test artifacts are in [`release/`](release/) (see `release/RELEASE_NOTES.md`).

## Project layout
```
engine/      pure Kotlin game engine (KMP jvm target): rules, content, bots, simulator — no UI dependencies
  content/   goods, places, factions, crew, items, enemies, contracts, events (Kotlin DSL), achievements, tutorial
  sim/       deterministic engine: markets, travel, events, combat, contracts, rival AI, scoring
  bot/       headless players used for tests and balance
composeApp/  Compose Multiplatform UI shared by Android and desktop; platform code in androidMain/desktopMain
docs/        content authoring spec, privacy policy, store drafts, screenshots
balance/     simulation reports and tuning notes
```
Docs: [DECISIONS.md](DECISIONS.md) · [BUILD_LOG.md](BUILD_LOG.md) · [HANDOFF.md](HANDOFF.md) ·
[balance/BALANCE.md](balance/BALANCE.md) · [docs/CONTENT_SPEC.md](docs/CONTENT_SPEC.md) ·
[docs/PRIVACY.md](docs/PRIVACY.md) · [docs/store/](docs/store/)

## Determinism and saves
Every random decision uses seeded xoshiro256** streams stored in the save, so the same seed and the same
choices reproduce the same season (tested byte-for-byte). Saves are versioned JSON envelopes written
atomically (temp file → fsync → atomic rename, previous version kept as `.bak`) in 3 independent slots;
seasons can be exported/imported as files. A share code (`QF2-…`, carrying the exact seed, region and map size) reproduces a season on any device: engine math uses only IEEE basic operations
(`DetMath`), and a JVM-vs-native check (`CrossPlatformTest` + the linuxX64 binary) confirms bit-identical seasons.
The engine also compiles for iOS; the remaining app-shell work is listed in `docs/IOS.md`.

## Release checklist ([OWNER] items)
- [OWNER] final application id (currently `app.qafila.game`) and desktop vendor name in `composeApp/build.gradle.kts`.
- [OWNER] Android upload key + Play App Signing; replace the debug signing config of the `release` build type.
- [OWNER] Google Play and Steam accounts, store assets, rating questionnaires — drafts in `docs/store/`.
- [OWNER] contact email in `docs/PRIVACY.md`.
- Nothing has been uploaded or published.

## Licences
- Game code and content: © 2026 [OWNER]. All rights reserved unless the owner chooses otherwise.
- Fonts (bundled): IBM Plex Sans Arabic — © 2017 IBM Corp., SIL Open Font License 1.1;
  Aref Ruqaa — © 2015–2020 The Aref Ruqaa Project Authors, SIL Open Font License 1.1.
- Kotlin, kotlinx.serialization, kotlinx.coroutines, Compose Multiplatform, AndroidX — Apache License 2.0.
- JNA (desktop, XInput) — Apache License 2.0 (dual-licensed with LGPL 2.1; used under Apache 2.0).
- Skia via Skiko — BSD 3-Clause.
- Windows portable build bundles Eclipse Temurin JRE — GPLv2 with the Classpath Exception (`runtime/legal`).
- No third-party images or audio: all art is drawn in code and all sound is synthesised at runtime.
Full licence texts: [`licenses/`](licenses/) and in-game under Credits & Licences.
