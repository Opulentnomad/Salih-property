# Dataset provenance report (end of Phase 6)

**Short answer: SANAD 0.6.0-phase6 contains no Hadith dataset.**

## 1. What is shipped in the app
| Item | Shipped? | Notes |
|---|---|---|
| Hadith records | **No** | Not one record, chain of narrators, number or grading. |
| Bundled package list (`BundledPackages.assetNames`) | Yes, **empty** | `ShippedAssetsTest` checks: no database or fixture file in the app, the list matches the packaged files, and no package ships without a trusted key. |
| Trusted dataset keys | **None** | Every package is refused. |
| Fonts | Yes | IBM Plex Sans Arabic, Noto Naskh Arabic, Inter — SIL OFL 1.1, licence texts included. |
| Libraries | Yes | Apache 2.0 (AndroidX, Kotlin…) and MIT (Bouncy Castle), licence texts included. |

## 2. Test fixtures (tests only, never in the app)
| Fixture | Where | Content |
|---|---|---|
| `fixture-neutral` | `tools/dataset-builder/src/testFixtures/` | A few hand-written neutral Arabic sentences about a library, a garden and so on. |
| `fixture-neutral-large` | same file (`writeLargePackage`) | Up to 40,000 sentences generated from neutral word lists (fixed seed 20261216), for performance tests only. |

- Both are marked as test fixtures. The builder's `pack` command **refuses** any dataset whose id starts with `fixture-`, unless a test explicitly allows it, so they cannot become a real package by mistake.
- None of them is religious text, and none imitates Hadith (owner decision 14).

## 3. Licensing tracks (owner decision 4)
| Track | Source | Status |
|---|---|---|
| A | Sunnah.com | A permission request was drafted (`docs/outreach/`). **No permission has been received.** Nothing is imported. |
| B | OpenITI | The licence of each text must be checked one by one. **Not yet verified.** Nothing is imported. |

## 4. What happens before the first real dataset
1. Written permission or a verified licence, recorded in `DATA_SOURCES_AND_LICENSES.md`.
2. The import with the dataset builder, which validates the data and keeps the source's own references and gradings unchanged.
3. Signing with the owner's dataset key, whose public part is added to `TrustedDatasetKeys`.
4. The expected SHA-256 recorded **separately** from the package (owner decision 10).
5. A new provenance report for that dataset.
