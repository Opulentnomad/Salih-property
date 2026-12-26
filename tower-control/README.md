# «برج المراقبة» — Tower Control: Saudi Skies

An offline Android air-traffic-control game. Draw each aircraft's path with a finger to land
it safely, and later guide departures out, at six Saudi airports. Portrait, one hand, night
radar. **No internet permission, no ads, no purchases, no analytics, no accounts.**

Status: **test build 1.3.0**, made for playtesting. Store publishing is deliberately deferred.

## Contents

| Path | What |
|---|---|
| `engine/` | Pure-Kotlin game engine (no Android code): simulation, path geometry, separation, runways, wind, scoring, stage data, save format, bot |
| `app/` | Android app (Kotlin + Jetpack Compose, Canvas rendering, DataStore, synthesized sound) |
| `tools/icon/` | Icon source (`gen_icon.py`) and rasteriser (`render_icons.js`) |
| `icon-export/ic_launcher_512.png` | 512×512 icon export |
| `dist/` | Ready-to-share test APK |
| `TESTING.md` | Arabic tester guide |
| `HANDOFF.md` | Phase status, for resuming work |

## Build and run

Requirements: JDK 17 or newer, Android SDK with platform 36 (Android Studio provides both).
Point Gradle at the SDK with `local.properties` (`sdk.dir=/path/to/Android/sdk`) or `ANDROID_HOME`.

```bash
./gradlew test lint assembleDebug
```

```bash
./gradlew assembleRelease
```

- `app/build/outputs/apk/debug/app-debug.apk`: debuggable build (about 13 MB, slower).
- `app/build/outputs/apk/release/app-release.apk`: **the tester build** (about 1.5 MB). It is
  minified with R8 and runs much faster, but is still signed with the debug key (see below).
- `./gradlew bundleRelease` makes an AAB too; it is not needed for testing.

Install on a phone connected by USB:

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

## Making and sharing a new test APK

1. Raise `versionCode` (and `versionName` if you like) in `app/build.gradle.kts`.
2. Run `./gradlew assembleRelease`.
3. Copy `app/build/outputs/apk/release/app-release.apk` to something like
   `dist/TowerControl-1.3.1-test.apk` and send it (WhatsApp, Drive or any file link).
4. Testers follow `TESTING.md` (Arabic) to install it.

### What "debug-signed" means for testers

Every APK must be signed. Test builds use the **debug key of the computer that built them**
(`~/.android/debug.keystore`, created automatically by the Android tools). So:

- A new test APK installs **over** the previous one, keeping progress, only if both were built
  on the same computer (same debug key) and the new `versionCode` is not lower.
- If a build comes from a different computer, Android refuses the update ("App not installed",
  conflicting signature). Testers must uninstall first, which **erases their progress**.
- Keep building test versions on one machine, or back up its `debug.keystore`.
- Debug keys are fine for testing, never for a store. Production signing (an upload key,
  Play App Signing) is a deferred publishing step. No keystore or password is in this repo,
  and none should be committed.

## Architecture

```
app (Compose UI) ──observes──▶ engine.GameEngine (pure Kotlin)
   │  touch → pick/beginDraw/extendDraw/commitDraw        │ step() at fixed 60 Hz
   │  frame loop (withFrameNanos + accumulator)            │ events → sound/haptics/banners
   ▼                                                       ▼
FieldRenderer (Canvas)                          Campaign / Modes (data) · Balance (numbers)
```

- **Deterministic simulation.** `GameEngine.step()` advances exactly 1/60 s. The UI feeds real
  time into an accumulator, clamped to 0.1 s per frame so resuming never causes a traffic
  jump, and renders interpolated poses. Difficulty never depends on the display's frame rate.
  All randomness comes from `Rng` (SplitMix64) seeded per stage, so the same seed and the same
  inputs give the same traffic and outcome (`DeterminismAndBotTest`).
- **Inputs** are applied between ticks: `pick` (≥ 48 dp radius, nearest wins) → `beginDraw` →
  `extendDraw` (the path is drawn about 30 dp above the fingertip, with the offset ramping in)
  → `commitDraw`. `PathValidator` grades the path live: green (valid), amber (marginal,
  accepted), red (invalid, discarded on release; the aircraft keeps its previous route).
- **Rendering** (`game/FieldRenderer.kt`) reuses its paths, text layouts and brushes, so the
  draw loop allocates nothing in steady state. The base field is 1000 × 1760 units, scaled
  uniformly, with the sky extended to fill the screen.
- **Saves** (`engine/SaveData.kt`, `app/data/SaveStore.kt`): DataStore file holding versioned
  JSON. `SaveCodec.migrate` upgrades older versions step by step (v1 → v2 credits upgrade
  points for stars already earned; v2 → v3 adds the leaderboard and daily records).
- **Strings** live in Android resources (`values/`, `values-ar/`). Lint's `MissingTranslation`
  check guarantees both languages are complete. The in-app switch provides a localized context
  and the layout direction without restarting the activity.
- **Sound** (`audio/SoundSynth.kt`) is generated as PCM in code and played through `AudioTrack`
  on a background thread. There are no audio files. Haptics use Compose's `LocalHapticFeedback`
  (no `VIBRATE` permission).

## Balance and content: where to tune

- `engine/.../Balance.kt`: **every gameplay number**, documented: class speeds, turn radii,
  fuel, separation distances, grace time, approach tolerance, wind limits, scoring, upgrade
  effects and costs.
- `engine/.../Campaign.kt`: airports (runways, helipads, exits, no-fly zones) and all stages as
  data: traffic phases (calm, peak, relief), class mix, departures, emergencies, wind and wind
  shifts, fog, night, closures, goals. **Adding a stage is adding data here.**
- `engine/.../Traffic.kt` (`object Endless`): endless-mode escalation.
- `engine/.../Modes.kt`: daily challenge and endless stage generation.
- `engine/.../Progression.kt`: star gates for airports and aircraft classes, upgrade buying,
  leaderboard and streak rules.

After changing numbers, run `./gradlew :engine:test`. `everyCampaignStageIsCompletableByTheBot`
plays all 32 stages with a simple autopilot and prints a table (moves, strikes, score, time).
All 30 regular stages must be completable by the bot; the two Hajj specials are reported only.

## Changes in 1.3.0

- **The radar fills the whole screen.** The airport layout is fixed, and the sky around it extends to
  the exact shape of the canvas (`FieldTransform`, `GameEngine.setBounds`): taller on phones, wider on
  unfolded foldables and tablets. Arrivals enter and departures leave at the real screen edge, and
  fuel scales with the size of the sky. System bars are hidden during a shift.
- **Foldables:** opening or closing the device mid-shift adapts traffic, routes and exits and pauses
  the game. Menus use two columns on wide screens; the HUD has a compact form for cover screens.
  `ScreenShapesTest` plays every regular stage on four screen shapes.
- **A tune for every airport** (`audio/MusicTheme.kt`): its own scale, tempo, rhythm and lead
  instrument, heard from the stage list to the results screen.
- The daily challenge has the same aircraft, timing and wind for everyone, but the entry points follow
  each screen's edges.

## Changes in 1.2.0 (second playtest)

- **Emergencies are always savable.** Before, fuel was cut to about half regardless of distance, and
  most emergencies could not reach a runway at all. Now the remaining fuel is at least the flying
  time to a usable runway × 1.35, plus 24 s to react (`Balance.EMERGENCY_*`).
  `EmergencyFairnessTest` checks every class, on every stage, from eight places on the field.
- **Easier stages:** 20 % more fuel and 15 % more time between aircraft everywhere (`FUEL_SCALE`,
  `SPAWN_INTERVAL_SCALE`); new traffic order for Jeddah 3 and Riyadh 5, which were unfairly hard.
- **Relaxed difficulty** in settings (campaign only): slower, lighter traffic and more fuel.
- `BalanceSweepTest` plays each stage's real traffic 12 times at different bot paces, in both
  difficulties.

## Changes in 1.1.0 (from the first playtest)

- **Five airplane sizes** (very small, small, medium, large, very large) plus the helicopter, each with
  its own silhouette, speed, turn radius and rollout. Mixed sizes start in Madinah. A size gap also
  adds separation (wake turbulence, `Balance.WAKE_PER_SIZE_STEP`).
- **Original music** rendered in code (`audio/MusicSynth.kt`, maqam Hijaz): a calm layer everywhere and
  a drum layer that fades in with traffic (`MusicPlayer.tension`). It has its own switch in settings,
  and stays silent if other music is already playing when the app opens.
- **Entry arrows:** each arrival is announced at its exact entry point for at least 3 s, with its size.
- **×2 speed** button; any warning, strike, emergency or go-around returns to normal speed.
- Floating points at each landing and departure.
- Fixed: some headings were drawn in black on the dark background.

## Design decisions (made without asking, as the brief allowed)

- **Strikes:** the brief says "three safety strikes end the run; the fourth strike is game
  over". Implemented as: three strikes are absorbed and shown on the HUD, and the **fourth ends
  the run** (`Balance.MAX_STRIKES_TOLERATED = 3`, a one-line change).
- **Warnings before strikes:** every strike needs a visible and audible warning first. Separation:
  amber at the caution distance or on a predicted conflict, red on violation, and the strike only
  once the pair has been flagged for 1.5 s. Fuel: amber at 30 %, red at 14 %, then 1.5 s (plus
  Reserve-fuel upgrades) on empty. Occupied runway: if the warning ran less than 1.5 s before
  touchdown, the aircraft goes around **without** a strike.
- **After a separation strike** one aircraft (the later arrival, never an emergency) diverts and
  fades off the radar, so a single conflict cannot snowball. No crashes are ever shown.
- **Landing vs vector:** a path is a landing attempt only if it **ends** on a runway (or helipad).
  Paths may cross runways freely, since airborne traffic overflies them.
- **Departures** get a patience ring. If it runs out, the flight returns to the gate: the movement
  is lost and the combo resets, but it is not a strike (the brief lists exactly three strike types).
  A departure with a route waits automatically for a free runway and holds if a landing is due
  within 3 s.
- **Digits:** Latin digits everywhere, also in Arabic, to match callsigns and runway numbers.
- **Daily challenge** uses the device's local date. Every player gets the same airport, wind and
  traffic plan that day. Replays are allowed; the best score and the streak are kept.
- **Endless** opens per airport after its five stages. Ending a shift from the pause menu records
  the score.
- **Hajj-season specials** (Madinah, Jeddah) open after the airport's five stages and are never
  date-locked.
- **Portrait lock:** Android 16 ignores the orientation lock on large screens (≥ 600 dp). There the
  sky extends sideways, so the game stays playable in landscape too.
- **Project location:** the brief asked for an empty folder, but this repository already held an
  unrelated web app, so the game lives in `tower-control/`.

## Tests

- `engine` (JVM, fast): path following and turn radius, approach-angle validation, separation
  warning and strike timing, fuel and diversion, runway occupancy (landing vs departure), wind and
  tailwind rules, crosswind, scoring, combo and stars, determinism, daily-seed determinism,
  endless escalation, save migration v1 → v3, bot playthrough of every stage.
- `app` (Robolectric, JVM): Compose smoke tests for home → campaign → stage → results (with the
  stars saved and the next stage opened), the daily challenge, and Arabic UI. `ScreenshotTest`
  writes PNGs of menus and of the radar field of each airport to `app/build/screenshots/`.

## Known limitations

- **Not yet tested on a real device or emulator.** The build machine had no device and no
  hardware virtualization. Touch feel, performance, audio and haptics need the first playtest.
- There is no automated test for pause and resume: the game loop animates every frame, so the
  Compose test harness never goes idle while it runs.
- The field asks Android to ignore the Back gesture at its side edges; this still needs checking on
  real devices with gesture navigation.
- The autopilot is a balance yardstick, not a strong player: stages are easier for humans than
  the bot's results suggest.

## Privacy

No data leaves the device. The merged manifest contains no `INTERNET` and no `AD_ID`
permission. The only entry is androidx's app-private `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`.
A privacy-policy URL and support email are deferred, along with publishing.

## Disclaimer

A game. It is not affiliated with any aviation authority, airport operator or airline, and it is
not for real navigation. Callsigns are fictional, and city and airport names are used
descriptively only.
