# Changelog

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
