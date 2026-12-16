# SANAD — Implementation Roadmap

Each phase ends with a progress report (spec §18) and **stops for your approval**. No phase starts automatically.

Legend: 🧪 = automated test. 👤 = needs you, on your device or for a decision.

---

## Phase 0 — Planning ✅ (approved 2026-12-16)
Deliverables: `PROJECT_PLAN.md`, `ARCHITECTURE.md`, `DATABASE_SCHEMA.md`, `BRAND_GUIDELINES.md`, `DATA_SOURCES_AND_LICENSES.md`, this file.

## Phase 1 — Android foundation ✅ (approved 2026-12-16)
**Prerequisites:** Phase 0 approved. Answers to Q1 (package name) and Q3 (logo artwork) or acceptance of an SVG master.

Tasks:
1. Install the Android SDK command-line tools in the build machine (platform, build-tools). Record exact versions.
2. Create a Gradle project with the wrapper and a version catalog. Look up the **current stable** AGP, Kotlin, Compose BOM, Room, Navigation, and DataStore versions and confirm they're mutually compatible.
3. Modules: `app`, `core:designsystem`, `core:database` (empty DBs only), `core:arabic`, `domain`, `data` (skeleton).
4. `SanadTheme`: color tokens (light/dark/system), typography with bundled fonts, spacing, and shapes.
5. Logo: the SVG master, then the Android vector drawable, adaptive icon (foreground, background, monochrome), and splash screen (Android 12+ SplashScreen API).
6. Navigation: bottom bar with five destinations plus Settings. Each screen shows an honest empty state ("No dataset installed yet").
7. Settings: theme selection (system / light / dark) stored in DataStore.
8. No INTERNET permission. Check that no analytics or ads dependencies are present.
9. Docs: `README.md` (build steps for beginners), `BUILD_AND_RELEASE.md`, `CHANGELOG.md`, `TESTING.md`.

Acceptance:
- 🧪 `./gradlew assembleDebug` succeeds; debug APK produced.
- 🧪 Unit tests: theme token values match the approved HEX values, and no hex colors exist outside `core:designsystem` (grep test).
- 🧪 Robolectric UI tests: RTL layout direction, light and dark themes render, nav switching, content descriptions present.
- 👤 You install the APK on a phone or emulator. It launches, shows Arabic RTL, and both themes work.

## Phase 2 — Library and basic search ✅ (approved 2026-12-16)
**Status:** tasks 1–3, 5 and 6 are implemented and tested with **neutral fixtures only**. Task 4 (import a licensed
dataset) was **not done**: no source has completed licensing/provenance verification, so nothing was imported.
The approved brand identity (owner board, 2026-12-16) was also applied in this phase.

**Prerequisites:** Phase 1 approved. Data-source decision (Q2) for real content. Otherwise the pipeline is built and tested with neutral fixtures only.

Tasks:
1. Full `content.db` schema (Room entities, DAOs, FTS4).
2. `core:arabic` normalizer v1 with an offset map, for highlighting.
3. `tools/dataset-builder`: JSON/CSV readers, checksum, schema, encoding, duplicate and reference validation, staging DB, atomic output, Markdown and JSON import report. Writes `DATA_IMPORT_GUIDE.md`.
4. If a licensed dataset exists, import it and fill in the dataset register.
5. Library: collections → books → chapters → paged Hadith list → details (text, references, narrator, gradings only if present, provenance section "About this record").
6. Exact and partial (phrase/prefix) search with collection and chapter filters and highlighting.

Acceptance:
- 🧪 Builder rejects bad files: wrong encoding, duplicates, dangling references, missing license metadata. A failed run leaves no output DB.
- 🧪 Every imported `canonical_text` SHA-256 equals the hash of the source field (no modification).
- 🧪 Record counts equal source counts. Numbering is checked against the source.
- 🧪 No record exists without `dataset_id` provenance. No test fixtures appear in the shipped asset.
- 🧪 Search works with the device offline (the app has no network permission).

## Phase 3 — Intelligent search and verification ✅ (approved 2026-12-16)

Status:
- Normalization v2, spelling forms and prefix matching are done.
- Ranking in three labelled groups is done.
- The verification classifier (4 categories, category 3 inactive), highlighting, evidence and transparency are done.
- `SEARCH_DESIGN.md` and `VERIFICATION_RULES.md` are written.
- Synonyms: the mechanism exists but is **off**. No reviewed list exists.
- Quality metrics: **not measured**. There is no reviewed query set.

Tasks: lexical normalization v2 (variations, prefix matching), optional reviewed synonyms, ranking, the verification classifier with the four categories (category 3 is inactive without a semantic index), match highlighting, evidence display, `SEARCH_DESIGN.md`, `VERIFICATION_RULES.md`.

Acceptance:
- 🧪 Classifier unit tests for each category boundary, including the exact spec §8.E no-result wording.
- 🧪 Every result references an installed `hadith.key`.
- 🧪 No UI string contains a verdict word (موضوع / ضعيف / صحيح قطعاً) except inside attributed grading text.
- 🧪 Search quality metrics (Precision@3, Recall@10, etc.) are reported **only** if a reviewed query set exists (👤 reviewer needed). Otherwise the report says "not measured".

## Phase 4 — User features ✅ (approved 2026-12-16)

Status:
- Saving, groups (many per record), notes, recents and search history (on/off switch, clear) are done.
- Font size (5 steps) and line spacing (3 steps) are done, with a live preview.
- Share and copy (record text as stored + location + reference + «عبر تطبيق سند») are done.
- JSON backup and restore through the system file picker are done. See `BACKUP_FORMAT.md`.
- user.db is at schema version 2, with an explicit, tested migration from version 1.
- Not yet tried on a real device: the system file picker, the share sheet, and TalkBack.

Bookmarks and groups, notes, recents, search history (with a toggle and clear option), font size and line spacing, share (text + reference + "via SANAD"), copy, and JSON backup and restore via the system file picker.

Acceptance:
- 🧪 Room tests for user.db, including migration tests.
- 🧪 Backup → wipe → restore round-trip is identical.
- 🧪 Bookmarks to keys missing from a new dataset are kept and labeled, not deleted.

## Phase 5 — Dataset management and security ✅ (approved 2026-12-16)

Status:
- Signed package format `sanad-dataset/1` (ZIP: `package.json` + `package.sig` + `content.db`) with Ed25519. Owner commands `keygen`, `pack` and `verify-package`. See `DATASET_PACKAGE.md`.
- Checks in order: file → signature → manifest → checksum → metadata → schema → integrity. A failed check changes nothing.
- Atomic switch with a kept previous dataset, re-checked rollback, and clean-up after a crash. Tested at every crash point.
- Data screen: active and previous dataset, import report, the checks, trusted keys, choose file, activate, roll back.
- **No trusted key is in the app yet, so every package is refused** until the owner creates a key and a dataset is approved.
- Not yet tried on a real device: the system file picker and TalkBack. Not implemented: remote download (needs approval, adds INTERNET).

The original plan said `manifest.json`; the signed manifest is named `package.json`, and the expected checksum is inside it.

Dataset version screen, import report viewer, package format (`content.db` + `manifest.json` + Ed25519 signature), verification order (signature → SHA-256 → metadata → schema → integrity), atomic swap, rollback to the previous dataset. Remote download stays **optional**, needs user consent, and only goes ahead with your approval, because it adds the INTERNET permission.

Acceptance:
- 🧪 Tampered, unsigned, wrong-key, truncated, and wrong-schema packages are all rejected, and the existing DB is unchanged.
- 🧪 A crash simulated mid-install leaves the old DB intact.

## Phase 6 — Testing and release ✅ (implemented 2026-12-16, awaiting approval)

Status:
- 173 automated tests, 0 failures; lint 0 issues.
- Six simulated devices × every screen: labels, touch sizes, overflow, cut-off text, split Arabic words and headings. Three real layout bugs were found and fixed.
- Offline: no INTERNET permission, and no network code in the shipped sources.
- Performance measured with 40,000 generated neutral records, on a computer and not a phone (`TESTING.md`).
- Release build with R8 (2.9 MB APK) and AAB. R8 checked against the signature code. Optional signing from `keystore.properties`, tested with a throwaway key.
- Open-source licences screen.
- Reports: `KNOWN_LIMITATIONS.md`, `DATASET_PROVENANCE_REPORT.md`, `MANUAL_TEST_CHECKLIST.md` and `TESTING.md`.
- 👤 Still for the owner: the device checks (airplane mode, TalkBack, pickers, cold start) and creating the release key.

Full test run, Robolectric UI suite, 👤 airplane-mode test on a device, multiple screen sizes, TalkBack pass, performance checks (cold start, scroll, query timing on the full dataset), release build with R8, signing setup (👤 you create and keep the keystore), APK and AAB, known-limitations report, dataset provenance report, test results.

---

## Rough effort

| Phase | Relative size |
|---|---|
| 1 | Medium |
| 2 | Large (the import pipeline is the core of trust) |
| 3 | Large |
| 4 | Medium |
| 5 | Medium |
| 6 | Medium |

The schedule depends mainly on **when a licensed dataset is secured**, not on the code.
