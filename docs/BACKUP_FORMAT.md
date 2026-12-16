# SANAD backup format — `sanad-backup/1`

A backup is one JSON file (UTF-8). The user creates it from **Settings → Backup → Create backup** and chooses where to save it with Android's file picker. SANAD has no account, no cloud and no INTERNET permission, so the app never sends the file anywhere. The user decides where it goes.

## What is in a backup

| Field | Content |
|---|---|
| `format` | Always `"sanad-backup/1"` |
| `app` | `"SANAD"` |
| `exported_at` | Time of export (milliseconds since 1970, UTC) |
| `groups[]` | `id`, `name`, `created_at`, `sort_index` |
| `bookmarks[]` | `key` (record key), `label` (location saved with it), `created_at`, `groups` (list of group ids) |
| `notes[]` | `key`, `text` (the user's own note), `created_at`, `updated_at` |
| `recent_views[]` | `key`, `viewed_at` |
| `search_history[]` | `text`, `mode` (`EXACT_PHRASE` or `ALL_WORDS`), `created_at` |
| `settings` | `theme_mode` (`SYSTEM`/`LIGHT`/`DARK`), `font_scale` (`SMALL`/`NORMAL`/`LARGE`/`LARGER`/`LARGEST`), `line_spacing` (`COMPACT`/`NORMAL`/`RELAXED`), `search_history_enabled` (true/false) |

**No Hadith text is ever written to a backup.** Records are referred to by their stable key only. The text always comes from the installed, checksum-verified dataset. This means a backup cannot carry altered religious text into the app.

A backup contains the user's private notes and search history. The screen says so before the file is created.

## Restore rules

1. The file is read fully, then **validated completely before anything changes**. Restore is refused, with an Arabic message and no change at all, if:
   - the file is larger than 20 MB, is not JSON, or `format` is not `sanad-backup/1`;
   - any list is missing or has more than 100,000 items;
   - a key is empty, longer than 200 characters, or contains control characters;
   - a group id is not positive, a group name is empty or longer than 60 characters, or two groups share an id;
   - a bookmark points to a group that is not in the file, or the same key is saved twice;
   - a note is empty or longer than 10,000 characters;
   - a search entry is empty, longer than 200 characters, or has an unknown mode;
   - a time is negative, or a setting has an unknown value.
2. The app asks for confirmation: restoring **replaces** all current saved records, groups, notes, recent views and search history.
3. All user data is replaced in **one database transaction**: it either all succeeds or nothing changes. Then the settings are applied.
4. Keys that are not in the installed dataset are restored like any other. They show as "not in the installed dataset" and are never deleted automatically.
5. Labels longer than 300 characters are shortened to 300.

## Tests

- `BackupRepositoryTest.backupWipeRestoreIsIdentical`: export → wipe everything → restore → export again. Both files are identical except `exported_at`.
- `BackupRepositoryTest.invalidBackupsChangeNothing`: every invalid case above is rejected, and the existing data and settings are unchanged afterwards.

## Compatibility

A future format change will use a new name (`sanad-backup/2`). The app will keep reading older formats, or say clearly that it cannot. It will never guess.
