# SANAD — Verification Rules (Phase 3)

Verification compares a submitted text with the records **installed on the device** and
reports how the text relates to them. It is a *textual* comparison. It is never a ruling on
whether a Hadith is authentic.

## 1. Non-negotiable rules

- Exactly **one** of four categories is returned for every check (spec §8.E).
- The app never shows an automatic verdict such as *Fabricated*, *Definitely authentic* or
  *Definitely weak*. Gradings appear only as stored in the dataset, **with their attribution**
  (scholar, reference, edition). When none is stored, the screen says so. Nothing is inferred.
- No percentage, score or "confidence" is shown. Match explanations use **word counts** only.
  A similarity measure is never presented as an authenticity score.
- "No result" never proves that a text is fabricated or unauthentic.
- Every supporting record is a row of the installed database (`hadith.key`). This is tested.

## 2. The four categories — specification wording (verbatim) and the Arabic UI text

| # | Category | Specification wording (English, verbatim) | Arabic UI text |
|---|---|---|---|
| 1 | Strong textual match | The input closely matches a known Hadith record. | النص المُدخل يطابق إلى حدٍّ كبير سجلَّ حديثٍ معروفاً. |
| 2 | Partial textual match | The input matches part of a known Hadith. | النص المُدخل يطابق جزءاً من حديثٍ معروف. |
| 3 | Semantic similarity without exact textual match | This result is a semantic similarity, not confirmation that the submitted wording is an authentic Hadith. | هذه النتيجة تشابهٌ في المعنى، وليست تأكيداً أن الصيغة المُدخلة حديثٌ ثابت. |
| 4 | No result found | No matching Hadith was found in the currently installed database. | لم يُعثر على حديثٍ مطابق في قاعدة البيانات المثبتة حالياً. |

For category 4 the screen always adds the specified limitation:

> This does not prove that the text is fabricated or unauthentic. The database may not contain the relevant source or narration.
>
> وهذا لا يُثبت أن النص مختلَق أو غير ثابت؛ فقد لا تحتوي قاعدة البيانات على المصدر أو الرواية ذات الصلة.

The Arabic UI uses «مختلَق» to translate *fabricated*, so that the verdict term «موضوع» never
appears in any app string (see §6).

**Category 3 is inactive.** There is no reviewed, documented local embedding dataset (owner
decision 12), so the classifier never produces it. The screen lists it as «غير مفعّل».

## 3. Classification thresholds (provisional)

Words are compared after Arabic normalization (`core/arabic`, normalizer v2) and must be
**equal**. Unlike search, verification uses no prefix tolerance and no synonyms.

| Value | Meaning |
|---|---|
| `inputWords` | words of the submitted text (at most 200; longer inputs are cut and the screen says so) |
| `recordWords` | words of the compared record text, or of its matn when the source separates it |
| `matchedInOrder` | input words found in the record in the same order (longest common subsequence) |
| `longestRun` | longest run of consecutive input words found consecutively in the record |

- **Strong:** `matchedInOrder ≥ 90 % of inputWords` **and** `matchedInOrder ≥ 80 % of recordWords`.
- **Partial:** `longestRun ≥ 5` **and** `matchedInOrder ≥ 60 % of inputWords`.
- **Semantic:** never produced in this version.
- **Otherwise:** no result. A text of fewer than five words can only be strong, which needs a
  very short record. Otherwise it is "no result", and the screen explains that it is too short.

The thresholds are integer comparisons, so the boundaries are exact. They are **engineering
values, not scholarly rules**. They must be reviewed against a documented query set before
release. Boundary tests: `domain/src/test/.../VerificationClassifierTest.kt`.

## 4. Candidate retrieval

1. Count how many records contain each distinct input word (FTS index, whole words).
2. Take the 6 **rarest** words that occur at all, and collect the records that contain them.
3. Compare in full the 40 records that contain the most of those rare words.
4. Compare each candidate with its whole text and, when the source separates it, its matn.
   Keep the better comparison.
5. The best category wins. Up to 10 records of that category are shown, best first (more words
   in order, then longer run, then shorter record).

## 5. What the result screen shows (verification transparency)

- The category (number + name) and its specified sentence. For "no result", the limitation too.
- For each supporting record:
  - the collection and number;
  - **the matching passage**, highlighted;
  - which part was compared (full text or matn);
  - **the original record** (expandable);
  - **why it matched**, as word counts;
  - the **canonical reference** and source references;
  - **the available grading** as attributed, or «لا تتضمن مجموعة البيانات المثبتة حكماً منسوباً لهذا السجل»;
  - a button that opens the full record.
- «ما الذي جرى فحصه» (what was checked):
  - every installed collection that was searched;
  - the match type;
  - the supporting record(s);
  - whether a scholarly grading exists;
  - the limitations: installed data only, semantic comparison off, no percentages, plus input
    truncated or too short when relevant.

## 6. Automated guards

- `VerificationClassifierTest`: every category boundary, the four categories ranked, the exact
  English wording, and an exhaustive grid proving category 3 is never produced.
- `VerificationRepositoryTest`:
  - strong, partial, no-result, reordered, short and truncated inputs;
  - matn comparison;
  - every supporting record re-read from the installed database by key.
- `VerificationUiTest`: the screen shows the evidence, the transparency card and the exact
  «no result» wording.
- `VerdictWordsTest`:
  - no app string contains a verdict word (موضوع، ضعيف، صحيح قطعاً، مكذوب، حديث صحيح/ضعيف/موضوع,
    *fabricated*, *definitely …*), checked after normalization;
  - no `verify_*` string contains a percent sign;
  - this document contains the verbatim specification wording.

## 7. Known limits

- Only installed records are compared. Today **no real dataset is installed**: licensing is not
  yet cleared, so verification has been exercised only on the neutral, non-religious test fixture.
- Narrations with different wording will not be found (semantic comparison is off).
- The thresholds have not been tuned on a reviewed query set. Quality metrics: **not measured**.
