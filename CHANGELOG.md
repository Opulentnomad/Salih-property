# Changelog

## [Unreleased]
### Added
- Dataset builder: `convert-openiti` turns one OpenITI text into a source package. It removes only the layout marks, reads each record's number from the heading's own ordinal word, pins the input by SHA-256, and refuses anything uncertain. See `docs/DATA_IMPORT_GUIDE.md` §7.
- Settings file for al-Nawawi's Forty (OpenITI 2025.1.9, primary version). It holds metadata only; no text is in the repository.
- 7 tests with a neutral OpenITI-format fixture.
- Share and Copy add a line with the dataset's source and licence, so attribution travels with the text (CC BY-NC-SA requires it).
- The Nawawi settings file includes the attribution: creators, licence link, source link and a note of the changes made.

## [0.6.0-phase6] — 2026-12-16 (not released)
### Added
- **Release build:** R8 and resource shrinking (APK 2.9 MB) and an App Bundle (AAB).
- **Optional release signing** from a git-ignored `keystore.properties`; the template is `keystore.properties.example`. Without it, the release build is unsigned. Steps are in `docs/BUILD_AND_RELEASE.md` §5.
- `tools/r8-smoke/run.sh`: checks that the dataset signature code still works after R8.
- **Open-source licences screen** (Settings → التراخيص مفتوحة المصدر) with the full licence texts of the fonts, Bouncy Castle and the Apache-2.0 libraries.
- An accessibility and screen-size audit of every screen on six simulated devices (up to 200% font). It checks labels, touch sizes, overflow, cut-off text, split Arabic words and headings.
- `NoNetworkCodeTest`: no network code in the shipped sources.
- A performance test with 40,000 generated neutral records.
- Docs: `MANUAL_TEST_CHECKLIST.md`, `KNOWN_LIMITATIONS.md`, `DATASET_PROVENANCE_REPORT.md`. 173 tests in total.
### Fixed
- At large fonts, the Saved tabs and the bottom navigation labels split words. The tabs now scroll sideways, and the labels are capped at 130% and shrink to fit.
- At 150% font on a small phone, the Settings clear buttons split their words; they now wrap onto a new line.
- On short screens, search results stayed hidden. Search now hides the keyboard and scrolls to the results.

## [0.5.0-phase5] — 2026-12-16 (not released)
### Added
- **Signed dataset packages** (`.sanad`, format `sanad-dataset/1`): the database, a manifest with its size and SHA-256, and an Ed25519 signature. See `docs/DATASET_PACKAGE.md`.
- New module `core:datasetpackage`, which reads and writes packages. Ed25519 comes from BouncyCastle 1.87 and works on every supported Android version.
- Dataset builder commands: `keygen` (the private key file is readable only by its owner), `pack` (refuses unvalidated data and test fixtures) and `verify-package`.
- **Ordered checks:** file → signature → manifest → checksum → metadata → schema → integrity. A failed check leaves the installed data unchanged.
- **Safe install:** a new dataset is checked in a staging folder, and the switch is a single atomic step. The previous dataset is kept, and start-up cleans up after an interrupted install.
- **Rollback** to the previous dataset, after confirmation and after re-checking it.
- **Data screen** (Settings → Manage data and its versions). It shows:
  - the active and previous dataset;
  - the import report, exactly as stored;
  - the seven checks and the trusted keys;
  - a file chooser, Activate and Roll back.
- 28 new tests; the 4 tests of the old installer were removed with it (159 total).
### Changed
- Phase 2's checksum-in-code installer is replaced by signed packages. The trusted key list is **empty**, so no package is accepted yet.
- Screens reload when the dataset changes, with no restart. Saved records, notes and history are untouched.
- Import report counts use the same digits as the rest of the app. A count missing from the report shows «غير محدد» (not given), never 0.
### Fixed
- A UI test that checked search-history clearing before the background write finished.
- `.gitignore` blocks `*.private-key` files.

## [0.4.0-phase4] — 2026-12-16 (not released)
### Added
- **Saved records**: one tap on the record screen. A saved record can belong to several user-named
  **groups**. Groups can be created, renamed and deleted; deleting a group keeps its records.
- **Notes**: a private note per record, shown under the record and in the Notes tab. Notes are never
  mixed into the record text.
- **Recently read**: the last records opened (30 shown, 100 kept), with a clear button. The home
  screen shows the last three ("continue reading").
- **Search history**: the last searches (10 shown, 50 kept), shown under the empty search field.
  Settings has an on/off switch and a clear button.
- **Reading settings**: font size (5 steps) and line spacing (3 steps), with a live preview. They
  apply to record text everywhere.
- **Share and copy**: the record text exactly as stored, then its location and reference, then
  «عبر تطبيق سند». Sharing uses the Android share sheet.
- **Backup and restore**: a JSON file through the Android file picker. The whole file is validated
  first, and data is replaced in one transaction. No Hadith text is written to a backup. See
  `docs/BACKUP_FORMAT.md`.
- Saved records whose key is not in the installed dataset are **kept and labelled**, never deleted.
- 12 new icons in the approved style (bookmark filled, share, note, add, delete, edit, history,
  folder, backup, restore, text size, line spacing).
- 19 new tests (135 total).
### Changed
- user.db schema version 2: one saved entry per record, a group-membership table, and a search mode
  stored with each search. Explicit migration from version 1, tested.
- Note and group editors open as full-screen panels inside the screen, not as separate dialog
  windows.
- Bookmarks screen has three tabs: Saved, Notes, Recently read.

## [0.3.0-phase3] — 2026-12-16 (not released)
### Added
- **Verification** (spec §8.E):
  - four categories, the 3rd (semantic) inactive;
  - provisional, documented thresholds;
  - candidates found through the FTS index, rarest words first;
  - full-text or matn comparison;
  - highlighted matching passage, original record, explanation as word counts (no percentages);
  - references, gradings only as attributed;
  - "what was checked" transparency card;
  - the exact no-result wording.

  See `docs/VERIFICATION_RULES.md`.
- **Ranked search:**
  - exact phrase → all words → approximate (spelling forms with ال and attached prefixes);
  - every result carries a text label;
  - no scores.

  See `docs/SEARCH_DESIGN.md`.
- Reviewed-synonyms hook: empty and off. No list has been reviewed.
- 41 new tests (116 total), including a scan that keeps verdict words out of every UI string.
### Changed
- Arabic normalizer **v2**:
  - invisible format characters removed;
  - Persian-keyboard letters and presentation forms unified.

  Datasets must be rebuilt with builder normalizer v2. None exists yet.
- Search modes are now "all words (ranked)" and "exact phrase".
- The Arabic limitation text uses «مختلَق» instead of the verdict term «موضوع».


## [0.2.0-phase2] — 2026-12-16 (not released)
### Added
- `core:arabic`: Arabic search normalizer v1 with offset map, match highlighter, safe FTS query builder.
- `tools:dataset-builder`: offline builder (JSON/CSV, manifest with mandatory licence fields, file SHA-256, strict UTF-8,
  duplicate/reference/count checks, staging DB + atomic output, Markdown/JSON reports). See `docs/DATA_IMPORT_GUIDE.md`.
- Verified installer for bundled datasets (trusted SHA-256 kept in code). No dataset is bundled.
- Library: collections → books/chapters → paged records; record details with references, attributed gradings only when
  present, and "About this record" provenance.
- Lexical search: exact phrase / all words (prefix), collection and chapter filters, highlighting, honest no-result message.
- Record of the day on Home (only from an installed dataset).
- Neutral, non-religious test fixtures (never shipped) and 43 new tests (75 total).
### Changed
- **Brand identity replaced by the owner-approved board:** new symbol (three curved pages + golden Isnad network with ring
  node), bold wordmark with "SANAD", regenerated logo variants, launcher icon and splash; Home laid out as on the board;
  mihrab-arch motif; shield icon for Verification.

## [0.1.0-phase1] — 2026-12-16 (not released)
### Added
- Native Android project (Kotlin, Jetpack Compose, Material 3), application ID `com.sanad.hadith`, minSdk 26, targetSdk 37.
- Modules: `app`, `core:designsystem`, `core:database`, `domain`, `data`.
- SANAD design system: exact approved palette + accessible gold `#7A5C24`, IBM Plex Sans Arabic / Noto Naskh Arabic / Inter (bundled, OFL 1.1), type scale, spacing, shapes, components (cards, notices, empty states, node pattern, logo).
- Light, Dark and Follow-System themes, saved locally with DataStore.
- Arabic-first, right-to-left interface on every device.
- Logo implementation master SVG (**pending owner review**) and generated variants; adaptive launcher icon with monochrome layer; splash screen.
- Room foundation: an immutable content database (13 tables, FTS4, no records) and a separate user database (5 tables). Schemas exported.
- Trusted-checksum verifier: expected SHA-256 values are kept independent of dataset files. No dataset is trusted yet.
- Screens: Home, Library, Search, Verification, Bookmarks, Settings, all with honest empty states (no placeholder religious content).
- 32 automated tests. Screenshots in `docs/screenshots/phase1/`.
### Security / privacy
- INTERNET and ACCESS_NETWORK_STATE permissions explicitly removed. Android cloud backup disabled.
