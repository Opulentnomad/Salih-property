# SANAD (سند) — Project Plan

**Status:** Phase 0 approved (2026-12-16). Phase 1 implemented, **awaiting owner approval**. No Hadith data exists in the project.
**Spec:** SANAD Master Product, Design & Engineering Specification v2.0.
**Last updated:** 2026-12-15

---

## 1. Environment inspection results (what was actually found)

| Item | Finding | Impact |
|---|---|---|
| Repository | `opulentnomad/salih-property`. It held one file, `README.md` (containing only `# Salih-property`), and one commit ("Initial commit"). | There is no existing code to preserve or migrate. SANAD starts clean. The repository name is unrelated to SANAD. See question Q6. |
| Working branch | `claude/zen-hypatia-qaewxl` | All work is committed here. Nothing is pushed to `main` without permission. |
| Java | OpenJDK 21.0.13 installed | Suitable for current Android Gradle Plugin versions. |
| Gradle | Gradle 8.14.3 installed in `/opt/gradle`. The latest release per services.gradle.org is 9.9.4. | The project will use the **Gradle Wrapper** (`gradlew`), so the installed Gradle version doesn't matter. The wrapper downloads its own pinned version. |
| Android SDK | **Not installed** (`ANDROID_HOME` unset, no `sdkmanager`) | It must be installed before Phase 1. `dl.google.com` and `maven.google.com` are reachable (HTTP 200), so the SDK command-line tools can be installed here. |
| Android emulator | **Not possible here**: there's no `/dev/kvm`, so no hardware virtualization. | Instrumented UI tests can't run in this cloud machine. Plan: JVM-based Compose UI tests with **Robolectric**, plus manual checks on your phone or Android Studio emulator. |
| Machine | x86_64, 4 CPUs, 15 GiB RAM, about 60 GB free | Enough for Android builds. |
| Network | Restricted. Package registries, Google, and GitHub are allowed. **sunnah.com, zenodo.org, and openiti.github.io are blocked** (DNS refused). | Dataset licenses can't be read directly from here. See `DATA_SOURCES_AND_LICENSES.md`. |

**Important:** this is a temporary cloud container. Anything not committed and pushed to GitHub is lost when the session ends. To run the app on a phone, you'll eventually need Android Studio on your own computer. Step-by-step instructions will come in Phase 1.

## 2. Deliverables of Phase 0

| Document | Purpose |
|---|---|
| `docs/PROJECT_PLAN.md` | This file: environment, decisions, open questions, and the TODO list |
| `docs/ARCHITECTURE.md` | Modules, layers, technology choices, and the reasoning behind them |
| `docs/DATABASE_SCHEMA.md` | Content database and user database, tables, indexes, FTS, and integrity rules |
| `docs/BRAND_GUIDELINES.md` | Design tokens, colors with measured contrast, typography, logo geometry, and icons |
| `docs/DATA_SOURCES_AND_LICENSES.md` | Candidate datasets, license status, and required checks. **Contains blockers.** |
| `docs/IMPLEMENTATION_ROADMAP.md` | Phases 1–6 with tasks, acceptance criteria, and test plans |

The other documents required by spec §16 (SEARCH_DESIGN, VERIFICATION_RULES, DATA_IMPORT_GUIDE, TESTING, BUILD_AND_RELEASE, CHANGELOG) are created in the phase that implements their subject. That way they describe real code, not intentions.

## 3. Proposed key decisions (summary — details in ARCHITECTURE.md)

| # | Decision | Proposed default | Why |
|---|---|---|---|
| D1 | Application ID / package | `app.sanad.hadith` (**needs your confirmation, Q1**) | Short and readable. It can't be changed after a Play Store release. |
| D2 | Minimum Android version | Android 8.0 (API 26) | Native adaptive icons and modern APIs. Covers the vast majority of active devices. |
| D3 | Target SDK | Latest stable at Phase 1 time (checked, not assumed) | Required by Google Play. |
| D4 | Dependency injection | **Manual DI** (one `AppContainer` class), no Hilt | Fewer dependencies and less build "magic", which is easier for a beginner to follow. It can migrate to Hilt later if the app grows. |
| D5 | Two separate databases | `content.db` (read-only Hadith data) + `user.db` (bookmarks and notes) | Dataset updates replace one file atomically and never touch user data. Rollback is a file swap. |
| D6 | How Hadith data gets into the app | Validated **offline at build time** by a JVM import tool in this repo, shipped as a prebuilt SQLite asset | The phone never parses raw untrusted files in the MVP. Every shipped database has an import report and checksums. |
| D7 | Arabic search engine | SQLite **FTS4** on a separately stored normalized text + SANAD's own Arabic normalizer | FTS4 is available on all Android versions (FTS5 is not guaranteed). The original text is never altered. |
| D8 | Semantic search | **Disabled in MVP**, shown as "unavailable" | No reviewed embedding model or dataset is identified yet (spec §8.D Layer 3). |
| D9 | User-data references | Bookmarks and notes refer to a **stable Hadith key** (e.g. `bukhari:1`), not an internal row number | They survive dataset updates and rebuilds. |
| D10 | Build location | Code is built and unit-tested in this cloud machine. You run it on a device or emulator on your own computer. | There's no emulator here. |

## 4. Open questions for you (only the essential ones)

- **Q1. Package name.** Accept `app.sanad.hadith`, or do you own a domain (e.g. `example.com` → `com.example.sanad`)? This is permanent once published.
- **Q2. Data source strategy.** This is the most important question; see `DATA_SOURCES_AND_LICENSES.md` §5. Which path do we pursue? (a) Request written permission from a publisher such as sunnah.com. (b) Use an openly licensed academic corpus (OpenITI), if its license is confirmed and acceptable. (c) You provide a dataset you've already licensed. Until this is resolved, Phases 1–2 can proceed with **zero Hadith records**. The app will show honest "no dataset installed" states.
- **Q3. Logo artwork.** Do you have a vector file (SVG/AI/PDF) of the approved Book of Knowledge logo? If not, I'll draw an SVG implementation master from the spec in Phase 1 and mark it "for review".
- **Q4. Distribution and money.** Will SANAD be free, and will it be on Google Play? This affects which licenses are usable. For example, "NonCommercial" licenses forbid paid apps.
- **Q5. Your setup.** Do you have a computer (Windows, macOS, or Linux) where you can install Android Studio, and an Android phone for testing?
- **Q6. Repository.** Is it acceptable to build SANAD inside the `Salih-property` repository, or would you prefer a new repository?
- **Q7. Scholarly reviewer.** Is there a qualified person who can review data samples, grading attribution, and the wording of verification messages? This is strongly recommended (see risks R2/R6).

## 5. Risks and unresolved issues

| ID | Risk | Severity | Mitigation |
|---|---|---|---|
| R1 | **No dataset verified and imported yet.** sunnah.com forbids scraping. OpenITI is confirmed as CC BY-NC-SA 4.0 (2026-12-16): usable only if SANAD stays free, and its files still need edition and quality review. | **Blocking for content** | Build infrastructure with no data. Pursue Q2. Never fill gaps with invented records. |
| R2 | Edition and numbering differences (e.g. Muslim numbering differs between the ʿAbd al-Bāqī and other editions; Bukhari has Fath al-Bārī numbering vs. others) | High | Record the edition and numbering scheme per collection. Never mix schemes inside one collection. |
| R3 | Grading data for Bukhari and Muslim: most datasets contain none, and the "Sahih" collection title isn't a per-record grading field | High | Display only gradings present in the dataset, attributed to a named scholar and source. Otherwise show "No grading recorded in installed data". |
| R4 | Arabic normalization mistakes causing false matches or misses | Medium | Conservative normalizer, extensive unit tests, and an original-text integrity check (SHA-256) on every record |
| R5 | Users reading a similarity percentage as "authenticity" | High | No percentages in verification UI. Show category labels plus fixed explanatory text, and never use color alone (spec §8.E). |
| R6 | Verification thresholds are guesses until measured | Medium | Mark thresholds provisional. Calibrate on a reviewed test corpus. Report metrics only when actually measured. |
| R7 | No emulator in the cloud machine | Medium | Robolectric for Compose UI tests, plus manual device testing by you |
| R8 | Font licensing | Low | IBM Plex Sans Arabic, Noto Naskh Arabic, and Inter are all published under the SIL Open Font License 1.1. License files are bundled with the app (to verify at download time in Phase 1). |
| R9 | APK size with two full collections | Low–Medium | About 15,000 records ≈ tens of MB with FTS. To measure in Phase 2. Compressed asset if needed. |
| R10 | Daily Hadith selection | Low | Deterministic choice (date-based index) from installed records only. Disabled when no dataset is installed. |

## 6. TODO list (living)

- [x] Inspect repository and environment
- [x] Draft architecture, schema, brand, data-source, and roadmap documents
- [x] Owner approval of Phase 0 and answers to Q1–Q7 (see §8)
- [x] Phase 1: Android SDK, project, design system, navigation, logo/icon, Room foundation, 32 tests
- [x] Owner review of Phase 1 — approved; owner supplied the final identity board (adopted in Phase 2)
- [x] Phase 2: Arabic normalizer, dataset builder, library, details, lexical search (neutral fixtures only), 75 tests
- [x] Owner review of Phase 2 — approved
- [x] Phase 3: ranked search and text verification, 116 tests — approved
- [x] Phase 4: saved records, groups, notes, recents, search history, reading settings, share/copy, backup/restore, 135 tests
- [x] Owner review of Phase 4 — approved
- [x] Phase 5: signed dataset packages, ordered checks, atomic switch, rollback, data screen, 159 tests
- [x] Owner review of Phase 5 — approved
- [x] Phase 6: release build (R8, AAB, signing setup), licences screen, screen-size and accessibility audit, performance, reports, 173 tests
- [x] Owner review of Phase 6 — approved (all six planned phases complete)
- [x] Track B: exact OpenITI files and editions identified from the 2025.1.9 metadata
- [x] Owner chose the OpenITI primary versions; structure checked (Nawawi split by heading; Bukhari and Muslim lack usable numbering)
- [x] Owner decision: Nawawi's Forty first; Bukhari and Muslim wait for Track A
- [x] OpenITI converter (`convert-openiti`) and the Nawawi settings file; dry run passed (42 records)
- [ ] **Owner: confirm the Zenodo licence field; proofread a sample of the Forty against the printed book; create the dataset key** ← current step
- [ ] Owner creates the release key (`BUILD_AND_RELEASE.md` §5.2) and keeps two backups
- [ ] Owner runs `MANUAL_TEST_CHECKLIST.md` on a real phone
- [ ] Owner creates the dataset signing key (`keygen`, `DATASET_PACKAGE.md` §4) and keeps the private key offline
- [ ] Owner creates the empty `SANAD` repository (the GitHub App may not create repositories) → move the code there
- [ ] Owner sends the Sunnah.com permission request (Track A)
- [ ] OpenITI per-file verification (Track B)
- [ ] Data-source decision and written license evidence (parallel to Phase 1)
- [ ] Import the first licensed dataset (blocked until Track A or B is verified)
- [ ] Google Play only after device testing and licensing (decision 3)

## 7. Phase record

| Phase | Status | Date |
|---|---|---|
| 0 — Planning | Approved | 2026-12-16 |
| 1 — Android foundation | Approved | 2026-12-16 |
| 2 — Library and basic search | Approved | 2026-12-16 |
| 3 — Intelligent search and verification | Approved | 2026-12-16 |
| 4 — User features | Approved | 2026-12-16 |
| 5 — Dataset management and security | Approved | 2026-12-16 |
| 6 — Testing and release | Approved (device checks, release key and dataset still pending with the owner) | 2026-12-16 |

## 8. Owner decisions recorded at Phase 0 approval (2026-12-16)

1. Application ID: `com.sanad.hadith`.
2. Separate repository `SANAD`. `Salih-property` is only a temporary staging location. (Creating the repository from this session was refused by GitHub, HTTP 403, "Resource not accessible by integration", so the owner must create it.)
3. SANAD is free. Google Play only after testing and data licensing are complete.
4. Two data tracks: written permission from Sunnah.com, and verification of the exact OpenITI terms. No import before verification.
5. No scholarly reviewer appointed. No scholarly judgments are invented or attributed.
6. Logo SVG generated with the Isnad nodes ABOVE the book. **Preview shown. Not final until approved.**
7. The original palette is preserved.
8. `#7A5C24` is approved as accessible gold for text and small icons on light backgrounds. The logo gold is unchanged.
9. Separate local databases for immutable Hadith data and user data.
10. SHA-256 is verified against trusted values stored independently of the dataset. A checksum is not proof of source authenticity.
11. No INTERNET permission in the first MVP.
12. Semantic search stays disabled until a reviewed local embedding dataset exists.
13. Similarity percentages are never shown as authenticity scores.
14. No fabricated Hadith or religious placeholder content.
