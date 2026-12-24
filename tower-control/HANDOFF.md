# HANDOFF — Tower Control: Saudi Skies

## Status: Phase 2 complete (full campaign); Phase 3 pending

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

### Phase 2 (done, verified: test + lint + assembleDebug green)
- Airports Taif (crosswind + mountain no-fly zones), Abha (fog), Jeddah (two runways,
  heavies, departures, sea), Dammam (helipads, emergencies), Riyadh (crossing runways,
  closures, wind shifts). 30 stages + Madinah/Jeddah Hajj specials (data in Campaign.kt).
- Bot completes all 30 regular stages; Hajj stages reported as expert.
- Save v2: upgrades + points; v1 -> v2 migration credits a point per existing star.
- Hangar screen: 3 upgrade lines x 3 levels, aircraft collection with star unlocks.
- Per-airport backdrops.
