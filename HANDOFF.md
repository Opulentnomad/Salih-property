# HANDOFF — «قافلة: دروب الجزيرة»

## Exact state (latest checkpoint)
- Phases 1–6 complete and committed on `claude/gracious-sagan-y759rp`.
- Content: 252 events, 40 crew (+stories), 80 items, 30 enemies, 60 contract templates, 40 goods, 12 factions,
  8 caravans, 10 modifiers, 40 achievements, 20-step tutorial, 4 regions.
- All content workstreams are merged or superseded; their worktrees under `.claude/worktrees/` can be deleted.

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

## Next phase: 7 — Balance by simulation
Run `./gradlew :engine:runSim --args="runs=10000 out=balance/report.md"`. Current state: bots rarely complete the
grand contract because net growth ≈ 0 (see Checkpoint 4 money flow). Levers: grand-contract size/fee per
difficulty, supply prices, wages, bot gear spending, contract rewards, event frequency (~36/run), market depth.
Targets: greedy bot ≥50% wins on easy, 20–35% on normal; random bot ~0%. Then Phase 8 (release pack).

## Open risks
- Balance is early: greedy bot ≈20% wins on easy, ≈5% normal; thirst/hunger still common bot deaths.
- Windows build must be produced on Windows (`./gradlew :composeApp:packageMsi`); cross-building from Linux is
  not supported by jpackage.
- XInput code path is untested on real hardware in this environment (no Windows host).
