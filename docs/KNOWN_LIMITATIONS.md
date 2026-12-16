# Known limitations (end of Phase 6, version 0.6.0-phase6)

This is an honest list of what SANAD **does not** do yet, or what has **not** been checked. Nothing here is hidden in the app.

## Content
1. **No Hadith dataset is included.** The app shows honest empty states on Home, Library, Search and Verify. Collections are added only after licensing and provenance are verified (owner decision 4). See `DATASET_PROVENANCE_REPORT.md`.
2. **No trusted dataset key exists yet.** `TrustedDatasetKeys` is empty, so the app refuses **every** dataset package, including a correctly signed one. The owner must create the key (`DATASET_PACKAGE.md` §4) and add its public part in a new build.
3. **Verification and search are tested only on neutral test fixtures** (generated, non-religious sentences). Their quality on real Hadith text (tashkeel variants, long chains of narrators, different editions) is unknown until a licensed dataset exists.
4. **Semantic (meaning-based) search is off** (owner decision 12). Only word and phrase search exist.
5. **No scholarly review** (owner decision 5). The app never judges authenticity. It only shows the source's own grading, when the dataset contains one.

## Testing
6. **Nothing was run on a real phone or emulator.** The cloud build machine has neither. Screens, sizes, fonts and TalkBack labels were tested with Robolectric, which simulates Android on a computer. Real TalkBack speech, real file pickers, the share sheet, airplane mode and cold start time must be checked by the owner (`MANUAL_TEST_CHECKLIST.md`).
7. **Performance numbers come from a computer, not a phone** (see `TESTING.md`, Phase 6). A mid-range phone may be several times slower. Measured with 40,000 generated records.
8. **The signed release was tested only with a throwaway key**, which was then deleted. The real release key does not exist yet; the owner creates and keeps it.
9. The **AAB**'s permissions were not dumped (bundletool is not installed). The APKs built from the same manifest have no internet permission.

## Storage
10. **Installing a dataset needs free space for about three copies**: the staging copy, the active one and the previous one, which is kept for rollback. With 40,000 records the database was 65 MB (the compressed package was 9 MB).
11. **Rollback re-checks** the previous dataset's metadata, schema and integrity, but not the whole-package SHA-256. The original package file is not kept.

## Interface
12. On Saved, at very large font sizes, the tab names **scroll sideways** instead of fitting on one screen.
13. The bottom navigation labels stop growing at **130%** of normal size, and shrink a little if needed, so that words are not split.
14. Record previews in lists are **intentionally cut** after a few lines. The full text is on the record screen.
15. Licence texts are shown **in English**, as the licences are written; they are legal texts and are not translated.

## Not in this version (by decision)
16. No internet, account, cloud sync, ads, analytics or remote dataset download (owner decisions 3 and 11).
17. No Google Play release until testing and licensing are complete (owner decision 3).
