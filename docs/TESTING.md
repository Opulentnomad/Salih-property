# SANAD — Testing

## How tests run

There is no Android emulator in the cloud build machine (no hardware virtualization). Tests therefore run on the computer's Java VM:

* **Pure Kotlin tests** (`domain`, `core:arabic`, `tools:dataset-builder`): ordinary JUnit.
* **Android tests** (`app`, `data`, `core:*`): **Robolectric**, which simulates Android (API 36) on the JVM. This covers Room databases, DataStore, and Jetpack Compose UI.
* **Screenshots:** Robolectric native graphics + **Roborazzi** render the real screens to PNG.

Manual testing on a real phone or emulator is still required (see the report for each phase).

Run everything **in the project folder**: `./gradlew test`.

## After Phase 6 (2026-12-16): OpenITI converter, 180 tests, 0 failures

| Module | Test class | Tests | What it proves |
|---|---|---|---|
| tools:dataset-builder | `OpenItiConverterTest` | 7 | Ordinal words 1–99, including spelling variants; non-ordinals are never guessed. Only the layout is removed, spacing inside a line is kept, and the introduction is skipped. Pages follow the end-of-page convention, and an unknown page is left empty. **Refused:** a wrong input SHA-256, an out-of-order or unreadable ordinal, a sub-heading in a record, an unknown line or markup, a missing header, a wrong record count, an empty record. A converted package builds, and the stored text equals the converted text. The output folder is never overwritten. The committed settings files are valid and carry the Creative Commons attribution (licence link and a note of changes). |

The fixture is invented, neutral sentences about a library, in OpenITI layout. `UserFeaturesUiTest.shareTextKeepsRecordTextUnchanged` now also checks the source-and-licence line in shared text.

## Phase 6 results (2026-12-16): 173 tests, 0 failures

Full run: `./gradlew assembleDebug :app:assembleRelease :app:bundleRelease test :app:lintDebug :app:recordRoborazziDebug`. All earlier tests still pass.

| Module | Test class | Tests | What it proves |
|---|---|---|---|
| app | `ScreenSizesAndAccessibilityTest` | 6 | Opens every screen on six simulated devices: small phone (320 dp); phone at **200%** font; small phone at 150% font; phone landscape; tablet; tablet landscape. The screens are home, library, collection, chapter, record, search (empty and with results), verify (input and result), saved, settings, data and licences. **On every screen it checks:** each button has a spoken label; each touch target is at least 48 dp; nothing runs off the screen; no text is cut off (except record previews, which are cut on purpose); no Arabic word is split across lines; there is a heading. Real text measurement (native graphics). |
| app | `ScreenSizesScreenshotTest` | 4 | Home, record, search results and saved, on four of these devices → `docs/screenshots/phase6/sizes/`. |
| app | `LicencesTest` | 2 | Each licence text is bundled, and the Bouncy Castle text holds its copyright. Every font file in the app is covered by an OFL text. Settings → Licences → opening Bouncy Castle shows its text. |
| app | `NoNetworkCodeTest` | 1 | The app's own code (every shipped module) uses no network classes: URL, HttpURLConnection, sockets, SSL, OkHttp, Ktor, Retrofit, WebView, DownloadManager or ConnectivityManager. |
| data | `LargeDatasetPerformanceTest` | 1 | Builds, signs and installs **40,000 generated neutral records**, then times reading, search and verification (table below). Generous limits catch only large regressions. |
| app | `ScreenshotTest` | 6 (changed) | Now writes to `docs/screenshots/phase6/`. Adds Settings with the licences card and the licences screen. |

**Interface bugs these tests found, now fixed:**
- At large fonts, the Saved tabs and the bottom navigation labels split words.
- At 150% font on a small phone, the «مسح القائمة» (clear list) button split its words.
- On short screens, the search results stayed hidden under the keyboard and search box.

### Performance (computer, not a phone)
40,000 records; database 65 MB; signed package 9 MB. Measured on the build machine's JVM with Robolectric. **A phone will be slower**; these numbers only show the order of size. The test writes the full table to `data/build/reports/performance.md`.

| Operation | First time | Median of 5 |
|---|---|---|
| Build database | 9,657 ms | — |
| Sign package | 2,235 ms | — |
| Install (7 checks) | 2,615 ms | — |
| Atomic switch | 6 ms | — |
| List collections | 97 ms | — |
| First page of 50 records | 10 ms | 2 ms |
| Record of the day | 67 ms | 54 ms |
| Record details | 26 ms | 13 ms |
| Search: common word | 291 ms | 6 ms* |
| Search: two words | 95 ms | 3 ms* |
| Search: exact phrase | 16 ms | 3 ms* |
| Search: page at offset 1,000 | 47 ms | 8 ms* |
| Verify a whole record | 212 ms | 186 ms |
| Verify 10 words | 116 ms | 120 ms |
| Verify, no match | 57 ms | 55 ms |

\* Repeated searches are served from the database cache. The first time is the realistic number.

### Release build checks
- **R8 release build and AAB** build successfully. The release APK is 2.9 MB; the debug APK is 18.7 MB.
- **R8 and the signature check:** `bash tools/r8-smoke/run.sh` runs the package code before and after R8 shrinking. Both runs pass: the RFC 8032 vector, a valid package, and the wrong-key, no-key, tampered and truncated packages, which are all refused.
- **Signing:** tested with a **throwaway** key. `apksigner verify` accepted the APK and `jarsigner -verify` accepted the AAB. The throwaway key was then deleted.
- **Permissions:** `aapt2 dump permissions` on the debug and release APKs shows **no INTERNET**. It shows only Android's internal `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, which AndroidX adds and which no user sees.

## Phase 5 results (2026-12-16): 159 tests, 0 failures

New or changed in Phase 5 (earlier tests still pass). All packages in tests are signed with keys **created for the test**, and contain the **neutral fixture** only.

| Module | Test class | Tests | What it proves |
|---|---|---|---|
| core:datasetpackage | `PackageFormatTest` | 12 | Ed25519 matches RFC 8032 test vector 1. A signed package reads back intact. **Refused:** changed database, changed description, unsigned, wrong key, no trusted key, truncated (at any length, even cut only at the end), oversized database, wrong structure, malformed description. The stored signature is re-verified. |
| tools:dataset-builder | `PackagingTest` | 3 | `keygen` refuses to overwrite and makes the private key readable only by its owner. `pack` refuses unvalidated data, fixtures (without the test flag) and existing output. `verify-package` accepts the right key and refuses another. |
| core:database | `ContentSchemaConstantsTest` | 1 | The schema version and identity hash the app expects equal the exported Room schema. |
| data | `DatasetStoreTest` | 6 | A signed package installs and Room opens it, and the checks do not change the file's bytes. **Each bad package is refused at the right step, and the installed data stays exactly the same:** changed database (CHECKSUM), changed signature, unsigned, wrong key, truncated (SIGNATURE/FILE), wrong schema version and wrong identity hash (SCHEMA), wrong record count and wrong version (METADATA), changed record text with a matching file checksum (INTEGRITY), no trusted key, fixture refused. **A crash simulated at each of the 5 install points** leaves a working dataset: the old one before the switch, the new one after it. Rollback re-checks the previous dataset and refuses it if it was corrupted or its key is no longer trusted. Only two datasets are kept. An unreadable state file deletes nothing. |
| app | `DatasetsUiTest` | 3 | On the real screens, with the file picker simulated: choose → checks passed → activate → **the library shows the new data without a restart** → install a second version → roll back after confirmation. Wrong key, truncated file and changed text are refused and the step is named. With the shipped settings (no key), "no trusted key" is shown and a valid package is refused. |
| app | `ShippedAssetsTest` | 2 (+1) | Package files in the app's assets equal the `BundledPackages` list, and none can be shipped while no key is trusted. |
| app | `UserFeaturesUiTest` | 7 (changed) | The search-history test now waits, up to 5 seconds, for clearing to be written. It had checked too early. |
| app | `ScreenshotTest` | 6 (+2) | Now writes to `docs/screenshots/phase5/`. It adds the data screen as shipped (no key) and 7 scenes per theme: no data with a test key, checks passed, active dataset, import report, previous dataset, rollback confirmation, refused package. |

Removed: `BundledDatasetInstallerTest` (4 tests), together with the Phase 2 installer it tested. `DatasetStoreTest` covers its cases.

## Phase 4 results (2026-12-16): 135 tests, 0 failures

New or changed in Phase 4 (earlier tests still pass):

| Module | Test class | Tests | What it proves |
|---|---|---|---|
| core:database | `UserDatabaseTest` | 4 (rewritten) | One saved entry per key. A record can be in several groups, and deleting a group keeps the record. Deleting a saved record removes its group links. Notes, recents and history. |
| core:database | `UserMigrationTest` | 1 | **Migration 1 → 2** on real v1 data (a key in two groups, an ungrouped key, a note, a recent view, a search): everything is preserved, and the result matches the exported v2 schema. |
| data | `UserDataRepositoryTest` | 5 | Save/unsave and groups. Notes (an empty note deletes). Recents newest first and trimmed. Search history without duplicates, trimmed, cleared. **Saved keys missing from the installed dataset are kept and labelled, not deleted.** |
| data | `BackupRepositoryTest` | 2 | **Backup → wipe → restore → backup is identical** (apart from the export time). Invalid backups (empty, not JSON, wrong format, empty key, duplicate saved key, unknown group, bad mode, bad setting, negative time) are rejected and **change nothing**. |
| data | `DataStorePreferencesRepositoryTest` | 3 (+1) | Font size, line spacing and the history switch are stored. |
| app | `UserFeaturesUiTest` | 7 | On the real screens: save + create a group + write a note, then find them in the Saved, Notes and Recently read tabs. Rename and delete a group: the record stays saved. A missing record shows its label. Copy puts text + reference + «عبر تطبيق سند» on the clipboard. Search history is recorded only when the switch is on, and clears. Reading settings are saved. Share text keeps the record text unchanged. |
| app | `BackupFileReadTest` | 2 | The backup reader accepts a file exactly at the size limit and refuses one byte more. It uses no API 33 calls. |
| app | `AppNavigationTest` | 4 (changed) | Waits for the Saved tab to load before checking its empty state. |
| app | `ScreenshotTest` | 4 | Now writes to `docs/screenshots/phase4/`, adding 11 scenes per theme (saved record with note, note editor, groups editor, Saved/Notes/Recently read tabs, manage groups, search history, reading settings, history and backup settings, largest text). |

## Phase 3 results (2026-12-16): 116 tests, 0 failures

New or changed in Phase 3 (earlier tests still pass; the search tests were updated for ranking):

| Module | Test class | Tests | What it proves |
|---|---|---|---|
| core:arabic | `ArabicV2Test` | 14 | **Normalizer v2:** invisible characters do not split words; Persian-keyboard letters and presentation forms unified; the offset map stays valid. Token ranges point at the original words. Spelling forms add ال and prefixes. A one-word OR expression contains no injectable syntax. Synonyms are empty and off. All-words and approximate highlighting. **Word alignment:** identical texts, in-order count, longest run, reversed order, strict equality, joined highlight ranges, empty input. |
| domain | `VerificationClassifierTest` | 9 | Exact boundaries for **strong** (90 % in order / 80 % record coverage) and **partial** (run ≥ 5 / ≥ 60 %), just-below cases, short inputs, empty inputs; **category 3 is never produced** (exhaustive grid); category order; **verbatim §8.E wording**. |
| data | `VerificationRepositoryTest` | 8 | Whole record → strong, with an empty grading list (none in the data) and the source reference. Diacritics and punctuation differences → still strong. Part of a record → partial, with the exact highlighted passage. Unrelated text → no result. A short phrase → no result, flagged as too short. Reordered words → not strong. Long input is truncated and says so. A separated matn is compared on its own. **Every supporting record is re-read from the installed DB by key.** |
| data | `LibraryAndSearchRepositoryTest` | 11 (+3) | Ranking puts an exact match before an approximate one, against source order, and labels every hit. The all-words group. Spelling forms ("كتاب جديد" finds "الكتاب الجديد" as approximate). FTS operators typed by the user are inert. |
| app | `VerificationUiTest` | 4 | The verification screen shows strong evidence with "no grading in dataset" and the transparency card, the partial passage highlighted, and the **exact Arabic no-result wording**. Search shows the exact and approximate labels. |
| app | `VerdictWordsTest` | 3 | **No UI string contains a verdict word** (موضوع، ضعيف، صحيح قطعاً، مكذوب، …), checked after normalization. No percentages in verification strings. `VERIFICATION_RULES.md` contains the verbatim specification wording. |
| app | `ScreenshotTest` | 4 | Now writes to `docs/screenshots/phase3/` and adds the ranked search and the verification screens (strong, evidence, transparency, partial, no result). |

Search-quality metrics: **not measured.** No reviewed query set exists, and none is claimed.

## Phase 2 results (2026-12-16): 75 tests, 0 failures

New or changed in Phase 2 (the Phase 1 tests below still pass):

| Module | Test class | Tests | What it proves |
|---|---|---|---|
| core:arabic | `ArabicNormalizerTest` | 10 | Diacritics/tatweel removed; alef, yaa, taa-marbuta, hamza-seat forms unified; Arabic-Indic digits; punctuation collapsed; offset map points into the original; idempotent; phrase and prefix highlighting (including trailing diacritics); FTS queries cannot inject operators; snippets keep highlights aligned. |
| tools:dataset-builder | `DatasetBuilderTest` | 14 | CSV and JSON packages build; **text stored byte-for-byte and its SHA-256 equals the hash of the source field**; record count equals source count; provenance on every record; schema identity equals Room's; FTS filled. **Rejected, with no output DB:** duplicates, dangling chapter/hadith references, count mismatch, invalid UTF-8, file checksum mismatch, missing licence, fixture without flag. A failed run leaves a previous DB unchanged. Reports written. |
| data | `LibraryAndSearchRepositoryTest` | 8 | A DB produced by the builder opens in Room and reports "installed"; collections/chapter tree; keyset paging in source order; details with path, references, provenance and **no invented grading**; deterministic record of the day; exact phrase ignoring diacritics with correct highlight in the original; prefix search; collection filter; chapter filter including sub-chapters; paging; empty and no-match queries. |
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

`./gradlew :app:lintDebug` reports **0 issues** (re-checked after Phase 6, 2026-12-16). In Phase 6, lint again caught raw text-direction characters, in the licences screen; they are now escapes. In Phase 5, lint caught invisible text-direction characters written directly in the data screen's code (`BidiSpoofing`). They are now written as visible escapes (`\u2066 … \u2069`), as on the other screens. In Phase 4, lint caught a call that needs Android 13 (`readNBytes`) in backup restore. It was replaced with a reader that works on every version (`BackupFileReadTest`). Two earlier warnings were handled:
- `AppBundleLocaleChanges`: fixed by disabling language splits in the app bundle.
- `ObsoleteSdkInt` on `mipmap-anydpi-v26`: renaming the folder as suggested made the build fail (AAPT could no longer find the launcher icon), so the folder is kept and the check is ignored for that path only (`app/lint.xml`).

## Not yet tested (honest list)

* Anything on a **real phone or emulator** (there is none here). The owner does this with `docs/MANUAL_TEST_CHECKLIST.md`: airplane mode, real TalkBack speech, the file pickers, the share sheet, cold start time, and the signed release build.
* **Real TalkBack speech.** The tests check that every control has a label and every screen has a heading. They cannot check how TalkBack actually reads them.
* **Performance on a phone.** Only the computer numbers above exist.
* A **real release key** and a **real dataset key**: neither exists yet; the owner creates both.
* A real licensed dataset → none approved. Verification thresholds and search quality on real Hadith text are **not measured, and no numbers are claimed**.
* A real power cut during install → simulated at every step, not tried on a device.
* Restoring a backup made on another phone → needs two devices.
* The AAB's merged manifest was not dumped (bundletool is not installed); the APKs from the same build have no internet permission.
