# SANAD — Testing

## How tests run

There is no Android emulator in the cloud build machine (no hardware virtualization). Tests therefore run on the computer's Java VM:

* **Pure Kotlin tests** (`domain`, `core:arabic`, `tools:dataset-builder`): ordinary JUnit.
* **Android tests** (`app`, `data`, `core:*`): **Robolectric**, which simulates Android (API 36) on the JVM. This covers Room databases, DataStore, and Jetpack Compose UI.
* **Screenshots:** Robolectric native graphics + **Roborazzi** render the real screens to PNG.

Manual testing on a real phone or emulator is still required (see the report for each phase).

Run everything **in the project folder**: `./gradlew test`.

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

`./gradlew :app:lintDebug` reports **0 issues** (re-checked after Phase 5, 2026-12-16). In Phase 5, lint caught invisible text-direction characters written directly in the data screen's code (`BidiSpoofing`). They are now written as visible escapes (`\u2066 … \u2069`), as on the other screens. In Phase 4, lint caught a call that needs Android 13 (`readNBytes`) in backup restore. It was replaced with a reader that works on every version (`BackupFileReadTest`). Two earlier warnings were handled:
- `AppBundleLocaleChanges`: fixed by disabling language splits in the app bundle.
- `ObsoleteSdkInt` on `mipmap-anydpi-v26`: renaming the folder as suggested made the build fail (AAPT could no longer find the launcher icon), so the folder is kept and the check is ignored for that path only (`app/lint.xml`).

## Not yet tested (honest list)

* Running on a real device or emulator (no emulator here) → **you** need to do this (see the report).
* The Android **file picker** (create/open a backup file) and the **share sheet** are opened by the system. They cannot be driven in these tests. The backup logic itself is tested, but the picker must be tried on a phone.
* The dataset file picker on a real phone, with a real `.sanad` file → not tested (the picker is simulated in tests).
* A real signing key and a real dataset package → not possible yet (no key created, no dataset approved). Install time, rollback time and disk use for a full-size dataset are **not measured**.
* A real power cut during install → simulated in tests at every step, not tried on a device.
* Restoring a backup made on another phone → not tested yet (needs two devices).
* TalkBack screen-reader walkthrough, large font scaling, and tablets / multiple screen sizes → Phase 6.
* Airplane-mode test → there is nothing online to break yet (no network permission). A formal test comes in Phase 6.
* Import of a **real** licensed dataset → not possible yet (no source approved). Performance with a full-size collection (tens of thousands of records) is therefore **not measured**.
* Verification has been tested only on neutral fixture text. Its behaviour on real Hadith data, including the thresholds, is **not measured**.
* Search quality metrics → only with a reviewed test corpus. **Not measured. No numbers are claimed.**
