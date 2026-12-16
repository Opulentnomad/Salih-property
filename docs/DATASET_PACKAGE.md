# SANAD dataset packages (format `sanad-dataset/1`) — Phase 5

This document explains how a Hadith dataset gets into the app safely, and how to go back to the previous one.

**In plain words:** the app accepts a dataset only as a *signed package*. The signature works like a seal that only the owner can make. The app has the owner's *public* key built in, so it can check the seal, but it can never make one. If any check fails, the package is refused and the installed data does not change.

> **Status today:** the app trusts **no key**. `TrustedDatasetKeys.keys` is empty on purpose, so **every package is refused** at the signature step. A key is added only after the owner creates one (§4), and a dataset is installed only after its licensing and provenance have been verified (owner decision 4).

## 1. What a package contains

A package is one file with the extension `.sanad`. It is a ZIP archive with **exactly three entries, in this order**:

| Entry | What it is |
|---|---|
| `package.json` | The manifest: a short signed description of the dataset (table below). |
| `package.sig` | An Ed25519 signature (Base64) over the **exact bytes** of `package.json`. |
| `content.db` | The SQLite database made by the dataset builder (`DATA_IMPORT_GUIDE.md`). |

The file must end with a complete ZIP "end of archive" record that lists exactly 3 entries. A cut-off (truncated) file is therefore refused, even when it is cut only at the very end.

**Size limits:** manifest 64 KB, signature 1 KB, database 1 GB.

### Manifest fields

| Field | Meaning |
|---|---|
| `format` | Always `sanad-dataset/1`. |
| `dataset_id`, `dataset_version` | Must match the single row of `dataset_metadata` inside `content.db`. |
| `source_name`, `license` | Copied from the database. Shown on screen. |
| `record_count` | Must equal the number of records in the database. |
| `content_file` | Always `content.db`. |
| `content_size`, `content_sha256` | The exact size and SHA-256 fingerprint of `content.db`. |
| `schema_version`, `schema_identity_hash` | Must match the database structure this version of the app expects. |
| `normalizer_version` | The Arabic search normalizer the index was built with. Must match the app. |
| `builder_version`, `created_at` | Which builder made the package, and when. |
| `key_id` | The first 16 hex characters of SHA-256(public key). Must be the key that actually signed the package. |

The expected fingerprint (`content_sha256`) sits **inside the signed manifest**, and the signature is checked against public keys **compiled into the app**. So the trusted checksum is stored apart from the dataset itself (owner decision 10). Nobody can change the database and its fingerprint together without breaking the signature.

## 2. The checks, in order

Each check runs only if the one before it passed. The screen lists these steps, and a refusal names the step that failed.

1. **File (سلامة الملف):** a complete ZIP with exactly the three expected entries, within the size limits.
2. **Signature (التوقيع الرقمي):** `package.sig` is a valid Ed25519 signature of `package.json` by a key in `TrustedDatasetKeys`. No trusted key means refused.
3. **Manifest (وصف الحزمة):** `package.json` is complete and well formed, and its `key_id` is the signing key.
4. **Checksum (البصمة):** the size and SHA-256 of `content.db` match the signed manifest. They are computed while the file is copied, before anything opens it.
5. **Metadata (بيانات المجموعة):**
   - exactly one `dataset_metadata` row;
   - id and version match the manifest;
   - validation status `PASSED`;
   - the record count matches the manifest and the real count;
   - every record carries the same dataset version;
   - test fixtures are refused.
6. **Schema (بنية قاعدة البيانات):** SQLite `user_version`, the Room identity hash and the normalizer version match what this app expects.
7. **Integrity (سلامة المحتوى):**
   - SQLite `integrity_check` returns exactly `ok`. This also checks the full-text search index.
   - `foreign_key_check` is empty.
   - The stored SHA-256 of every record's text matches the text.

## 3. How install and rollback work (the safe part)

Everything lives in the app's private folder `files/datasets/`:

```
datasets/
  staging/<id>/     a package being copied and checked (deleted if anything fails)
  slots/<id>/       an installed dataset: content.db + package.json + package.sig
  state.json        which slot is "active" and which is "previous"
```

- **Install:**
  1. The package is copied into `staging/` and checked (§2).
  2. You see the result and press **Activate** (تفعيل).
  3. The checked folder moves into `slots/`.
  4. `state.json` is replaced in one atomic step: written to a temporary file, flushed to disk, then renamed over the old one.
  
  Until that final rename, the old dataset is still the active one. A crash or power cut at *any* point leaves either the old dataset or the new one, never a mix. Tests simulate a crash at every step.
- **Start-up clean-up:** leftovers from an interrupted install (staging folders, a temporary state file, slots that are not listed) are deleted. If `state.json` itself cannot be read, **nothing is deleted**.
- **Two datasets are kept:** the active one and the previous one. Older ones are removed after a successful switch.
- **Rollback** (الرجوع للبيانات السابقة):
  1. You confirm in a dialog.
  2. The app checks the previous dataset **again**: its stored signature against today's trusted keys, then metadata, schema and integrity.
  3. Only then does it swap active and previous, in the same atomic way.
  
  > **Limitation:** rollback cannot re-check the whole-file SHA-256. Android adds a small `android_metadata` table to a database the first time it opens it, which changes the file's bytes. The record-by-record text fingerprints and SQLite's integrity check still run.
- While data is switched, the content database is closed and every screen reloads. Your saved records, notes and history are in a separate database (owner decision 9) and are not touched.

## 4. Commands for the owner (on your computer)

Run these **in the project folder** (the folder that contains `gradlew`). Each one is a single command.

**a) Create your signing key, once:**
```bash
./gradlew :tools:dataset-builder:run --args="keygen --private $HOME/sanad-keys/owner.private-key --public $HOME/sanad-keys/owner.public-key"
```
This makes two files:
- `owner.private-key` — **secret**. Readable only by you (chmod 600). Keep it **outside** the project folder, with an offline backup (for example a USB drive in a safe place). Never send it, upload it or commit it; `.gitignore` blocks `*.private-key` as an extra guard. If it is lost, you cannot sign new packages. If it leaks, anyone can sign, and the key must be removed from the app in a new release.
- `owner.public-key` — 64 hex characters. Safe to share. This is what goes into the app.

**b) Put the public key in the app** (only once a dataset is approved). In `app/src/main/kotlin/com/sanad/hadith/dataset/TrustedDatasetKeys.kt`:
```kotlin
val keys: List<TrustedKey> = listOf(
    TrustedKey.fromHex("<the 64 characters from owner.public-key>", label = "SANAD owner key 1"),
)
```

**c) Build, then sign a dataset:**
```bash
./gradlew :tools:dataset-builder:run --args="--input path/to/source-package --output build/datasets/content.db"
./gradlew :tools:dataset-builder:run --args="pack --db build/datasets/content.db --private-key $HOME/sanad-keys/owner.private-key --output build/datasets/my-dataset-1.0.0.sanad"
```
`pack` refuses a database whose validation did not pass, refuses test fixtures, and never overwrites an existing file.

**d) Check a package before giving it to anyone:**
```bash
./gradlew :tools:dataset-builder:run --args="verify-package --package build/datasets/my-dataset-1.0.0.sanad --public-key $HOME/sanad-keys/owner.public-key"
```

**e) Install it on the phone:** copy the `.sanad` file to the phone. Then in the app open **الإعدادات → إدارة البيانات وإصداراتها** (Settings → Manage data and its versions), tap **اختيار حزمة بيانات** (Choose a data package), and press **تفعيل** (Activate) after the checks pass. The app never uses the internet (owner decision 11).

**Shipping a package inside the app** (optional): put it in `app/src/main/assets/datasets/` and add its file name to `BundledPackages.assetNames`. It goes through the same checks at first start. `ShippedAssetsTest` fails if the folder and the list differ, or if a package is shipped while no key is trusted.

## 5. What a signature does **not** prove

A valid signature and fingerprint prove that the file is **exactly what the key owner signed**, unchanged since then. They do **not** prove:
- that the source is authentic;
- that the licence allows use;
- anything about the scholarly status of any narration.

Those rest on the documented provenance and licence evidence (`DATA_SOURCES_AND_LICENSES.md`), which is shown in the import report on the data screen exactly as the builder recorded it.

## 6. Not included (needs the owner's approval)

Downloading packages from the internet. It would need the Android INTERNET permission, which the first MVP does not request (owner decision 11).

## 7. Where the code is

| Part | Location |
|---|---|
| Package format, Ed25519, reader/writer | `core/datasetpackage` (pure Kotlin, BouncyCastle 1.87 for Ed25519 on all Android versions) |
| Database checks (metadata, schema, integrity) | `data/.../dataset/ContentDatabaseChecks.kt` |
| Store, atomic switch, rollback, recovery | `data/.../dataset/DatasetStore.kt` |
| Screen | `app/.../feature/datasets/` |
| Trusted keys, shipped packages | `app/.../dataset/TrustedDatasetKeys.kt` |
| Owner commands | `tools/dataset-builder` (`keygen`, `pack`, `verify-package`) |
