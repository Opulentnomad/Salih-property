# SANAD — Data Import Guide (dataset builder v1)

> **No Hadith dataset may be imported until its licensing and provenance are verified**
> (owner decision 4, 2026-12-16 — see `DATA_SOURCES_AND_LICENSES.md`). This guide explains the
> tool so it is ready when a source is approved. As of today **no dataset has been imported**.

## 1. What the builder does (in plain words)

`tools/dataset-builder` is a small program that runs on a computer (never inside the phone app).
It takes a **source package** (a folder of files from an approved source), checks it very strictly,
and — only if every check passes — writes one database file, `content.db`, that the app can read.

```
source package (manifest.json + CSV/JSON files)
        │  checks: licence fields, file SHA-256, UTF-8, required fields, duplicates,
        │          references, record count
        ▼
staging file (hidden) ── integrity + foreign-key checks ──► atomic rename ──► content.db
        │                                                                         + report (.md, .json)
        └─ any error → staging file deleted, NO database written, report lists every error
```

Guarantees:
* The text is stored **exactly as read**: no trimming, no Unicode normalization, no corrections.
  The SHA-256 of each text is stored next to it and tests check it equals the hash of the source field.
* A failed run never creates or replaces `content.db` (an older one stays untouched).
* Every record carries its dataset id; licence and licence-evidence fields are mandatory.
* Tables are created from Room's exported schema (`core/database/schemas/…/1.json`), so the app opens the file unchanged.
* A separate search column is filled with the normalized text (`core:arabic`, normalizer v1); it is never displayed.

## 2. Source package format (`sanad-source/1`)

A folder containing `manifest.json` and the data files it lists.

```json
{
  "format": "sanad-source/1",
  "dataset_id": "example-source",            // lowercase letters, digits, . _ -
  "dataset_version": "1.0.0",
  "source_name": "Publisher / project name",
  "source_reference": "URL or citation of the exact source",
  "source_version": "commit, release or edition (optional)",
  "retrieved_at": "2026-12-16",
  "license": "Exact licence name or written-permission reference",   // REQUIRED
  "license_evidence": "licenses/<evidence-file>.md",                   // REQUIRED
  "expected_record_count": 1234,               // optional; must match if given
  "files": {
    "collections": {"path": "collections.csv", "sha256": "<64 hex>"},
    "chapters":    {"path": "chapters.csv",    "sha256": "<64 hex>"},
    "hadiths":     {"path": "hadiths.csv",     "sha256": "<64 hex>"},
    "references":  {"path": "references.csv",  "sha256": "<64 hex>"},
    "narrators":   {"path": "narrators.csv",   "sha256": "<64 hex>"},
    "hadith_narrators": {"path": "hadith_narrators.csv", "sha256": "<64 hex>"},
    "gradings":    {"path": "gradings.csv",    "sha256": "<64 hex>"}
  }
}
```
(`collections` and `hadiths` are required; the others are optional.) Comments above are for explanation only — real JSON has none.

Each data file is **UTF-8** and either `.csv` (header row, comma-separated, `"quoted"` fields with `""` for a quote)
or `.json` (an array of objects whose values are strings or numbers). Empty value = absent.

| File | Required columns | Optional columns |
|---|---|---|
| collections | `id`, `name_ar`, `author`, `numbering_scheme`, `licensing_reference`, `sort_index` | `name_en`, `description`, `edition`, `publisher` |
| chapters | `id` (integer), `collection_id`, `name_ar`, `order_index` | `parent_id` (sub-chapter), `source_number`, `name_en` |
| hadiths | `collection_id`, `hadith_number`, `sort_index`, `text`, `canonical_reference` | `chapter_id`, `isnad_text`, `matn_text` (only if the source separates them), `language` (default `ar`) |
| references | `hadith_key` (`<collection_id>:<hadith_number>`), `collection_id`, `source_identifier` | `volume`, `page`, `hadith_number`, `edition`, `numbering_scheme` |
| narrators | `id`, `name_ar` | `biographical_reference` |
| hadith_narrators | `hadith_key`, `narrator_id`, `role`, `position` | — |
| gradings | `hadith_key`, `scholar_name`, `grading_text`, `grading_reference` | `date_or_edition` |

A grading without a named scholar **and** a reference is rejected. Gradings are stored verbatim, one row each — never merged or computed.

## 3. Checks (any error = no database)

| Check | Example rejection |
|---|---|
| Manifest complete, licence + evidence present | `required field 'license' is missing or empty` |
| File SHA-256 equals the manifest | `files.hadiths: SHA-256 mismatch` |
| Strict UTF-8, no replacement/control characters | `hadiths.csv: not valid UTF-8` |
| Required fields, integers where needed | `hadiths row 12: required field 'text' is missing` |
| Duplicates (ids, hadith number or sort index per collection, narrator links) | `duplicate hadith_number '7' in collection 'x'` |
| References (collection, chapter, parent chapter, hadith key, narrator) | `unknown chapter_id 99` |
| Chapter tree (same collection, no cycles) | `parent cycle` |
| Record count equals `expected_record_count` | `record count 41 does not match expected_record_count 42` |
| Test fixtures (`fixture-…` ids) refused unless `--allow-fixture` | `is a test fixture; refusing to build it` |

Warnings (do not stop the build, listed in the report): text not in Unicode NFC form (kept unchanged), identical texts inside one collection.

## 4. Running it

Run **in the project folder**:
```bash
./gradlew :tools:dataset-builder:run --args="--input path/to/source-package --output build/datasets/content.db"
```
* Exit code 0: `content.db` written, plus `content.db.import-report.md` and `.json` next to it.
* Exit code 1: validation failed, **no database written**; read the report for every error.

The report shows the **output database SHA-256**. That value is what the app trusts — see §5.

## 5. Getting an approved dataset into the app (after licensing approval only)

1. Record the source in the dataset register (`DATA_SOURCES_AND_LICENSES.md` §4), with licence evidence in `licenses/`.
2. Build `content.db` with the builder. Keep the report with the release notes.
3. Sign it into a `.sanad` package with the owner's private key (`pack`), and check the result with `verify-package`.
   The steps and commands are in **`DATASET_PACKAGE.md` §4**.
4. Install it from **Settings → Manage data and its versions** on the phone, or ship it in
   `app/src/main/assets/datasets/` and list it in `BundledPackages`.

The app runs the checks in this order: file → signature → manifest → checksum → metadata → schema → integrity.
If any check fails, nothing is installed and the current data stays as it is.
The expected checksum comes from the signed manifest, verified with public keys compiled into the app,
so it is kept apart from the dataset itself.
**A matching checksum and signature prove the file is unchanged since the owner signed it.
They do not prove where the data came from.**

## 6. Test fixtures

`tools/dataset-builder/src/testFixtures/…/NeutralFixture.kt` writes a small package of **neutral, non-religious**
sentences about books and libraries (dataset id `fixture-neutral`). It is used only by tests and the review screenshots,
is badged "بيانات اختبار محايدة" on screen, is refused by the builder without `--allow-fixture`, is refused by the app's
installer (and by `pack`), and a test (`ShippedAssetsTest`) fails if it ever appears in the shipped app.

## 7. Converting an OpenITI text (`convert-openiti`)

OpenITI texts use their own layout ("mARkdown"). The command `convert-openiti` turns **one** OpenITI file into a source package (§2). You then build it as usual.

**What the converter changes, and nothing else:**
- It removes the layout marks: `# ` (paragraph), `~~` (line wrap; the wrapped lines are joined with one space), page markers (`PageV01P045`) and milestones (`ms12`).
- It joins the paragraphs of one record with a line break.

Every other character stays as it is: letters, tashkeel, punctuation and the spacing inside a line.

**How records and numbers are found:**
- A record starts at each heading of the chosen level that begins with the chosen word, for example `### | الحديث الأول`.
- The number is read from the heading's own ordinal word (الأول = 1 … الثاني والأربعون = 42). The converter **never counts or invents numbers**. If a heading's ordinal is not the next number, it stops.
- Other sections, such as the author's introduction, are not imported. They are listed in `conversion-report.md`.
- **Pages:** in OpenITI, a page marker closes the page before it. A page is given only when the next marker after the heading, and after the record's last text, both have a number. A marker numbered `V00P000` means "page unknown"; when one comes first, the page is left empty and a warning is written.

**It refuses, and writes nothing, if:**
- the file's SHA-256 is not the one pinned in the settings file;
- it finds an unknown line or markup;
- a heading's ordinal cannot be read, or is out of order;
- a record has a sub-heading or no text;
- the number of records differs from the settings file.

**Settings file** (format `sanad-openiti/1`; one per text, kept in `tools/dataset-builder/sources/`). It names the exact OpenITI version and release, pins the input SHA-256, gives the licence and its evidence, the heading word and level, the expected record count, and the collection details. Every detail is copied from OpenITI's own metadata.

Run **in the project folder**. The output must be a new folder, and the OpenITI file stays outside the project:
```bash
./gradlew :tools:dataset-builder:run --args="convert-openiti --text <path-to-openiti-file> --config tools/dataset-builder/sources/openiti-nawawi40.json --output build/datasets/nawawi40-source"
./gradlew :tools:dataset-builder:run --args="--input build/datasets/nawawi40-source --output build/datasets/nawawi40.db"
```

**Dry run of al-Nawawi's Forty** (2026-12-16, in a working folder outside the project; **nothing added to the app or this repository**):
- 42 records, numbered 1–42 from the headings.
- The author's introduction was skipped.
- 81 page markers and 12 milestones were removed.
- The builder reported PASSED with 0 errors and 0 warnings.
- With whitespace and layout ignored, every record is identical to the source file (42 of 42).
- No record has a page, because an unnumbered page break comes first in each.
- No grading records were created.

**Before this dataset may enter the app:**
1. the Zenodo licence check;
2. a proofread against the printed book;
3. the owner's dataset key and signature;
4. owner approval.
