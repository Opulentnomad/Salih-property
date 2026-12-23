# HANDOFF — Tower Control: Saudi Skies

## Status: Phase 1 complete (vertical slice, Madinah)

Done and verified in this environment (`./gradlew test lint assembleDebug` green):
- Gradle project: `:engine` (pure Kotlin, no Android deps) + `:app` (Compose).
- Engine: fixed 60 Hz deterministic sim, seeded RNG, path drawing/following with class
  turn radius, approach validation (±25°, live green/amber/red verdicts), separation with
  1.5 s warning grace, fuel/diversion, runway occupancy + go-around, wind (tailwind/crosswind),
  scoring/combo/stars, emergencies, tutorial steps, autopilot bot.
- Madinah: 5 data-driven stages (tutorial in stage 1). Bot completes all 5.
- UI: home, airports, stages, game (HUD, pause, radio banner, verdict chip, tutorial
  card), results (stars, breakdown, strike causes), settings, about. Arabic RTL + English.
- Save data: DataStore + versioned JSON codec with migration framework.
- Synthesized sounds; Compose haptics; icon (vector adaptive + mono + legacy + 512 PNG).
- Merged manifest: no INTERNET / AD_ID (only androidx's app-private
  DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION).

Remaining: Phase 2 (5 airports, departures, helicopters, weather, upgrades, unlocks),
Phase 3 (endless, daily, Hajj stages, leaderboard, shareable APK, README, TESTING.md).
