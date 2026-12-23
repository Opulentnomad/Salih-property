# Qafila 0.10.0 — test builds (not published)

New since 0.9.0: the Pearl Coast region (islands, pearl beds, sea lanes, tides, pearl diving, sea events);
150 more events (12 five-part faction storylines, 70 late-season events, 20 crew stories) and 10 new crew;
New Game+ legacies and a 10-rung challenge ladder; JSON content packs (mods) with an in-game import screen;
seeds now produce bit-identical seasons on every platform (JVM/native verified).

| File | What it is |
|---|---|
| `Qafila-0.10.0-android-release-test.apk` | Android, R8-minified release build, **signed with the debug key** for sideloading tests (minSdk 26, targetSdk 36, landscape). |
| `Qafila-0.10.0-android-release-test.aab` | Android App Bundle of the same build, debug-signed. Re-sign with the [OWNER] upload key before any store upload. |
| `Qafila-0.10.0-windows-x64-portable.zip` | Windows 10/11 x64 portable build: unzip anywhere and run `Qafila.bat`. Bundles Eclipse Temurin JRE 21.0.13.1 (SHA-256 verified against Adoptium) and Skia's Windows natives. Saves go to `%APPDATA%\Qafila`. |
| `SHA256SUMS` | Checksums of the files above. |

Installers (`.msi` / `.exe`) are produced on a Windows machine with `./gradlew :composeApp:packageMsi` or
`packageExe` (jpackage cannot cross-build them from Linux).

Verification done in the build environment (Linux, no GPU, no Android emulator):
- Engine test suite green; 10,000-run balance simulation; desktop app launched and measured under Xvfb.
- The Windows jar set was smoke-tested by swapping in Linux Skia natives (game started and rendered a season).
- APK/AAB contents and signature inspected with apkanalyzer/apksigner. **Not yet run on a physical Android device
  or on Windows hardware** — please smoke-test both (and the XInput path on a ROG Ally X).
