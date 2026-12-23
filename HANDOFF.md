# HANDOFF — «قافلة: دروب الجزيرة»

## Exact state (latest checkpoint)
- Phases 1–3 complete and committed on `claude/gracious-sagan-y759rp`: deterministic engine, economy +
  caravan systems with invariant tests, and a playable Compose Multiplatform game (Android APK + desktop).
- Content in main: 40 goods, 21 archetypes, 94 place names, 12 factions, 6 breeds, 8 caravans, 10 modifiers,
  80 items, 30 enemies (merged from a workstream), 8 core crew, 3 contract templates, 2 core events,
  2 achievements, 1 tutorial step.
- Five content workstreams stopped mid-way when the account hit its usage limit. Their partial,
  **uncommitted** files are on disk in git worktrees (review before merging):
  - `.claude/worktrees/agent-ae246aae3480e115d` — crew A (12 new) + 40 crew story events (`content/data/CrewA.kt`, `CrewCore.kt`, `TraitsA.kt`, `content/events/CrewEventsA.kt`)
  - `.claude/worktrees/agent-acb49dcb9970a2ced` — crew B (20 new) + 40 crew story events (`CrewB.kt`, `TraitsB.kt`, `CrewEventsB.kt`)
  - `.claude/worktrees/agent-a9bca7d38e2abaac3` — 60 contract templates + 56 town/arrival/camp events (`Contracts.kt`, `TownEvents.kt`)
  - `.claude/worktrees/agent-a59e7ed04b5952118` — 57 desert travel events (`DesertEvents.kt`)
  - `.claude/worktrees/agent-ae0650a05bbb50ad5` — 57 highland/coast/wadi/steppe + ruins events (`LandsEvents.kt`)
  Each owns only its listed files; the registry stubs in main already reference them. To integrate: copy the
  files into main, run `./gradlew :engine:jvmTest --tests qafila.ContentTest`, fix validator errors, commit.

## Build / run
```
./gradlew :engine:jvmTest                         # all engine tests (determinism, economy, content, maps)
./gradlew :engine:runSim --args="runs=2000"       # balance simulation report (add out=balance/report.md)
./gradlew :composeApp:run                         # desktop game
./gradlew :composeApp:assembleDebug               # Android test APK → composeApp/build/outputs/apk/debug/
./gradlew :composeApp:screenshots --args="out=docs/screenshots/dev lang=ar"
```
Android SDK: `local.properties` → `sdk.dir=/opt/android-sdk` (platform 36, build-tools 36.0.0).
If Gradle reports "Could not find …" for a Maven Central artifact, rerun with `--refresh-dependencies` (proxy
returns spurious 404s; mirrors are configured).

## Next phase: 4 — Events + encounters
1. Integrate the five content worktrees (above) or rewrite the missing parts; target 250 events, 40 crew,
   60 contract templates; ContentTest must pass.
2. Engine hooks still unread: Stat.SCOUT and Stat.STORM_PROTECT (items carry them) — wire into
   encounter chance / sandstorm penalties.
3. Then Phase 5 (art/audio/gamepad polish), 6 (achievements ×40, tutorial ×20, unlock shop UI is in place),
   7 (balance by simulation — bots currently win ~20% on easy with the greedy bot), 8 (release pack).

## Open risks
- Balance is early: greedy bot ≈20% wins on easy, ≈5% normal; thirst/hunger still common bot deaths.
- Windows build must be produced on Windows (`./gradlew :composeApp:packageMsi`); cross-building from Linux is
  not supported by jpackage.
- XInput code path is untested on real hardware in this environment (no Windows host).
