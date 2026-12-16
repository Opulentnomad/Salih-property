# SANAD — Architecture (Proposed, Phase 0)

> Status: **approved (Phase 0)**. Phase 1 implemented the foundation described in §9. Library versions are listed in `docs/BUILD_AND_RELEASE.md`.

## 1. In plain language

An Android app is easier to maintain when it's split into **layers**. Each layer has one job, and each one only talks to the layer below it:

```
 ┌──────────────────────────────────────────────┐
 │  UI (screens)        Jetpack Compose          │  draws things, sends user actions
 ├──────────────────────────────────────────────┤
 │  ViewModels          hold screen state        │  survives screen rotation
 ├──────────────────────────────────────────────┤
 │  Domain              models + use cases       │  pure Kotlin rules: "what is a strong match?"
 ├──────────────────────────────────────────────┤
 │  Data                repositories             │  decides where data comes from
 ├──────────────────────────────────────────────┤
 │  Storage             Room/SQLite, DataStore   │  files on the phone
 └──────────────────────────────────────────────┘
```

The most important rules (verification categories, Arabic normalization, import validation) live in **pure Kotlin modules with no Android code**. They can be tested in seconds on any computer, including this cloud machine with no emulator.

## 2. Technology stack

| Need | Choice | Notes |
|---|---|---|
| Language | Kotlin | |
| UI | Jetpack Compose + Material 3 | Material 3 colors and typography are replaced by SANAD tokens |
| Navigation | Navigation Compose (type-safe routes with Kotlin Serialization) | |
| Database | Room (SQLite) | Two databases, see §4 |
| Full-text search | SQLite FTS4 via Room `@Fts4` | FTS4 exists on every Android version. FTS5 is not guaranteed on all devices. |
| Async | Kotlin Coroutines, Flow, StateFlow | |
| Preferences | Jetpack DataStore (Preferences) | Theme, font size, history toggle |
| Serialization | kotlinx.serialization | Import files, backup files, nav routes |
| DI | Manual (`AppContainer`) | See decision D4 |
| Build | Gradle Kotlin DSL + version catalog (`gradle/libs.versions.toml`) | All versions in one file |
| Tests | JUnit, kotlinx-coroutines-test, Turbine (Flow testing), Room in-memory tests, Robolectric + Compose UI test | No emulator in the cloud machine |
| Security | Android Keystore (only if encrypted backups are adopted), Ed25519 verification for signed dataset packages (Phase 5) | Ed25519 verification is available in the platform on API 33+ only. For API 26+, a small, audited pure-Java library (e.g. Tink or BouncyCastle-lite) will be evaluated in Phase 5. |

**Explicitly excluded:** analytics, crash-reporting SDKs, ads, Firebase, login, cloud sync, remote AI APIs. The app requests **no INTERNET permission in the MVP.** That's the strongest guarantee of offline-first behavior and privacy, and Phase 5 only adds the permission if optional updates are approved.

## 3. Module structure

A beginner-friendly compromise: enough separation to keep rules testable, without a dozen Gradle modules.

```
sanad/
├── app/                      Android app: MainActivity, navigation, AppContainer,
│   └── feature/              feature packages (screens + ViewModels):
│       ├── home/               home, daily Hadith, recents
│       ├── library/            collections → books/chapters → list
│       ├── hadithdetails/      reading screen
│       ├── search/
│       ├── verification/
│       ├── bookmarks/
│       ├── settings/
│       ├── datasets/           installed data, import report, install, rollback (Phase 5)
│       └── licenses/           open-source licences screen (Phase 6)
├── core/
│   ├── designsystem/         Android library: tokens, theme, typography, components, icons, logo
│   ├── database/             Android library: Room entities, DAOs, the two databases, migrations
│   ├── arabic/               PURE KOTLIN: normalizer, tokenizer, match/highlight algorithms
│   └── datasetpackage/       PURE KOTLIN: signed package format, Ed25519 keys, reader/writer (Phase 5)
├── domain/                   PURE KOTLIN: models, repository interfaces, use cases,
│                             verification classifier, ranking
├── data/                     Android library: repository implementations, backup/restore,
│                             dataset store: checks, atomic switch, rollback (Phase 5)
└── tools/
    └── dataset-builder/      PURE KOTLIN (JVM command-line tool, never shipped in the app):
                              reads JSON/CSV source files, validates, writes content.db + report
```

The features stay as **packages** inside `app` rather than separate modules to reduce Gradle boilerplate. They can be split later if build times grow. `core:arabic` and `domain` reference no Android classes, which is enforced by making them plain Kotlin/JVM modules.

Dependency direction (arrows = "depends on"):

```
app → data → core:database
app → domain ← data
app → core:designsystem
domain → core:arabic
tools:dataset-builder → core:arabic, domain   (same normalizer as the app = identical indexes)
core:datasetpackage → domain;  data → core:datasetpackage;  tools:dataset-builder → core:datasetpackage
```

Sharing `core:arabic` between the build tool and the app guarantees that the normalized text indexed at build time is processed exactly like a user's query at runtime.

## 4. Data flow and the two databases

```
 approved source files (JSON/CSV)            ← never edited by hand
          │
          ▼
 tools/dataset-builder  ──► import report (Markdown + JSON), rejects listed
   1. checksum & identify dataset
   2. schema + encoding validation (valid UTF-8, Arabic script present, no control chars)
   3. duplicate & referential checks
   4. compute normalized_search_text (original kept byte-for-byte)
   5. compute SHA-256 of each original text
   6. write into a STAGING db → integrity_check → rename to content.db
          │
          ▼
 app/src/main/assets/content.db (+ manifest.json)   ← shipped read-only
          │  Room.createFromAsset
          ▼
 ContentDatabase (read-only)      UserDatabase (read-write: bookmarks, notes, recents, history)
```

* **Content DB is read-only in the app.** The app never writes to Hadith tables, so it can't silently change religious data (rule 12).
* **User DB** holds only what the user creates. Backup and restore covers only this DB plus preferences.
* **Updates (Phase 5):** a new `content.db` is verified (signature → checksum → schema → integrity), written beside the old one, then swapped by an atomic rename. The previous file is kept for rollback.

## 5. Search and verification design (overview)

Full specifications go in `SEARCH_DESIGN.md` and `VERIFICATION_RULES.md` (Phase 3).

**Arabic normalizer (`core:arabic`), applied to the search index and to user queries, never to displayed text:**
1. Unicode NFC.
2. Remove tashkeel (harakat U+064B–U+0652, U+0670 superscript alef, Quranic annotation marks).
3. Remove tatweel (U+0640).
4. Unify alef forms أ إ آ ٱ → ا.
5. ى → ي (alef maqsura) and ة → ه (ta marbuta). These are configurable and documented.
6. ؤ → و, ئ → ي (hamza seats). Proposed, to be confirmed with tests.
7. Arabic-Indic digits → ASCII digits. Collapse whitespace and punctuation.

Each rule is a named, unit-tested step. The rules are applied identically by the build tool and the app.

**Search layers:**
1. *Exact / phrase*: FTS4 phrase query on normalized text. Hits are highlighted by mapping normalized character offsets back to the original text (an offset map is kept during normalization).
2. *Lexical*: FTS4 token and prefix queries (`word*`), with optional synonym expansion only from a reviewed synonym list (none invented). Topic filters apply only where topics come from the dataset.
3. *Semantic*: not in MVP. The UI states "Semantic search is not available in this version."

**Verification classifier (domain, pure Kotlin):** normalize the input → retrieve candidates through FTS (rarest tokens first) → score each candidate on token-level coverage (the share of the input found, in order, in the record) and the longest contiguous matched run → assign exactly one category:

| Category | Proposed rule (provisional thresholds, calibrated in Phase 3) |
|---|---|
| 1. Strong textual match | ≥ 90% of input tokens matched in order **and** the matched span covers ≥ 80% of the record's text, or of its matn if the source separates it |
| 2. Partial textual match | A contiguous run of ≥ 5 tokens **and** ≥ 60% of input tokens matched, but strong criteria not met |
| 3. Semantic similarity | Only possible when a reviewed semantic index is installed. In the MVP this category is never produced. |
| 4. No result found | Otherwise. Fixed wording from spec §8.E. |

No percentage is ever shown as an "authenticity score". The UI shows the category label, the matched passage, the record and its reference, the collections searched, and any grading **with its attribution** or "No grading recorded in installed data".

## 6. Error handling and security notes

* Repository functions return explicit result types (`Success`/`Failure` with a reason). Nothing fails silently.
* Imported data is treated as **data only**. No eval, no HTML rendering of source text (Compose `Text` only), no dynamic code loading.
* Backups are JSON files written via Android's Storage Access Framework (the user chooses where). Encrypted backup is an optional later decision, because a key held in Keystore can't be moved to a new phone, which would make restore impossible. This trade-off will be documented.
* `android:allowBackup` is configured so that Android's cloud auto-backup doesn't upload user notes without consent (rule 9: no cloud sync).

## 7. Performance

* Lists are paged (Paging 3 with Room) and never load the full database.
* All DB work runs on `Dispatchers.IO`.
* FTS index plus B-tree indexes on foreign keys and on `(collection_id, sort_index)`.
* Content DB is opened read-only, which improves concurrency.
* Compose: stable UI state classes and `LazyColumn` with stable keys (`hadith.key`).

## 8. Architecture decision log

| ID | Decision | Status |
|---|---|---|
| ADR-1 | Layered architecture with pure-Kotlin domain and Arabic modules | Proposed |
| ADR-2 | Separate content and user databases | Proposed |
| ADR-3 | Build-time dataset import, prebuilt asset DB | Proposed |
| ADR-4 | FTS4 instead of FTS5 | Proposed |
| ADR-5 | Manual DI instead of Hilt | Proposed |
| ADR-6 | No INTERNET permission in the MVP | Proposed |
| ADR-7 | Semantic search deferred until a reviewed embedding source exists | Proposed |

## 9. Phase 1 implementation notes (2026-12-16)

**Modules actually created:** `app`, `core:designsystem`, `core:database`, `domain`, `data`. `core:arabic` (normalizer) and `tools:dataset-builder` are **not** created yet; they belong to Phase 2.

**Owner decisions applied:**
- Application ID `com.sanad.hadith`.
- The app is free. No INTERNET permission: it is explicitly removed in the manifest and checked by a test.
- Separate databases: `content.db` (immutable Hadith data, empty) and `user.db` (user data).
- Semantic search stays disabled, and the UI says so.
- No similarity percentages, and no scholarly judgments are attributed to anyone.

**Trusted checksums (decision 10).** `domain/integrity/` contains `TrustedChecksums` and `DatasetChecksumVerifier`. The expected SHA-256 of a dataset file is **not** read from the dataset or a file shipped next to it. It comes from a separately maintained source: compiled-in values that pass code review, and later Ed25519-signed manifests (Phase 5). An unknown dataset is **rejected** (`NoTrustedChecksum`), never accepted by default. A checksum match proves only that the bytes are identical to the reviewed file. It does **not** prove source authenticity, which rests on documented provenance and licensing plus digital signatures. Phase 1 uses `NoTrustedChecksums`, because no dataset is trusted yet.

**Language.** `MainActivity.attachBaseContext` applies Arabic (`AppLocale`), so the interface is Arabic and RTL even on devices set to another language. Strings are all in `res/values/strings.xml`, ready for an English translation later.

**Theme.** `ThemeMode` (System/Light/Dark) is stored in DataStore. The splash screen stays up until the saved theme is loaded, so the wrong theme never flashes. Dynamic (wallpaper) colour is deliberately disabled to keep the brand palette consistent.

**Content DB in Phase 1.** Room creates an empty file with the full schema. From Phase 2 a validated prebuilt asset will be supplied. The DAO has read queries only.

**Toolchain detail.** AGP 9 has built-in Kotlin support, so Android modules do not apply the `kotlin-android` plugin. Compose 1.13 requires compileSdk 37.2 (`release(37) { minorApiLevel = 2 }`).

## 10. Phase 2 implementation notes (2026-12-16)

* **New modules:** `core:arabic` (pure Kotlin: `ArabicNormalizer` v1 with an offset map, `MatchHighlighter`, `FtsQuery`)
  and `tools:dataset-builder` (JVM command-line tool, `sqlite-jdbc`; never shipped). Both the builder and the app use
  `core:arabic`, so index and query are normalized identically. `domain` stays independent of `core:arabic`; the
  `data` module maps between them.
* **Schema unchanged** (content DB version 1), so no migration. The builder creates tables from Room's exported schema JSON,
  including Room's FTS sync triggers and identity hash.
* **Opening content.db:** `AppContainer.contentDatabase()` (suspend, IO thread, mutex). Then Room opens the file in TRUNCATE
  journal mode (WAL would rewrite the file header). With nothing installed Room creates the empty schema, as in Phase 1.
  *(Phase 2 installed bundled databases checked against a SHA-256 kept in code. Phase 5 replaced that with signed
  packages and `DatasetStore`; see §13.)*
* **Library:** collections → top-level chapters (books) → sub-chapters → records, keyset-paged by `sort_index`; all-records
  view per collection; details screen with exact text, references, narrators/gradings only if present, and "About this record".
* **Search (lexical, Phase 2):** FTS4 `MATCH` on `normalized_search_text`; modes = exact phrase / all words as word
  beginnings; filters = collection, or chapter including its sub-chapters; results in source order (no ranking, no scores);
  highlights mapped back to the original text and also bold+underlined (not colour alone).
* **Record of the day:** `epochDay mod count` over the installed records in source order — deterministic, never generated;
  hidden when nothing is installed.

## 11. Phase 3 implementation notes (2026-12-16)

- **Normalizer v2** (`core:arabic`) differs from the §5 plan in two ways:
  - Unicode NFC is not applied as a separate step. Instead, presentation forms are decomposed
    with NFKC one character at a time, which keeps the offset map exact.
  - Invisible format characters are removed, and Persian-keyboard letters are unified.

  The builder and the app share the same code.
- **Ranking** is rule-based: three labelled groups, source order within a group, and no numeric
  scores. Each group is queried with its own FTS expression, and approximate words are
  intersected one word at a time. Source order and paging are computed in
  `RoomSearchRepository` (the record scope is cached per database). See `SEARCH_DESIGN.md`.
- **Verification** works in three parts:
  - `domain/verification`: the pure classifier (integer thresholds), categories and the verbatim
    §8.E wording;
  - `core:arabic/TokenAlignment`: LCS plus the longest run, and the highlight ranges;
  - `data/RoomVerificationRepository`: candidate retrieval, rarest words first, run off the
    main thread.

  The thresholds are those of §5 and are still provisional. See `VERIFICATION_RULES.md`.
- DAO: the per-page search SQL was replaced by `matchDocids`, `matchCount`,
  `recordsInSourceOrder` and `recordsByIds`. The schema is unchanged (version 1).

## 12. Phase 4 implementation notes (2026-12-16)

- **user.db v2** (`core:database/user`). It has one bookmark per key, a `bookmark_group_member`
  table (both foreign keys CASCADE), and `search_history.mode`. The migration is explicit
  (`UserMigrations.MIGRATION_1_2`), and schemas are exported to `core/database/schemas` and used
  by `MigrationTestHelper`.
- **Repositories** (`data`):
  - `RoomUserDataRepository` joins user rows with record summaries from content.db by key,
    500 keys per query. Missing keys come back with `record = null` and are shown as missing.
  - `JsonBackupRepository` handles export and restore. See `BACKUP_FORMAT.md`.
  - `DataStorePreferencesRepository` now also stores font scale, line spacing and the
    search-history switch.
- **Reading settings** reach the UI through the `LocalReadingSettings` CompositionLocal,
  provided once in `SanadApp`. `readingStyle()` scales the Hadith body text and its line height.
- **Editors with text fields** (note, groups, manage groups) are drawn by `EditorHost` /
  `EditorPanel` in the screen's own window, not as `AlertDialog` windows. The screen underneath
  keeps its scroll position and is hidden from TalkBack while an editor is open. The system Back
  button closes the editor. The reason: a text field inside a separate dialog window never
  became idle in the Robolectric test environment, so those flows could not be tested
  automatically. Confirmations without text fields (delete a group, restore a backup) are still
  ordinary dialogs.
- **Files**: backup and restore use the Storage Access Framework (`CreateDocument` /
  `OpenDocument`). No storage permission is requested. The restore file is read with a 20 MB
  limit that works on every API level.

## 13. Phase 5 implementation notes (2026-12-16)

Details for the owner are in `DATASET_PACKAGE.md`. In short:

- **`core:datasetpackage`** (new, pure Kotlin). It holds:
  - the `sanad-dataset/1` package (ZIP: `package.json`, `package.sig`, `content.db`, in that order);
  - `PackageReader`, which checks structure, then the signature, then the manifest, then streams the content with a size limit and SHA-256, then checks the end-of-archive record;
  - `PackageWriter` and the `Ed25519Keys` helpers.
  
  Ed25519 comes from BouncyCastle (`bcprov-jdk18on` 1.87), because Android's own Ed25519 exists only from API 33 and `minSdk` is 26. A test checks it against RFC 8032 test vector 1.
- **Trust anchor (decision 10).** The expected checksum is inside the signed manifest, and the signature is checked against public keys compiled into the app (`TrustedDatasetKeys`). That list is **empty**, so every package is refused today. `TrustedChecksums` is now a `fun interface`; the store feeds it the signed value.
- **`data/dataset`:**
  - `ContentDatabaseChecks` runs the METADATA, SCHEMA and INTEGRITY steps. It opens the copy read-write only because SQLite cannot check an FTS4 index on a read-only handle. A test confirms the file's bytes stay unchanged.
  - `DatasetStore` handles staging, slots and an atomic `state.json`. It does start-up recovery and keeps the active and previous datasets.
  - Rollback re-checks the previous dataset: stored signature, metadata, schema and integrity. It does not repeat the whole-file SHA, because Android writes `android_metadata` on first open.
  - `InstallHooks` lets tests simulate a crash at every install point.
- **Switching content:**
  - `AppContainer.switchContent` closes Room, runs the store change, then bumps `ContentChanges.generation`.
  - The dataset status flow and the user-data joins (saved, notes, recents) re-subscribe on each generation.
  - The library ViewModel is keyed by dataset id and version, so screens show the new data without a restart.
  - user.db is never touched.
- **Removed:** `BundledDatasetInstaller` and `BundledDatasets` (the Phase 2 checksum-in-code installer). Shipped packages now go through the same checks (`BundledPackages`).
- **UI:** Settings → "Manage data and its versions" (`DatasetsScreen`) shows:
  - the active dataset, with the authenticity note;
  - the import report, exactly as the builder stored it;
  - the previous dataset, with a confirmed rollback;
  - the seven checks, and the trusted keys (or "none").
  
  The file is chosen with the system picker (`OpenDocument`). No storage permission and no INTERNET permission are used.
- **Not implemented (needs owner approval):** downloading packages, because it would require the INTERNET permission.

## 14. Phase 6 implementation notes (2026-12-16)

- **Release build:**
  - R8 shrinking and resource shrinking are on for `release`. No custom keep rules are needed: Room, serialization and Navigation ship their own.
  - `tools/r8-smoke/run.sh` runs the package-signature code before and after R8, with the same rules.
  - While `TrustedDatasetKeys` is empty, R8 removes the Ed25519 code, because it can never run. With a key, it keeps it.
- **Signing:** `app/build.gradle.kts` reads `keystore.properties` (git-ignored) when it exists; otherwise the release is unsigned. The template is `keystore.properties.example`. No key is in the repository. Steps are in `BUILD_AND_RELEASE.md` §5.
- **Licences screen:** `feature/licenses`, opened from Settings. It shows each font and library with its licence. The full texts are bundled in `assets/licenses/` and shown left-to-right and selectable.
- **Layout for large fonts and small screens:**
  - `LazyScreenFrame` takes a list state.
  - Search hides the keyboard and scrolls to the results header after a search.
  - The Saved tabs scroll sideways.
  - The Settings buttons wrap onto a new line.
  - The bottom-navigation labels are capped at 1.3× and shrink to fit on one line, so words are never split.
- **Accessibility audit in tests:** `ScreenSizesAndAccessibilityTest` checks the semantics tree of every screen. It checks labels, 48 dp touch targets, overflow, cut-off text, split Arabic words and headings.
- **Offline guarantee:** in addition to the manifest test, `NoNetworkCodeTest` scans the shipped sources for network APIs.

