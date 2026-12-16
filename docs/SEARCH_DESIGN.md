# SANAD — Search Design (Phase 3)

Search runs fully offline over the installed dataset, through a SQLite FTS4 index of normalized
text. It is **lexical** only: semantic search stays off until a reviewed, documented local
embedding dataset exists (spec §8.D Layer 3, owner decision 12). The screen says so.

## 1. Normalization (normalizer v2, `core/arabic/ArabicNormalizer.kt`)

Used only for the index and for comparison. Displayed text is never changed.

1. Removed:
   - diacritics, Quranic marks and tatweel;
   - **(v2)** invisible format characters: zero-width characters, direction marks, Arabic letter
     mark, soft hyphen and BOM. They no longer split words.
2. Unified:
   - أ إ آ ٱ ٲ ٳ → ا;
   - ى → ي; ة → ه; ؤ → و; ئ → ي;
   - **(v2)** Persian-keyboard letters: ک → ك; ی ې → ي; ۀ ە → ه.
3. **(v2)** Arabic presentation forms are decomposed (NFKC). For example the ligature ﻻ becomes لا.
4. Arabic and Persian digits become ASCII digits. Latin letters are lower-cased. Everything else
   becomes a single space.

Every output character keeps the index of its source character, so highlights land on the
original, fully vowelled text. The index depends on the normalizer version. The dataset builder
records it in the import report (`normalizer_version`), and every dataset must be rebuilt after a
version change. No real dataset exists yet.

## 2. Modes and ranking (spec §8.D)

| Mode in the UI | What is returned |
|---|---|
| **كل الكلمات** (default) | records containing every word, ranked in three labelled groups |
| **عبارة مطابقة** | only records containing the exact phrase |

Groups, best first. A record appears once, in the best group it qualifies for:

1. **عبارة مطابقة / exact phrase:** the words next to each other, in order.
2. **كل الكلمات / all words:** every word present as a whole word, anywhere.
3. **مطابقة تقريبية / approximate:** every word present in one of its spelling forms:
   - with or without the article ال;
   - with an attached prefix (و ف ب ك ل and combinations such as وال، بال، لل);
   - or as the start of a longer word.

   See `ArabicVariants.forms`.

Inside a group, results keep **source order** (collection order, then position). Each result
card carries a text label with its group, so exact and approximate matches are never confused.
No numeric score, percentage or "relevance" figure is computed or shown.

Ranking factors in the specification, and how each is handled here:

| Factor | Status |
|---|---|
| exact phrase match | group 1 |
| partial text match / lexical relevance | groups 2 and 3 |
| collection preference | the user's collection or chapter filter (sub-chapters included) |
| topic match | not available — the schema has no reviewed topic tags yet |
| semantic similarity | off (no reviewed embeddings) |

## 3. Synonyms

The specification makes synonyms optional. SANAD does not invent them, and no reviewed list
exists, so `ReviewedSynonyms.entries` is empty and expansion is **off** (a test checks this).
A list may be added only with its source and reviewer recorded in this file.

## 4. Safety of queries

User text is reduced to letters and digits before an FTS expression is built. The only
operators the app ever writes are its own phrase quotes, `*` and an upper-case `OR` between the
forms of a *single* word. Each word is queried separately and the sets are intersected, so no
operator-precedence question arises. Inputs such as `OR`, `NEAR`, quotes or parentheses are inert
(tested). Queries use at most 20 words.

## 5. Quality metrics

Search-quality metrics (precision/recall) require a reviewed query set with expected results.
None exists, so search quality is **not measured**. Tests check behaviour (grouping, labels,
filters, paging, highlighting) on the neutral fixture only.
