# SANAD — Testing

## How tests run

There is no Android emulator in the cloud build machine (no hardware virtualization). Tests therefore run on the computer's Java VM:

* **Pure Kotlin tests** (`domain`, `core:arabic`, `tools:dataset-builder`): ordinary JUnit.
* **Android tests** (`app`, `data`, `core:*`): **Robolectric**, which simulates Android (API 36) on the JVM. This covers Room databases, DataStore, and Jetpack Compose UI.
* **Screenshots:** Robolectric native graphics + **Roborazzi** render the real screens to PNG.

Manual testing on a real phone or emulator is still required (see the report for each phase).

Run everything **in the project folder**: `./gradlew test`.

## Phase 2 results (2026-12-16): 75 tests, 0 failures

New or changed in Phase 2 (the Phase 1 tests below still pass):

| Module | Test class | Tests | What it proves |
|---|---|---|---|
| core:arabic | `ArabicNormalizerTest` | 10 | Diacritics/tatweel removed; alef, yaa, taa-marbuta, hamza-seat forms unified; Arabic-Indic digits; punctuation collapsed; offset map points into the original; idempotent; phrase and prefix highlighting (including trailing diacritics); FTS queries cannot inject operators; snippets keep highlights aligned. |
| tools:dataset-builder | `DatasetBuilderTest` | 14 | CSV and JSON packages build; **text stored byte-for-byte and its SHA-256 equals the hash of the source field**; record count equals source count; provenance on every record; schema identity equals Room's; FTS filled. **Rejected, with no output DB:** duplicates, dangling chapter/hadith references, count mismatch, invalid UTF-8, file checksum mismatch, missing licence, fixture without flag. A failed run leaves a previous DB unchanged. Reports written. |
| data | `LibraryAndSearchRepositoryTest` | 8 | A DB produced by the builder opens in Room and reports "installed"; collections/chapter tree; keyset paging in source order; details with path, references, provenance and **no invented grading**; deterministic record of the day; exact phrase ignoring diacritics with correct highlight in the original; prefix search; collection filter; chapter filter including sub-chapters; paging; empty and no-match queries. |
| data | `BundledDatasetInstallerTest` | 4 | Installs only when the trusted SHA-256 matches; no trusted value = not installed; mismatch leaves the existing DB unchanged; fixtures never installed. |
| app | `LibraryAndSearchUiTest` | 4 | Tap-through Library → collection → chapter → record shows the exact text, "no grading in dataset" and "About this record"; record of the day on Home; search with highlight and the "no result" message; chapter filter. |
| app | `ShippedAssetsTest` | 1 | No database or fixture data is in the app's assets or main sources. |
| app | `ScreenshotTest` | 4 | Empty (as shipped) and neutral-fixture screens, light/dark → `docs/screenshots/phase2/`. |

All search/import tests use the **neutral fixture** (`fixture-neutral`: invented sentences about books and libraries — not religious content). No Hadith text is used anywhere.

Search-quality metrics (precision/recall) are **not measured**: that needs a reviewed query set (Phase 3, reviewer needed).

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

`./gradlew :app:lintDebug` reports **0 issues** (re-checked after Phase 2, 2026-12-16). Two warnings were handled:
- `AppBundleLocaleChanges`: fixed by disabling language splits in the app bundle.
- `ObsoleteSdkInt` on `mipmap-anydpi-v26`: renaming the folder as suggested made the build fail (AAPT could no longer find the launcher icon), so the folder is kept and the check is ignored for that path only (`app/lint.xml`).

## Not yet tested (honest list)

* Running on a real device or emulator (no emulator here) → **you** need to do this (see the report).
* TalkBack screen-reader walkthrough, large font scaling, and tablets / multiple screen sizes → Phase 6.
* Airplane-mode test → there is nothing online to break yet (no network permission). A formal test comes in Phase 6.
* Import of a **real** licensed dataset → not possible yet (no source approved). Performance with a full-size collection (tens of thousands of records) is therefore **not measured**.
* Verification feature tests → Phase 3.
* Search quality metrics → only with a reviewed test corpus. **Not measured. No numbers are claimed.**
