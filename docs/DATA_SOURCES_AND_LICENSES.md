# SANAD — Data Sources & Licenses (Phase 0 Assessment)

> **Bottom line (updated 2026-12-16):** The OpenITI license is now **confirmed as CC BY-NC-SA 4.0**, so it is usable if SANAD stays free. Its specific Hadith files still need quality and edition review. **No Hadith dataset has yet been fully verified and imported.** No Hadith data has been downloaded or added to this repository. This is a **blocking dependency for content** (risk R1). It does not block building the app's infrastructure.
>
> I'm not a lawyer. This is a technical due-diligence summary, not legal advice. For a public release, have the final license evidence reviewed by someone qualified.

## 1. What "usable" means for SANAD

A dataset can be imported only when **all** of the following are documented in the dataset's entry (§4):

1. The original publisher or authoritative source is identified.
2. The license or written permission explicitly allows **redistribution inside a mobile app**, and is compatible with how SANAD is distributed (free or paid, Play Store). See question Q4.
3. The source URL or publication reference is recorded.
4. The dataset version or commit and the retrieval date are recorded.
5. The collection name, **printed edition**, and **numbering scheme** are verified.
6. Encoding (UTF-8) and completeness (record count against the edition's known count) are checked.
7. Known edition differences are documented.
8. A copy of the license text or permission letter is archived in `licenses/` in this repository.

"Publicly accessible" is **not** treated as "freely redistributable" (spec §3.8).

### A note on old texts vs. digital editions
Sahih al-Bukhari, Sahih Muslim, and al-Arbaʿīn al-Nawawiyya were composed centuries ago, and the works themselves aren't under copyright. However, a specific **digital edition** (its vocalization/tashkeel, editorial corrections, numbering, chapter structure, and the database as a compilation) can carry its own rights, depending on the country (for example, EU database rights). Website terms of use can also restrict copying. So SANAD needs a license or permission for the **specific digital files** it uses.

## 2. Candidate sources reviewed

Update 2026-12-16: these hosts were allowed in the network settings. The OpenITI documentation was read directly. sunnah.com, dorar.net, and zenodo.org **block automated access themselves** (bot protection: Cloudflare or "unusual traffic" pages), so their terms must be read by the owner in a normal browser. The other entries are still based on web search. **Every "status" below must be re-confirmed by reading the primary license text before import.**

| # | Source | What it offers | License status found | Provenance | Assessment |
|---|---|---|---|---|---|
| S1 | **sunnah.com** (website and API) | Bukhari, Muslim, Nawawi 40 with numbering and some gradings; Arabic + English | Its About page states: *"We do not permit the scraping of our data, nor mass reproduction of entire books or collections on other websites."* The API (key on request) exposes "a portion" of the data. No license for bundling in an offline app was found. | It states the Arabic text comes from al-eman.com and hadith.al-islam.com | ❌ **Not usable without written permission.** Scraping is prohibited. Possible route: email the sunnah.com team requesting permission for offline bundling (path A). |
| S2 | **OpenITI corpus** (KITAB project; releases on Zenodo / GitHub) | Machine-readable premodern Arabic texts, including Hadith collections, with per-text metadata and version and annotation status | ✅ **Confirmed 2026-12-16: CC BY-NC-SA 4.0.** Quote from the official FAQ: *"OpenITI is published under the CC BY-NC-SA 4.0 license."* Evidence is in `licenses/openiti-license-evidence.md`. | Texts come mostly from open digital libraries (often al-Maktaba al-Shamela). OpenITI removes copyrighted editorial content. Quality varies per text, and not everything is proofread (per their FAQ). | ✅ **Legally usable if SANAD is free** (NonCommercial). The derived database must be shared under the same license (ShareAlike), and attribution is required. Before import, each file's source edition, numbering, and a proofread sample still need checking. |
| S3 | **fawazahmed0/hadith-api** (GitHub, CDN) | JSON for many collections, with gradings for some | The repository is listed as **The Unlicense**, but a third-party dataset notes that this covers the code, while translations and gradings belong to their authors | The repo has a `References.md` listing sources, which **was not read**: reading other GitHub repositories is outside this session's permitted scope | ⚠️ **Unclear provenance.** The Unlicense on a compilation scraped from other sites doesn't establish that the original sources permitted it. Not recommended as the sole basis for a "trusted" app without tracing every source. |
| S4 | **LK Hadith Corpus** (Univ. of Leeds and King Saud Univ., LREC 2020) | Six books (including Bukhari and Muslim), Arabic + English, with isnād and matn segmented | Described as "freely available for the research community". **No explicit license for app redistribution found.** | Academic, documented methodology | ⚠️ Research use only unless the authors grant permission. Its isnād/matn segmentation would be valuable. Possible route: contact the authors. |
| S5 | **Dorar.net** (الدرر السنية) API | Hadith search with gradings by named scholars | The API terms restrict use to authorized applications. Bulk extraction is prohibited. | Strong scholarly attribution | ❌ Not usable for an offline bundled DB. Possibly relevant for optional online lookups with permission, which is out of scope for the MVP. |
| S6 | Printed-edition publishers (e.g. Dar Taybah, Dar al-Taʾsil, Dar Ibn Kathir) | Authoritative editions | Commercial copyright | Best | Possible only through a licensing agreement (path C). |

Sources: [sunnah.com About](https://sunnah.com/about), [sunnah.com llms.txt](https://sunnah.com/llms.txt), [sunnah.com developers](https://portainer.sunnah.com/developers), [OpenITI documentation](https://openiti.github.io/documentation), [OpenITI Zenodo release](https://zenodo.org/records/17767721), [OpenITI paper (arXiv 1809.03891)](https://arxiv.org/pdf/1809.03891), [fawazahmed0 hadith-api listing](https://awesome.ecosyste.ms/projects/github.com%2Ffawazahmed0%2Fhadith-api), [quranlab/hadith dataset card](https://huggingface.co/datasets/quranlab/hadith), [LK Hadith Corpus paper (LREC 2020)](https://aclweb.org/anthology/2020.lrec-1.415.pdf), [Dorar API terms](https://dorar.net/en/api-services/terms).

## 3. Scholarly gradings

* **Bukhari and Muslim:** these collections are titled *Sahih* by their compilers, but most datasets carry **no per-record grading field**. SANAD will **not** auto-assign a grading to each record. If you want the app to mention the collection-level status, it must be a reviewed, attributed text in the collection's description, e.g. a sourced statement about the collection's standing. That decision is for you and a scholarly reviewer (Q7).
* **Nawawi 40:** some editions include al-Nawawī's own remark (e.g. "رواه البخاري ومسلم"). That's **source attribution by al-Nawawī**, and it will be stored as a source reference or attributed note exactly as written. It won't be converted into a grading.
* Third-party gradings (e.g. al-Albānī) are imported only from a licensed source, each with `scholar_name` and `grading_reference`.

## 4. Dataset register (to be filled per approved source)

> Status 2026-12-16 (Phase 2): the import pipeline exists (`docs/DATA_IMPORT_GUIDE.md`) but **no dataset has been imported
> or bundled**, because neither Track A nor Track B (§7) is complete. The register stays empty until then.

| Field | Bukhari | Muslim | Nawawi 40 |
|---|---|---|---|
| Source / publisher | — | — | — |
| License / permission | — | — | — |
| License evidence file | — | — | — |
| URL / reference | — | — | — |
| Version / commit | — | — | — |
| Retrieval date | — | — | — |
| Printed edition followed | — | — | — |
| Numbering scheme | — | — | — |
| Expected record count | — (depends on numbering scheme; to be taken from the source, not assumed) | — | — (al-Nawawī's work traditionally has 42 hadiths despite the name; to be confirmed against the chosen edition) |
| Checksum (SHA-256) | — | — | — |
| Known differences | — | — | — |

## 5. Recommended paths (your decision, Q2)

| Path | Description | Pros | Cons |
|---|---|---|---|
| **A. Permission from sunnah.com** | Email their team, explain that SANAD is a free, offline, ad-free reference app with full attribution, and ask for written permission to bundle the Arabic text of the three collections | Well-known, consistent numbering, widely trusted | Uncertain answer and timeline. Permission may cover only part of the data. |
| **B. OpenITI** (after verifying the license) | Use the specific OpenITI text files for the three works, with full metadata | Academic provenance and an open license (if confirmed) | NC/SA terms (if they apply) constrain distribution. Quality and numbering need review, and structuring requires more work. |
| **C. Licensed publisher data** | Purchase or obtain a license from a publisher or established digital library | Most authoritative | Cost and negotiation |
| **D. Combination** | E.g. B for the text, A or C for numbering cross-references | Best coverage | More complex provenance |

**Recommendation (updated):** if SANAD will be free, **path B (OpenITI) is now legally viable**. Next, the specific Bukhari, Muslim, and Nawawi files are examined (edition, numbering, annotation status). In parallel, path A (asking sunnah.com) is still worth pursuing for its consistent numbering. Choose once the answers are in. Meanwhile, Phases 1–2 build and test the import pipeline using **synthetic, clearly non-religious test fixtures**: Latin placeholder strings such as `"TEST RECORD 001"` used only in unit tests and never shipped. This satisfies the rule against fake religious records, because the fixtures aren't Hadith and can't be mistaken for Hadith.

> Note on test fixtures: because normalization and verification must be tested on real Arabic morphology, some tests need Arabic strings. These will be **neutral, non-religious Arabic sentences** (e.g. "ذهب الطالب إلى المكتبة"), not Hadith text and not invented Hadith. Once a licensed dataset exists, accuracy tests run against the real imported records.

## 6. Fonts and other third-party assets

| Asset | License (expected) | Verify in Phase 1 |
|---|---|---|
| IBM Plex Sans Arabic | SIL OFL 1.1 | Bundle the `OFL.txt` file |
| Noto Naskh Arabic | SIL OFL 1.1 | Bundle the `OFL.txt` file |
| Inter | SIL OFL 1.1 | Bundle the `OFL.txt` file |
| Material Symbols | Apache 2.0 | Include the notice |
| AndroidX / Kotlin libraries | Apache 2.0 | Generate an "Open-source licenses" screen |

## 7. Owner decisions (2026-12-16) and current status of both tracks

Decisions: SANAD is **free**. Google Play publication is planned **only after** testing and licensing are complete. Two parallel tracks. **No dataset is imported or redistributed until its licensing and provenance are verified.** No scholarly reviewer is appointed yet, so SANAD shows no scholarly judgment unless it is a verbatim, attributed grading present in a verified source.

### Track A — Sunnah.com written permission
| Step | Status |
|---|---|
| Draft request letter | ✅ `docs/outreach/SUNNAH_COM_PERMISSION_REQUEST.md` |
| Owner sends it from their own email (automated access to sunnah.com is blocked) | ⏳ Waiting for the owner |
| Reply archived in `licenses/` and recorded here | ⏳ |

### Track B — OpenITI exact licensing terms
Confirmed so far: the corpus-level license is **CC BY-NC-SA 4.0** (`licenses/openiti-license-evidence.md`). This is compatible with a free app, as long as the database derived from it is shared alike and attributed.

**Update 2026-12-16 (after Phase 6):** the latest corpus release is **OpenITI 2025.1.9**, announced by KITAB on 2026-02-12 (kitab-project.org/OpenITI-Release-version-2025-1-9). It has 13,320 Arabic text files and is published on Zenodo (record 17767721). Each file's edition and annotation status is only in the corpus metadata, which is in the `OpenITI/RELEASE` GitHub repository and the KITAB metadata application. Neither is reachable from the build machine: attaching the repository was refused, and the metadata server is not on the allowed list. **No file names are guessed here.**

**Update (same day): metadata read.** The owner allowed read access to `OpenITI/RELEASE`. Only the metadata was read: `metadata/OpenITI_metadata_2025-1-9.tsv` and each version's `.yml` file, at commit `cfc4157a3cf2054c0888f133970a4eaa3e22e58c` (2026-02-09). **No Hadith text was downloaded or added to this repository.**

"Primary" (`pri`) is the version OpenITI itself chose as the best for each book. "Annotated" means a person checked the file against a printed copy (status `completed` or `mARkdown`).

| Book | Version URI | Printed edition (from metadata) | OpenITI status | Annotated? | Words | Annotator's notes |
|---|---|---|---|---|---|---|
| Sahih al-Bukhari | `0256Bukhari.Sahih.JK000110-ara1` | ed. Mustafa Dib al-Bugha, Dar Ibn Kathir / al-Yamama, Beirut 1407/1987 (OCLC 54146380) | **pri** | Yes (2020-05-15) | 609,626 | Collated against a later reprint, so page and heading numbers differ. Some sentences after chapter titles are inconsistently part of the title. Footnotes and indexes were removed (2023). |
| Sahih al-Bukhari | `0256Bukhari.Sahih.Shamela0001681-ara1` | ed. Muhammad Zuhayr al-Nasir, Dar Tawq al-Najat (photo of the Sultaniyya, with Muhammad Fuad Abd al-Baqi's numbering) | sec | No | 611,147 | — |
| Sahih al-Bukhari | `0256Bukhari.Sahih.Shia001715Vols-ara1` | 1401/1981 (no other details) | sec | No | 594,004 | — |
| Sahih Muslim | `0261Muslim.Sahih.Shamela0001727-ara1` | OCLC 1158880746 | **pri** | Yes (2021-10-26) | 505,827 | The text generally matches the print. The pagination has repeats, and "the annotation system is off because of the numbering of the hadiths themselves". Some headings were added by typists (marked `*`). Footnotes were removed (2023). |
| Sahih Muslim | `0261Muslim.Sahih.JK000109-ara1` | ed. Muhammad Fuad Abd al-Baqi, Dar Ihya al-Turath al-Arabi, Beirut | sec | No | 513,017 | — |
| Sahih Muslim | `0261Muslim.Sahih.ShamAY0033938-ara2` | photo of the Istanbul print of 1334 AH, Dar al-Jil, Beirut | sec | No | 510,969 | — |
| Sahih Muslim | `0261Muslim.Sahih.Shia001723Vols-ara3` | (none) | sec | No | 485,998 | — |
| al-Nawawi's Forty | `0676Nawawi.ArbacunaNawawiyya.Shamela0012836-ara1` | Dar al-Minhaj, Beirut | **pri** | Yes (2020-06-04) | 3,464 | Based on three manuscripts. **Missing parts:** the opening paragraph that names the author, and the conclusion. The topic phrase before each hadith is missing. |
| al-Nawawi's Forty | `0676Nawawi.ArbacunaNawawiyya.Sham19Y0147927-ara2` | ed. al-Sharbini b. Fayiq al-Sharbini | sec | No | 6,473 | — |

**What this means for SANAD (not a decision; the owner decides):**
- All three books exist in OpenITI with an annotated primary version, under the corpus licence CC BY-NC-SA 4.0. None is marked as uncorrected OCR.
- **Numbering is the main risk.** OpenITI does not give a reliable hadith number for these files. The Muslim annotator says so directly, and the Bukhari primary version is the al-Bugha edition, whose numbering differs from other editions. SANAD must never invent numbers. So before any import, the hadith numbers must be shown to come from the printed edition's own text, or the app must show "number not given".
- **Nawawi's Forty (primary version) is incomplete**, as its annotator notes: the opening and conclusion are missing. Any use must say so.
- Gradings: these files contain only the books themselves. Footnotes, where editors' gradings usually are, were removed, so no grading may be shown from them.
- The release file names, the commit and the metadata row are recorded above, so the exact source can be cited.

**Owner decision (2026-12-16): use the OpenITI primary versions** — `0256Bukhari.Sahih.JK000110-ara1`, `0261Muslim.Sahih.Shamela0001727-ara1` and `0676Nawawi.ArbacunaNawawiyya.Shamela0012836-ara1`.

**Structure check of the chosen files (counts only).** The files were read in a working folder outside the project. No text was copied into the app or this repository.

| File | Paragraphs | Headings | Hadith markers | Numbers from the edition | Can records be split without guessing? |
|---|---|---|---|---|---|
| Bukhari (primary) | 8,226 | 4,059 (100 books, 3,596 chapters, 363 sub-chapters) | none | **none.** No paragraph starts with a number; only 414 paragraphs start with a transmission formula. | **No.** The hadith boundaries and the al-Bugha numbers are not in the file. |
| Muslim (primary) | 7,762 | 1,445 (56 books, 1,389 chapters) | none | **Partly.** 400 paragraph starts carry a number (up to 2920), and 7,605 inline "N -" numbers restart inside each book. The annotator also notes that the numbering is off. | **Not yet.** It needs a careful study of the two numbering systems. |
| Nawawi's Forty (primary) | 218 | 44, of which 42 contain «الحديث» | none | none in the paragraphs; each hadith has its own heading | **Probably yes, by heading.** A person must still check it against the printed book. The opening and conclusion are missing. |

For comparison, the secondary Bukhari version (Tawq al-Najat, `Shamela0001681`) is no better: only 9 of 15,117 paragraphs start with a number.

**Consequence:** SANAD must not invent hadith numbers or boundaries (owner decisions 4 and 14). So:
1. **Nawawi's Forty** is the only file that could become a first trial dataset. That needs the Zenodo licence check, a proofread against the printed book, and the owner's dataset key.
2. **Bukhari and Muslim cannot be imported from OpenITI as numbered records** without a source for the numbers. Options for the owner: (a) wait for Track A (Sunnah.com, which has consistent numbering); (b) import them as books and chapters with **no hadith number** and the text split only by paragraph, which the app would label honestly; (c) find another licensed numbered edition.

**Converter ready (2026-12-16):** `convert-openiti` (`DATA_IMPORT_GUIDE.md` §7) with the settings file `tools/dataset-builder/sources/openiti-nawawi40.json`. A dry run outside the project gave 42 records numbered from the headings and identical to the source, and the build passed. **Nothing was imported into the app.**

Still to verify **per file**, before any import:
| Check | Status |
|---|---|
| Identify the exact OpenITI text URIs (author / book / version) for Bukhari, Muslim and Nawawi 40 | ✅ Done 2026-12-16 from the 2025.1.9 metadata (table above). The owner chooses which version per book. |
| Confirm each file's release version, and that the release record (Zenodo) carries CC BY-NC-SA 4.0 | ⏳ zenodo.org blocks automated access from the build machine. The owner checks it in a browser. |
| Record each file's source edition (e.g. which Shamela edition / printed edition) and annotation status | ✅ From the metadata (table above). Some secondary versions give no edition. |
| Confirm the numbering scheme and record count against the printed edition | ⏳ |
| Proofread a random sample against the printed edition | ⏳ Needs a qualified reviewer, or the owner with the printed book |
| Attribution wording for the app's "About this data" screen | ✅ 2026-12-16. Creators (Romanov, Seydi; KITAB project), the licence name with its link, the source link, and a note of the changes made are in the dataset's own fields (`tools/dataset-builder/sources/openiti-nawawi40.json`). The record screen and the library show them, and Share and Copy now add a source-and-licence line. |
