# SANAD — Database Schema (Proposed, Phase 0)

SANAD uses **two SQLite databases** (see ARCHITECTURE.md §4):

* `content.db`: Hadith data. Built and validated offline, shipped read-only, replaced only as a whole.
* `user.db`: bookmarks, notes, recents, and search history. Created on the phone and included in backups.

The spec's suggested entities (§6) are kept. The changes are listed in §4 with reasons.

Conventions: `TEXT` is UTF-8. Timestamps are Unix epoch milliseconds (UTC). Every foreign key uses `ON DELETE RESTRICT` in `content.db`, because Hadith data is never cascade-deleted. `PRAGMA foreign_keys=ON` is used.

---

## 1. content.db

### dataset_metadata
| Column | Type | Notes |
|---|---|---|
| dataset_id | TEXT PK | e.g. `sanad-core` |
| dataset_version | TEXT NOT NULL | Semantic version of the SANAD build, e.g. `1.0.0` |
| source_name | TEXT NOT NULL | Publisher or project name |
| source_reference | TEXT NOT NULL | URL or bibliographic reference |
| source_version | TEXT | The source's own version or commit |
| retrieved_at | INTEGER NOT NULL | When the source files were obtained |
| license | TEXT NOT NULL | SPDX ID or "Written permission, ref …" |
| license_evidence | TEXT NOT NULL | Where the permission or license text is archived |
| import_date | INTEGER NOT NULL | |
| checksum_sha256 | TEXT NOT NULL | Of the source files |
| record_count | INTEGER NOT NULL | Imported records |
| expected_record_count | INTEGER | If the source states it |
| validation_status | TEXT NOT NULL | `PASSED` only. Failed builds never produce a DB. |
| builder_version | TEXT NOT NULL | Version of `tools/dataset-builder` |

### collection
| Column | Type | Notes |
|---|---|---|
| id | TEXT PK | Stable slug: `bukhari`, `muslim`, `nawawi40` |
| dataset_id | TEXT FK → dataset_metadata | Provenance |
| name_ar | TEXT NOT NULL | |
| name_en | TEXT | |
| author | TEXT NOT NULL | e.g. محمد بن إسماعيل البخاري |
| description | TEXT | Only from source or reviewed text |
| edition | TEXT | Printed edition the digital text follows, if known |
| publisher | TEXT | |
| numbering_scheme | TEXT NOT NULL | e.g. "Fuad ʿAbd al-Bāqī". **Added, see §4.** |
| licensing_reference | TEXT NOT NULL | |
| sort_index | INTEGER NOT NULL | |

### chapter
Hierarchy: *kitāb* (book) → *bāb* (chapter) via `parent_id`.
| Column | Type | Notes |
|---|---|---|
| id | INTEGER PK | |
| collection_id | TEXT FK → collection | |
| parent_id | INTEGER FK → chapter NULL | NULL = top-level kitāb |
| level | INTEGER NOT NULL | 0 = kitāb, 1 = bāb |
| source_number | TEXT | Book or chapter number as given by source |
| name_ar | TEXT NOT NULL | Original |
| name_en | TEXT | |
| order_index | INTEGER NOT NULL | |

Indexes: `(collection_id, parent_id, order_index)`.

### hadith
One row per **numbered record as the source presents it**.
| Column | Type | Notes |
|---|---|---|
| id | INTEGER PK | Internal only |
| key | TEXT UNIQUE NOT NULL | **Stable key** `"{collection}:{number}"`, e.g. `bukhari:1`. User data refers to this. |
| collection_id | TEXT FK → collection | |
| chapter_id | INTEGER FK → chapter NULL | |
| hadith_number | TEXT NOT NULL | As in source. TEXT because some schemes use suffixes such as `1234a`. |
| sort_index | INTEGER NOT NULL | Reading order |
| canonical_text | TEXT NOT NULL | **Exactly as supplied.** Never modified. |
| canonical_text_sha256 | TEXT NOT NULL | Integrity check. **Added.** |
| isnad_text | TEXT NULL | Only if the source separates isnād |
| matn_text | TEXT NULL | Only if the source separates matn |
| normalized_search_text | TEXT NOT NULL | Derived by `core:arabic`. Never displayed. |
| language | TEXT NOT NULL | `ar` |
| canonical_reference | TEXT NOT NULL | Human-readable, e.g. "صحيح البخاري، رقم 1" |
| dataset_version | TEXT NOT NULL | |
| created_at | INTEGER NOT NULL | Import time |

Indexes: `UNIQUE(key)`, `UNIQUE(collection_id, hadith_number)`, `(collection_id, sort_index)`, `(chapter_id, sort_index)`.

### hadith_fts (FTS4, external content)
```sql
CREATE VIRTUAL TABLE hadith_fts USING fts4(
  content="hadith", normalized_search_text, tokenize=unicode61);
```
Because the text is pre-normalized by SANAD's normalizer, the tokenizer only has to split words. Room's `@Fts4(contentEntity = …)` generates this.

### narrator
| Column | Type | Notes |
|---|---|---|
| id | INTEGER PK | |
| name_ar | TEXT NOT NULL | As in source |
| name_normalized | TEXT NOT NULL | Indexed |
| biographical_reference | TEXT NULL | Only if sourced |

### narration
Used **only when a dataset provides** separate narrations or variants for a record, e.g. a dataset listing the narrator chain separately. SANAD does not infer that two records are "the same Hadith".
| Column | Type | Notes |
|---|---|---|
| id | INTEGER PK | |
| hadith_id | INTEGER FK → hadith | |
| narration_text | TEXT NOT NULL | Original |
| narrator_id | INTEGER FK → narrator NULL | e.g. the Companion |
| source_reference_id | INTEGER FK → source_reference NULL | |
| variation_notes | TEXT NULL | Only sourced notes |

### hadith_narrator (added)
Links a record to its named narrator(s) when the dataset states them, e.g. "عن عمر بن الخطاب". Columns: `hadith_id`, `narrator_id`, `role` (`companion` / `chain_member`), `position`. PK = (`hadith_id`, `narrator_id`, `role`).

### source_reference
Multiple references per record, e.g. the same record's number in another edition, or a cross-reference given by the source.
| Column | Type | Notes |
|---|---|---|
| id | INTEGER PK | |
| hadith_id | INTEGER FK → hadith | |
| collection_id | TEXT FK → collection | |
| volume | TEXT NULL | |
| page | TEXT NULL | |
| hadith_number | TEXT NULL | |
| edition | TEXT NULL | |
| numbering_scheme | TEXT NULL | |
| source_identifier | TEXT NOT NULL | Where this reference came from (dataset + field) |

### scholarly_grading
Each grading is a separate, attributed row. **Rows are never merged or summarized.**
| Column | Type | Notes |
|---|---|---|
| id | INTEGER PK | |
| hadith_id | INTEGER FK → hadith | |
| scholar_name | TEXT NOT NULL | e.g. الألباني |
| grading_text | TEXT NOT NULL | Verbatim from source |
| grading_reference | TEXT NOT NULL | Book or work where the grading appears |
| source_reference_id | INTEGER FK NULL | |
| date_or_edition | TEXT NULL | |
| dataset_id | TEXT FK | Provenance |

Import rejects a grading row missing `scholar_name` or `grading_reference`. An unattributed grading is never shown.

### topic / hadith_topic
As in the spec, populated **only from a reviewed source**. They stay empty in the MVP unless such a source exists.

### import_report
Stores the build report inside the DB, so the app can show "About this data".
Columns: `id`, `dataset_id`, `created_at`, `imported`, `rejected`, `duplicates`, `missing_refs`, `warnings_json`, `report_sha256`.

### synonym (optional, Phase 3)
`term_normalized`, `synonym_normalized`, `source`. Only from a reviewed list. Empty is acceptable.

### semantic_vector (deferred)
`hadith_id`, `model_name`, `model_version`, `dataset_version`, `vector BLOB`, `generation_doc`. Not created until a reviewed embedding source exists.

---

## 2. user.db (Room, schema version 2 — Phase 4)

| Table | Columns | Notes |
|---|---|---|
| bookmark_group | id PK, name, created_at, sort_index | User-named groups |
| bookmark | id PK, hadith_key TEXT **UNIQUE**, label TEXT, created_at | One saved entry per record. `label` is the record's location ("collection · number") saved at the time, so the entry stays readable if the record later disappears from the dataset |
| bookmark_group_member | bookmark_id FK → bookmark (CASCADE), group_id FK → bookmark_group (CASCADE); PK (bookmark_id, group_id) | A saved record can be in many groups. Deleting a group never deletes saved records |
| note | id PK, hadith_key TEXT, note_text, created_at, updated_at | The user's own text. Never mixed into the record text. Saving an empty note deletes it |
| recent_view | hadith_key PK, viewed_at | Kept: last 100. Shown: last 30 |
| search_history | id PK, query_text, created_at, mode TEXT (default `ALL_WORDS`) | Kept: last 50. Shown: last 10. Off switch and clear button in Settings |

User data uses `hadith_key` (TEXT) instead of a foreign key, because the content DB is a separate file. When a dataset update no longer contains a key, the item is shown as «هذا السجل غير موجود في البيانات المثبتة حالياً» with its saved label and key, and is **never silently deleted**. Only the user can remove it (tested: `UserDataRepositoryTest.bookmarksToMissingRecordsAreKeptAndLabelled`, `UserFeaturesUiTest.missingRecordIsKeptAndLabelled`).

Preferences (theme, font size, line spacing, history on/off) are kept in **DataStore**, not in SQL.

Backup and restore of all of the above: see [BACKUP_FORMAT.md](BACKUP_FORMAT.md).

### Migration 1 → 2 (explicit `UserMigrations.MIGRATION_1_2`)

Version 1 (Phase 1) allowed the same key several times, once per group. Version 2 keeps one entry per key:

1. Remember every (key, group) pair from v1.
2. Create the new `bookmark` table with one row per key, keeping the **earliest** `created_at`.
3. Create `bookmark_group_member` and re-attach every remembered group.
4. Add `search_history.mode` with default `ALL_WORDS`.

Notes, recent views and search history are kept unchanged. Tested with Room's `MigrationTestHelper` against the exported schemas (`UserMigrationTest`).

---

## 3. Integrity checks

The builder runs these before writing. The app runs them on every package before it is activated, and on the previous dataset before a rollback. Order and details: `DATASET_PACKAGE.md` §2.

1. The package signature, then the file size and SHA-256 against the **signed** manifest. Rollback skips the whole-file SHA; see DATASET_PACKAGE.md §3.
2. `dataset_metadata`:
   - exactly one row, matching the manifest's id and version;
   - status `PASSED`;
   - `record_count` equals the actual number of rows;
   - every row carries that dataset version.
3. Schema: `PRAGMA user_version`, the Room identity hash and the normalizer version match the app (`ContentDatabase.SCHEMA_VERSION` / `SCHEMA_IDENTITY_HASH`; a test keeps them equal to the exported schema).
4. `PRAGMA integrity_check` = `ok` (this includes the FTS4 index), and `PRAGMA foreign_key_check` returns empty.
5. The SHA-256 of `canonical_text` is recomputed for every row and compared with the stored value. This detects any modification.
6. Test-only: every row maps back to a source record (the provenance test in TESTING.md).

## 4. Changes from the spec's suggested entities (and why)

| Change | Reason |
|---|---|
| Two databases | Atomic dataset replacement without touching user data |
| `hadith.key` stable text key | User data and shared references survive rebuilds |
| `hadith_number` as TEXT | Some numbering schemes have suffixes |
| `canonical_text_sha256` | Lets tests and the app prove the text wasn't modified (rules 12, 15) |
| `isnad_text` / `matn_text` (nullable) | Supports precise matching only when the source separates them. Never inferred. |
| `collection.numbering_scheme` | Edition and numbering differences are a major source of wrong references |
| `hadith_narrator` | Narrator links without forcing every record to have a Narration row |
| `import_report` table | Provenance visible inside the app |
| `dataset_id` on collection and grading | Every record is traceable to its dataset |

## 5. Migrations

* `content.db` is versioned by `dataset_version` and replaced as a whole, through a signed package and an atomic switch (Phase 5). The previous dataset is kept for rollback. No in-place migrations of religious data. A new content schema needs a new app version: packages built for another schema are refused at the SCHEMA step.
* `user.db` uses Room auto-migrations or explicit `Migration` classes. **Destructive migration is disabled.** Every schema version is exported (`room.schemaLocation`) and migration-tested.
