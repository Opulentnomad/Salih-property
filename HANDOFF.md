# HANDOFF — «قافلة: دروب الجزيرة»

## Exact state (latest checkpoint)
- **Phases 1–8 and stretch S1–S4 complete**; S5 done at engine level (iOS klibs build, JVM/native determinism
  verified); the iOS app shell needs a Mac (steps in `docs/IOS.md`). Branch `claude/gracious-sagan-y759rp`;
  test artifacts (v0.10.0) in `release/`.
- Content: 415 events, 50 crew (+stories), 80 items, 30 enemies, 60 contract templates, 40 goods, 12 factions
  (each with a 5-part storyline), 8 caravans, 10 modifiers, 40 achievements, 28-step guided season, 5 regions
  (incl. the Pearl Coast with sea lanes, tides and pearl diving), 8 legacy perks, a 10-rung challenge ladder,
  JSON content packs (`docs/MODDING.md`).
- All content workstreams are merged; their worktrees under `.claude/worktrees/` can be deleted.

## Build / run
`release/*.apk|*.aab|*.zip` are Git LFS files (`.gitattributes`), throughout the branch history (rewritten with
`git lfs migrate import`); `git lfs pull` fetches them. A fresh clone's history is ~11 MB.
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

## Next steps
- iOS app shell on a Mac (`docs/IOS.md`, ~1–2 days).
- Cross-platform check after engine changes: `./gradlew :engine:jvmTest --tests qafila.CrossPlatformTest` and
  `./gradlew :engine:linkDebugExecutableLinuxX64 -Pqafila.native=true`, then diff the binary's output with
  `engine/build/crosscheck-jvm.txt` (must be identical). Never call the RNG inside sort/compare selectors.
- Validate a mod pack: `./gradlew :engine:validateMod --args="docs/mods/saffron_route.json"`.

Before any store submission: run the release APK on a physical Android device and the portable build on
Windows/ROG Ally X (not possible in this environment), then apply the [OWNER] items in README.

## Open risks
- Balance tuned by bots (see balance/BALANCE.md); real-player playtesting is still the best next check.
- Windows installers must be produced on Windows (`./gradlew :composeApp:packageMsi`); the portable zip is
  assembled cross-platform. Neither has been run on real Windows hardware yet.
- The release APK has not been run on a device (no emulator/KVM here).
- XInput code path is untested on real hardware in this environment (no Windows host).
