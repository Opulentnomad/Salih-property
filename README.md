# SANAD (سند)

An offline-first Android app for Hadith reference: a library, intelligent search, and evidence-based verification against trusted, licensed datasets.

**Status:** Phase 5 (signed dataset packages, ordered checks, safe install with rollback, data screen and import report) is implemented and awaiting owner approval. The app trusts no signing key yet, so it installs no package. **No Hadith data is included.** Collections are added only after their licensing and provenance are verified; until then the app shows honest empty states, and features are tested with neutral, non-religious fixtures.

- Application ID: `com.sanad.hadith`. Free, no ads, no tracking, no account. **Requests no internet permission.**
- Kotlin, Jetpack Compose, Material 3, Room, DataStore, Navigation Compose. Arabic-first, right-to-left.

## Quick start
See **[docs/BUILD_AND_RELEASE.md](docs/BUILD_AND_RELEASE.md)** (beginner-friendly). In short, in the project folder:
```bash
./gradlew assembleDebug   # builds app/build/outputs/apk/debug/app-debug.apk
./gradlew test            # runs the automated tests
```

## Documents
| Document | Contents |
|---|---|
| [docs/PROJECT_PLAN.md](docs/PROJECT_PLAN.md) | Decisions, risks, TODO, phase record |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Layers, modules, decisions, notes for each phase |
| [docs/DATABASE_SCHEMA.md](docs/DATABASE_SCHEMA.md) | Content and user databases |
| [docs/BRAND_GUIDELINES.md](docs/BRAND_GUIDELINES.md) | Design tokens, logo, icons |
| [docs/DATA_SOURCES_AND_LICENSES.md](docs/DATA_SOURCES_AND_LICENSES.md) | Data sources, licensing tracks A & B |
| [docs/IMPLEMENTATION_ROADMAP.md](docs/IMPLEMENTATION_ROADMAP.md) | Phases 1–6 |
| [docs/BUILD_AND_RELEASE.md](docs/BUILD_AND_RELEASE.md) | Build instructions |
| [docs/TESTING.md](docs/TESTING.md) | Tests and results |
| [docs/DATA_IMPORT_GUIDE.md](docs/DATA_IMPORT_GUIDE.md) | Dataset builder: format, checks, how to ship an approved dataset |
| [CHANGELOG.md](CHANGELOG.md) | Changes |
| [docs/SEARCH_DESIGN.md](docs/SEARCH_DESIGN.md) | Normalization v2, ranking groups, synonyms policy |
| [docs/VERIFICATION_RULES.md](docs/VERIFICATION_RULES.md) | The four categories, exact wording, thresholds, transparency |
| [docs/BACKUP_FORMAT.md](docs/BACKUP_FORMAT.md) | Backup file format and restore rules |
| [docs/DATASET_PACKAGE.md](docs/DATASET_PACKAGE.md) | Signed dataset packages, the checks, install and rollback, owner key commands |
| [docs/screenshots/phase5/](docs/screenshots/phase5/) | Current screen images (light/dark; empty and neutral-fixture) |
| [docs/screenshots/phase4/](docs/screenshots/phase4/) | Phase 4 images |
| [docs/screenshots/phase3/](docs/screenshots/phase3/) | Phase 3 images |
| [docs/screenshots/phase2/](docs/screenshots/phase2/) | Phase 2 images |
| [docs/screenshots/phase1/](docs/screenshots/phase1/) | Phase 1 images (earlier logo) |
| [branding/](branding/) | Logo master, generator, variants, previews |
