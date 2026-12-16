package com.sanad.hadith.domain.verification

import com.sanad.hadith.domain.model.AttributedGrading
import com.sanad.hadith.domain.model.Highlight
import com.sanad.hadith.domain.model.HadithSummary
import com.sanad.hadith.domain.model.SourceReference

/**
 * The four result categories of spec §8.E. Exactly one is returned for every check.
 * The app never produces a verdict such as "fabricated" or "definitely authentic":
 * a category only describes how the submitted TEXT relates to the INSTALLED records.
 */
enum class VerificationCategory {
    STRONG_TEXTUAL_MATCH,
    PARTIAL_TEXTUAL_MATCH,

    /** Never produced until a reviewed, documented local embedding dataset exists (owner decision 12). */
    SEMANTIC_SIMILARITY,
    NO_RESULT,
}

/** The exact English wording of spec §8.E. The Arabic UI strings translate these texts. */
object VerificationWording {
    const val STRONG = "The input closely matches a known Hadith record."
    const val PARTIAL = "The input matches part of a known Hadith."
    const val SEMANTIC = "This result is a semantic similarity, not confirmation that the submitted wording is an authentic Hadith."
    const val NO_RESULT = "No matching Hadith was found in the currently installed database."
    const val NO_RESULT_LIMITATION = "This does not prove that the text is fabricated or unauthentic. The database may not contain the relevant source or narration."
}

/** Which part of the record the submitted text was compared with. */
enum class ComparedPart {
    /** The whole record text (the source does not separate isnad and matn). */
    FULL_TEXT,

    /** The matn, exactly as the source separates it. */
    MATN,
}

/** Word counts behind a classification. Shown as counts, never as a percentage or a score. */
data class MatchMetrics(
    val inputWords: Int,
    val recordWords: Int,
    /** Input words found in the record in the same order. */
    val matchedInOrder: Int,
    /** Longest run of consecutive input words found consecutively in the record. */
    val longestRun: Int,
)

/** One installed record that supports a result, with everything needed to show the evidence. */
data class MatchEvidence(
    val category: VerificationCategory,
    val hadith: HadithSummary,
    val canonicalReference: String,
    val references: List<SourceReference>,
    /** Gradings exactly as attributed in the dataset; empty means none is recorded. */
    val gradings: List<AttributedGrading>,
    val comparedPart: ComparedPart,
    val metrics: MatchMetrics,
    /** The text that was compared (full text or matn) and the matched words inside it. */
    val comparedText: String,
    val highlights: List<Highlight>,
)

data class VerificationResult(
    val category: VerificationCategory,
    /** Supporting records, best first. Empty for [VerificationCategory.NO_RESULT]. */
    val matches: List<MatchEvidence>,
    /** Names of every installed collection that was searched. */
    val searchedCollections: List<String>,
    /** Words in the submitted text that were compared (after the length limit). */
    val inputWords: Int,
    /** The submitted text was longer than [VerificationClassifier.MAX_INPUT_WORDS]; only the start was compared. */
    val inputTruncated: Boolean,
    /** Too few words for a partial match ([VerificationClassifier.PARTIAL_MIN_RUN]). */
    val inputTooShort: Boolean,
    /** Always false in this version: there is no reviewed semantic index. */
    val semanticSearchAvailable: Boolean = false,
)

/**
 * Pure classification rules (docs/VERIFICATION_RULES.md). Integer arithmetic only, so the
 * boundaries are exact. The thresholds are PROVISIONAL engineering values, not scholarly rules,
 * and must be reviewed against a documented query set before release.
 */
object VerificationClassifier {
    /** Strong: at least 90 % of the input words found in the record in order … */
    const val STRONG_INPUT_IN_ORDER_PERCENT = 90

    /** … and those words cover at least 80 % of the compared record text (or its matn). */
    const val STRONG_RECORD_COVERAGE_PERCENT = 80

    /** Partial: a run of at least 5 consecutive matching words … */
    const val PARTIAL_MIN_RUN = 5

    /** … and at least 60 % of the input words found in order. */
    const val PARTIAL_INPUT_IN_ORDER_PERCENT = 60

    /** Longer inputs are compared on their first 200 words (and the screen says so). */
    const val MAX_INPUT_WORDS = 200

    /** Returns STRONG, PARTIAL or NO_RESULT. Never SEMANTIC_SIMILARITY. */
    fun classify(m: MatchMetrics): VerificationCategory {
        if (m.inputWords <= 0 || m.recordWords <= 0 || m.matchedInOrder <= 0) return VerificationCategory.NO_RESULT
        val inOrder = m.matchedInOrder * 100
        if (inOrder >= STRONG_INPUT_IN_ORDER_PERCENT * m.inputWords &&
            inOrder >= STRONG_RECORD_COVERAGE_PERCENT * m.recordWords
        ) {
            return VerificationCategory.STRONG_TEXTUAL_MATCH
        }
        if (m.longestRun >= PARTIAL_MIN_RUN && inOrder >= PARTIAL_INPUT_IN_ORDER_PERCENT * m.inputWords) {
            return VerificationCategory.PARTIAL_TEXTUAL_MATCH
        }
        return VerificationCategory.NO_RESULT
    }

    /** Lower is better: used to pick the best category among candidates. */
    fun rank(c: VerificationCategory): Int = when (c) {
        VerificationCategory.STRONG_TEXTUAL_MATCH -> 0
        VerificationCategory.PARTIAL_TEXTUAL_MATCH -> 1
        VerificationCategory.SEMANTIC_SIMILARITY -> 2
        VerificationCategory.NO_RESULT -> 3
    }
}

/** Compares a submitted text with the installed records (offline). */
interface VerificationRepository {
    suspend fun verify(text: String): VerificationResult
}
