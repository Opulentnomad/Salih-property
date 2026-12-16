# SANAD — Testing

## How tests run

There is no Android emulator in the cloud build machine (no hardware virtualization). Tests therefore run on the computer's Java VM:

* **Pure Kotlin tests** (`domain`): ordinary JUnit.
* **Android tests** (`app`, `data`, `core:*`): **Robolectric**, which simulates Android (API 36) on the JVM. This covers Room databases, DataStore, and Jetpack Compose UI.
* **Screenshots:** Robolectric native graphics + **Roborazzi** render the real screens to PNG.

Manual testing on a real phone or emulator is still required (see the report for each phase).

Run everything **in the project folder**: `./gradlew test`.

## Phase 1 results (2026-12-16): 32 tests, 0 failures

| Module | Test class | Tests | What it proves |
|---|---|---|---|
| domain | `DatasetChecksumVerifierTest` | 6 | SHA-256 correct (standard "abc" vector). A file matches only its independently stored trusted value. Modified files are rejected. Unknown datasets are **rejected, not accepted**. Phase 1 trusts no dataset. |
| core:database | `ContentDatabaseTest` | 5 | Content DB starts **empty** (0 Hadith, no dataset). All 13 tables exist. The search index uses FTS4 + unicode61. Foreign keys are enforced (an orphan record is rejected). `hadith.key` is unique. |
| core:database | `UserDatabaseTest` | 3 | Duplicate bookmarks are ignored. Deleting a group keeps its bookmarks. Search history can be cleared. |
| core:designsystem | `PaletteTest` | 5 | The 5 official colors plus #7A5C24 are exact. Light/dark role mapping. All text color pairs meet WCAG AA (≥ 4.5:1). Antique Gold on Ivory is confirmed decorative-only (< 3:1). |
| data | `DataStorePreferencesRepositoryTest` | 2 | Theme defaults to "follow system". Each theme choice is stored and read back. |
| app | `ManifestPermissionTest` | 1 | The app requests **no INTERNET** and no network-state permission. |
| app | `DesignTokenUsageTest` | 2 | No color literal exists outside `SanadPalette.kt`. XML brand colors match the palette. |
| app | `ThemeTest` | 2 | The light theme is Ivory/Charcoal. The dark theme is dark background/Ivory. |
| app | `AppNavigationTest` | 4 | The interface is Arabic and **RTL** (Home tab sits right of Library). All 5 tabs navigate. Settings opens from Home and **saves** the theme choice. Back works. Arabic accessibility labels exist on icon buttons and tabs. |
| app | `ScreenshotTest` | 2 | Renders 6 screens × light/dark at 393×852dp. |

All test data is **neutral and non-religious** (e.g. "TEST RECORD", "test:1"). No Hadith text is used anywhere.

Also checked manually by inspecting the built APK with `aapt2`: the package is `com.sanad.hadith`, targetSdk 37, and no INTERNET permission. The only permission listed is AndroidX's internal `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, a signature-protected permission the app uses to protect its own broadcasts. It gives no network access.

## Static analysis

`./gradlew :app:lintDebug` reports **0 issues** (2026-12-16). Two warnings were handled:
- `AppBundleLocaleChanges`: fixed by disabling language splits in the app bundle.
- `ObsoleteSdkInt` on `mipmap-anydpi-v26`: renaming the folder as suggested made the build fail (AAPT could no longer find the launcher icon), so the folder is kept and the check is ignored for that path only (`app/lint.xml`).

## Not yet tested (honest list)

* Running on a real device or emulator (no emulator here) → **you** need to do this (see the report).
* TalkBack screen-reader walkthrough, large font scaling, and tablets / multiple screen sizes → Phase 6.
* Airplane-mode test → there is nothing online to break yet (no network permission). A formal test comes in Phase 6.
* Search, verification, and import tests → Phases 2–3 (those features don't exist yet).
* Search quality metrics → only with a reviewed test corpus. **Not measured. No numbers are claimed.**
