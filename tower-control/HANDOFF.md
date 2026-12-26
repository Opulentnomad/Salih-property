# HANDOFF — Tower Control: Saudi Skies

## Status: test build 1.3.0 (third round of feedback applied)

1.3.0 fills any screen with the radar, supports foldables and gives each airport its own tune.

1.2.0 makes every emergency savable, eases all stages and adds a relaxed difficulty.

1.1.0 adds five airplane sizes, synthesized music, entry arrows, a ×2 speed button and score
popups; see "Changes in 1.1.0" in README.md. The original three phases are below.

Verified in the build environment: `./gradlew test lint assembleDebug assembleRelease bundleRelease`
is green. **Not verified on a real device**: no
device or emulator was available (no hardware virtualization).

- Phase 1: engine, Madinah (5 stages plus tutorial), core UI, saves, AR/EN, icon.
- Phase 2: Taif, Abha, Jeddah, Dammam and Riyadh as data (departures, helipads, fog, no-fly
  zones, closures, wind shifts), Hajj specials, upgrades, hangar and collection, save v2.
- Phase 3: endless (per airport), daily challenge (date seed), leaderboard and streak, save v3,
  results per mode, release-optimized tester APK in `dist/`, README, TESTING.md (Arabic).

## Next steps (suggested)
1. First real-device playtest: touch feel, frame rate at peak traffic, audio and haptics.
2. Tune `Balance.kt` and `Campaign.kt` from tester feedback (questions in TESTING.md).
3. Publishing (deferred): release keystore, privacy policy URL, store listing.
