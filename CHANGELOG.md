# Changelog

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
