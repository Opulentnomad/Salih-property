# HANDOFF — «قافلة: دروب الجزيرة»

## Exact state (latest checkpoint)
- Phases 1–7 complete and committed on `claude/gracious-sagan-y759rp`.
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

## Next phase: 8 — Release pack (prepare, do not publish)
Android release AAB/APK (`./gradlew :composeApp:bundleRelease :composeApp:assembleRelease`, signed with the
debug key until [OWNER] signing is provided), Windows build (`packageMsi` must run on Windows; a portable zip
with a jlinked Windows runtime can be assembled from Linux), store/Steam page drafts AR+EN, screenshot set from
the real game (`:composeApp:screenshots`), privacy statement, README with build/run/sim commands and licences.

## Open risks
- Balance tuned by bots (see balance/BALANCE.md); real-player playtesting is still the best next check.
- Windows build must be produced on Windows (`./gradlew :composeApp:packageMsi`); cross-building from Linux is
  not supported by jpackage.
- XInput code path is untested on real hardware in this environment (no Windows host).
