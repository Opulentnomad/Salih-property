# SANAD — Data Sources & Licenses (Phase 0 Assessment)

> **Bottom line:** As of 2026-12-15, **no Hadith dataset has been confirmed as legally usable and provenance-verified for SANAD.** No Hadith data has been downloaded or added to this repository. This is a **blocking dependency for content** (risk R1). It does not block building the app's infrastructure.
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

Research was done by web search only. The network policy of the build machine blocked direct access to sunnah.com, zenodo.org, and openiti.github.io. **Every "status" below must be re-confirmed by reading the primary license text before import.**

| # | Source | What it offers | License status found | Provenance | Assessment |
|---|---|---|---|---|---|
| S1 | **sunnah.com** (website and API) | Bukhari, Muslim, Nawawi 40 with numbering and some gradings; Arabic + English | Its About page states: *"We do not permit the scraping of our data, nor mass reproduction of entire books or collections on other websites."* The API (key on request) exposes "a portion" of the data. No license for bundling in an offline app was found. | It states the Arabic text comes from al-eman.com and hadith.al-islam.com | ❌ **Not usable without written permission.** Scraping is prohibited. Possible route: email the sunnah.com team requesting permission for offline bundling (path A). |
| S2 | **OpenITI corpus** (KITAB project; releases on Zenodo / GitHub) | Machine-readable premodern Arabic texts, including Hadith collections, with per-text metadata and version and annotation status | **Unconfirmed.** OpenITI releases are commonly described as Creative Commons licensed (possibly a NonCommercial-ShareAlike variant), but the search couldn't confirm the exact license, and the Zenodo record couldn't be opened. | Texts are collected from freely available digital editions (often the Shamela library), and each text file has metadata naming its source | ⚠️ **Promising for provenance, license must be verified.** If it's CC BY-NC-SA: a paid app is not allowed, the database derived from it must be shared alike, and attribution is required. Numbering and tashkeel quality vary per text and need review. |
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

**Recommendation:** pursue **A** (send the permission request now, since it costs nothing) and, in parallel, **verify B** from the actual license text on a machine with access. Choose once the answers are in. Meanwhile, Phases 1–2 build and test the import pipeline using **synthetic, clearly non-religious test fixtures**: Latin placeholder strings such as `"TEST RECORD 001"` used only in unit tests and never shipped. This satisfies the rule against fake religious records, because the fixtures aren't Hadith and can't be mistaken for Hadith.

> Note on test fixtures: because normalization and verification must be tested on real Arabic morphology, some tests need Arabic strings. These will be **neutral, non-religious Arabic sentences** (e.g. "ذهب الطالب إلى المكتبة"), not Hadith text and not invented Hadith. Once a licensed dataset exists, accuracy tests run against the real imported records.

## 6. Fonts and other third-party assets

| Asset | License (expected) | Verify in Phase 1 |
|---|---|---|
| IBM Plex Sans Arabic | SIL OFL 1.1 | Bundle the `OFL.txt` file |
| Noto Naskh Arabic | SIL OFL 1.1 | Bundle the `OFL.txt` file |
| Inter | SIL OFL 1.1 | Bundle the `OFL.txt` file |
| Material Symbols | Apache 2.0 | Include the notice |
| AndroidX / Kotlin libraries | Apache 2.0 | Generate an "Open-source licenses" screen |
