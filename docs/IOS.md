# iOS (stretch S5) — status and remaining work

**Status: the shared engine is iOS-ready and proven; the iOS app shell is not built.** No macOS/Xcode host is
available to this project's build machine, and the spec says to build iOS only if the toolchain is available.

## Verified here
- `./gradlew :engine:compileKotlinIosArm64 :engine:compileKotlinIosSimulatorArm64 -Pqafila.native=true
  -Pkotlin.native.enableKlibsCrossCompilation=true` — the whole game engine (rules, content, map generation,
  bots, saves, mods) compiles to iOS device and simulator klibs from Linux.
- `./gradlew :engine:linkDebugExecutableLinuxX64 -Pqafila.native=true` builds a native binary that plays 40
  fixed bot seasons (4 regions, 3 difficulties, all caravans); its bit-exact end-state hashes are identical to
  the JVM's (`CrossPlatformTest` writes `engine/build/crosscheck-jvm.txt`; the binary prints the same lines).
  This guarantees a seed / daily / share code produces the same season on Android, desktop and iOS.
  - Found and fixed on the way: a sort whose key drew random numbers (draw count depended on the platform's
    sort algorithm), and library `pow`/`hypot` replaced by `DetMath` (IEEE basic operations only).

## Remaining work (on a Mac with Xcode 16+)
1. `composeApp/build.gradle.kts`: add `iosArm64()`, `iosSimulatorArm64()` with
   `binaries.framework { baseName = "ComposeApp"; isStatic = true }` and enable the same targets in `:engine`.
2. `composeApp/src/iosMain/kotlin/qafila/app/`:
   - `MainViewController.kt`: `fun MainViewController() = ComposeUIViewController { QafilaApp(IosPlatform) }`.
   - `IosPlatform`: `Storage` over `NSFileManager` in Application Support (write to `name.tmp`, then
     `replaceItemAtURL` for atomic saves, keep `.bak`), `exportText/importText` with `UIDocumentPickerViewController`,
     `AudioOut` with `AVAudioEngine` + `AVAudioPlayerNode` scheduling the synthesized PCM (`SynthBank` output is
     44.1 kHz mono 16-bit), `Pad` via `GCController` (extended gamepad → the existing `Pad` buttons), language
     from `NSLocale`.
3. `iosApp/` Xcode project (the KMP wizard template) embedding the framework; landscape-only, status bar hidden,
   `UIRequiresFullScreen`, no permissions, no network entitlements.
4. Fonts and licence texts already ship as Compose resources; nothing else to port.
Estimated effort: 1–2 days, plus device testing.
