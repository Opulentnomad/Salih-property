# HANDOFF — «قافلة: دروب الجزيرة»

## Exact state (latest checkpoint)
- **Phases 1–8 complete** and committed on `claude/gracious-sagan-y759rp`; test artifacts in `release/`.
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

## Next steps (stretch, in order)
S1 ✅ Pearl Coast, S3 ✅ legacies + challenge ladder, S4 ✅ JSON mods, S5 engine-level ✅ (iOS shell: docs/IOS.md). S2 ✅ (+150 events, +10 crew). All stretch goals done except the iOS app shell (needs a Mac). Remaining (was: S2 +150 events and +10 crew, S3 New Game+ legacies and a challenge ladder, S4 JSON content packs
(`ContentPack` and `ContentValidator` already exist — needs a loader + UI), S5 iOS target.

Before any store submission: run the release APK on a physical Android device and the portable build on
Windows/ROG Ally X (not possible in this environment), then apply the [OWNER] items in README.

## Open risks
- Balance tuned by bots (see balance/BALANCE.md); real-player playtesting is still the best next check.
- Windows installers must be produced on Windows (`./gradlew :composeApp:packageMsi`); the portable zip is
  assembled cross-platform. Neither has been run on real Windows hardware yet.
- The release APK has not been run on a device (no emulator/KVM here).
- XInput code path is untested on real hardware in this environment (no Windows host).
