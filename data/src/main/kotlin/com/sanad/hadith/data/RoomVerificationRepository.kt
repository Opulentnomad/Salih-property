package com.sanad.hadith.data

import com.sanad.hadith.core.arabic.ArabicNormalizer
import com.sanad.hadith.core.arabic.FtsQuery
import com.sanad.hadith.core.arabic.TokenAlignment
import com.sanad.hadith.core.database.content.RecordById
import com.sanad.hadith.domain.model.AttributedGrading
import com.sanad.hadith.domain.model.Highlight
import com.sanad.hadith.domain.model.SourceReference
import com.sanad.hadith.domain.verification.ComparedPart
import com.sanad.hadith.domain.verification.MatchEvidence
import com.sanad.hadith.domain.verification.MatchMetrics
import com.sanad.hadith.domain.verification.VerificationCategory
import com.sanad.hadith.domain.verification.VerificationClassifier
import com.sanad.hadith.domain.verification.VerificationRepository
import com.sanad.hadith.domain.verification.VerificationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Text verification against the INSTALLED records only (docs/VERIFICATION_RULES.md).
 *
 * 1. The submitted text is normalized and cut to [VerificationClassifier.MAX_INPUT_WORDS] words.
 * 2. Candidates: the rarest input words are looked up in the FTS index (rarest first); records
 *    containing the most of them are compared in full (at most [MAX_CANDIDATES]).
 * 3. Each candidate is compared word by word with its whole text and, when the source separates
 *    it, with its matn; the classifier ([VerificationClassifier]) decides the category.
 *
 * Every result comes from a row of the installed database. Gradings are shown exactly as
 * attributed in the dataset; when there is none, the result says so. Nothing is inferred.
 */
class RoomVerificationRepository(private val provider: ContentDaoProvider) : VerificationRepository {

    /** Word comparison is CPU work, so it runs off the main thread. */
    override suspend fun verify(text: String): VerificationResult = withContext(Dispatchers.Default) { compare(text) }

    private suspend fun compare(text: String): VerificationResult {
        val dao = provider.dao()
        val searched = dao.collectionsWithCounts().map { it.collection.nameAr }
        val all = ArabicNormalizer.tokens(text)
        val input = all.take(VerificationClassifier.MAX_INPUT_WORDS)
        fun none() = VerificationResult(
            category = VerificationCategory.NO_RESULT,
            matches = emptyList(),
            searchedCollections = searched,
            inputWords = input.size,
            inputTruncated = all.size > input.size,
            inputTooShort = input.size < VerificationClassifier.PARTIAL_MIN_RUN,
        )
        if (input.isEmpty()) return none()

        // Rarest words first: they narrow the candidates fastest.
        val counted = input.distinct().map { it to dao.matchCount(FtsQuery.word(it)) }.filter { it.second > 0 }
        if (counted.isEmpty()) return none()
        val rare = counted.sortedWith(compareBy({ it.second }, { -it.first.length })).take(RARE_WORDS)
        val hits = HashMap<Long, Int>()
        for ((word, _) in rare) for (id in dao.matchDocids(FtsQuery.word(word))) hits.merge(id, 1, Int::plus)
        val candidates = hits.entries.sortedWith(compareBy({ -it.value }, { it.key })).take(MAX_CANDIDATES).map { it.key }

        val evaluated = dao.recordsByIds(candidates).map { evaluate(input, it) }
            .filter { it.category != VerificationCategory.NO_RESULT }
            .sortedWith(
                compareBy<Evaluated>({ VerificationClassifier.rank(it.category) })
                    .thenByDescending { it.metrics.matchedInOrder }
                    .thenByDescending { it.metrics.longestRun }
                    .thenBy { it.metrics.recordWords }
                    .thenBy { it.record.id },
            )
        if (evaluated.isEmpty()) return none()
        val best = evaluated.first().category
        val shown = evaluated.filter { it.category == best }.take(MAX_SHOWN)
        val matches = shown.map { e ->
            val id = e.record.id
            MatchEvidence(
                category = e.category,
                hadith = e.record.row.toModel(),
                canonicalReference = e.record.canonicalReference,
                references = dao.references(id).map {
                    SourceReference(it.volume, it.page, it.hadithNumber, it.edition, it.numberingScheme, it.sourceIdentifier)
                },
                gradings = dao.gradings(id).map { AttributedGrading(it.scholarName, it.gradingText, it.gradingReference, it.dateOrEdition) },
                comparedPart = e.part,
                metrics = e.metrics,
                comparedText = e.text,
                highlights = e.highlights,
            )
        }
        return none().copy(category = best, matches = matches)
    }

    private class Evaluated(
        val record: RecordById,
        val part: ComparedPart,
        val text: String,
        val metrics: MatchMetrics,
        val category: VerificationCategory,
        val highlights: List<Highlight>,
    )

    private fun evaluate(input: List<String>, record: RecordById): Evaluated {
        val parts = buildList {
            add(ComparedPart.FULL_TEXT to record.row.canonicalText)
            record.matnText?.takeIf { it.isNotBlank() }?.let { add(ComparedPart.MATN to it) }
        }
        return parts.map { (part, text) ->
            val tokens = ArabicNormalizer.tokensWithRanges(text)
            val a = TokenAlignment.align(input, tokens.map { it.text })
            val metrics = MatchMetrics(a.inputWords, a.recordWords, a.matchedInOrder, a.longestRun)
            val category = VerificationClassifier.classify(metrics)
            val highlights = if (category == VerificationCategory.NO_RESULT) emptyList()
            else TokenAlignment.ranges(tokens, a.matchedRecordIndices).map { Highlight(it.start, it.end) }
            Evaluated(record, part, text, metrics, category, highlights)
        }.minWith(
            compareBy<Evaluated>({ VerificationClassifier.rank(it.category) })
                .thenByDescending { it.metrics.matchedInOrder * 1000L / it.metrics.recordWords.coerceAtLeast(1) },
        )
    }

    companion object {
        const val RARE_WORDS = 6
        const val MAX_CANDIDATES = 40
        const val MAX_SHOWN = 10
    }
}
