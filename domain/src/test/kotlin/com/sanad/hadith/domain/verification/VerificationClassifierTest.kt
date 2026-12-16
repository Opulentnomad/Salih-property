package com.sanad.hadith.domain.verification

import com.sanad.hadith.domain.verification.VerificationCategory.NO_RESULT
import com.sanad.hadith.domain.verification.VerificationCategory.PARTIAL_TEXTUAL_MATCH
import com.sanad.hadith.domain.verification.VerificationCategory.SEMANTIC_SIMILARITY
import com.sanad.hadith.domain.verification.VerificationCategory.STRONG_TEXTUAL_MATCH
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Boundary tests for every category (docs/VERIFICATION_RULES.md §3). */
class VerificationClassifierTest {
    private fun c(input: Int, record: Int, inOrder: Int, run: Int) =
        VerificationClassifier.classify(MatchMetrics(input, record, inOrder, run))

    @Test fun strongAtExactBoundaries() {
        // 9/10 = 90 % of input, 8/10 = 80 % of record → strong.
        assertEquals(STRONG_TEXTUAL_MATCH, c(input = 10, record = 10, inOrder = 9, run = 9))
        assertEquals(STRONG_TEXTUAL_MATCH, c(input = 10, record = 11, inOrder = 9, run = 1)) // 9/11 ≥ 80 %
        assertEquals(STRONG_TEXTUAL_MATCH, c(input = 3, record = 3, inOrder = 3, run = 3))   // short record, all words
    }

    @Test fun justBelowStrongInputThresholdFallsToPartialOrNone() {
        // 89/100 input words in order: not strong.
        assertEquals(PARTIAL_TEXTUAL_MATCH, c(input = 100, record = 100, inOrder = 89, run = 20))
        assertEquals(NO_RESULT, c(input = 100, record = 100, inOrder = 89, run = 4))
    }

    @Test fun justBelowStrongRecordCoverageIsPartial() {
        // All 79 input words found, but they cover only 79 % of the record.
        assertEquals(PARTIAL_TEXTUAL_MATCH, c(input = 79, record = 100, inOrder = 79, run = 79))
        assertEquals(STRONG_TEXTUAL_MATCH, c(input = 80, record = 100, inOrder = 80, run = 80))
    }

    @Test fun partialAtExactBoundaries() {
        assertEquals(PARTIAL_TEXTUAL_MATCH, c(input = 10, record = 100, inOrder = 6, run = 5)) // 60 %, run 5
        assertEquals(NO_RESULT, c(input = 10, record = 100, inOrder = 6, run = 4))             // run 4
        assertEquals(NO_RESULT, c(input = 100, record = 500, inOrder = 59, run = 30))          // 59 %
        assertEquals(PARTIAL_TEXTUAL_MATCH, c(input = 100, record = 500, inOrder = 60, run = 30))
    }

    @Test fun shortInputsCannotBePartial() {
        // Four words can never make a run of five: a short phrase found inside a long record is NOT a result.
        assertEquals(NO_RESULT, c(input = 4, record = 50, inOrder = 4, run = 4))
    }

    @Test fun emptyOrNothingMatched() {
        assertEquals(NO_RESULT, c(0, 10, 0, 0))
        assertEquals(NO_RESULT, c(10, 0, 0, 0))
        assertEquals(NO_RESULT, c(10, 10, 0, 0))
    }

    @Test fun semanticIsNeverProduced() {
        for (input in 0..25) for (record in 0..25) for (inOrder in 0..minOf(input, record)) for (run in 0..inOrder) {
            assertNotEquals(SEMANTIC_SIMILARITY, c(input, record, inOrder, run))
        }
    }

    @Test fun categoriesRankStrongFirst() {
        val sorted = VerificationCategory.entries.sortedBy(VerificationClassifier::rank)
        assertEquals(listOf(STRONG_TEXTUAL_MATCH, PARTIAL_TEXTUAL_MATCH, SEMANTIC_SIMILARITY, NO_RESULT), sorted)
    }

    @Test fun specWordingIsVerbatim() {
        assertEquals("No matching Hadith was found in the currently installed database.", VerificationWording.NO_RESULT)
        assertEquals(
            "This does not prove that the text is fabricated or unauthentic. The database may not contain the relevant source or narration.",
            VerificationWording.NO_RESULT_LIMITATION,
        )
        assertEquals(
            "This result is a semantic similarity, not confirmation that the submitted wording is an authentic Hadith.",
            VerificationWording.SEMANTIC,
        )
    }
}
