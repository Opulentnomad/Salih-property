# SANAD (سند)

An offline-first Android app for Hadith reference: a library, intelligent search, and evidence-based verification against trusted, licensed datasets.

**Status:** Phase 1 (Android foundation) is implemented and awaiting owner approval. **No Hadith data is included.** Collections are added only after their licensing and provenance are verified.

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
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Layers, modules, decisions, Phase 1 notes |
| [docs/DATABASE_SCHEMA.md](docs/DATABASE_SCHEMA.md) | Content and user databases |
| [docs/BRAND_GUIDELINES.md](docs/BRAND_GUIDELINES.md) | Design tokens, logo, icons |
| [docs/DATA_SOURCES_AND_LICENSES.md](docs/DATA_SOURCES_AND_LICENSES.md) | Data sources, licensing tracks A & B |
| [docs/IMPLEMENTATION_ROADMAP.md](docs/IMPLEMENTATION_ROADMAP.md) | Phases 1–6 |
| [docs/BUILD_AND_RELEASE.md](docs/BUILD_AND_RELEASE.md) | Build instructions |
| [docs/TESTING.md](docs/TESTING.md) | Tests and results |
| [CHANGELOG.md](CHANGELOG.md) | Changes |
| [docs/screenshots/phase1/](docs/screenshots/phase1/) | Screen images (light/dark) |
| [branding/](branding/) | Logo master, generator, variants, previews |
