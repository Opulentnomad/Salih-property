package com.sanad.hadith.domain.model

/*
 * Read-only library models. All values come from the installed, validated dataset.
 * Nothing here is ever generated, inferred or filled in by the app: a missing value stays null
 * and the screen says it is unavailable.
 */

data class HadithCollection(
    val id: String,
    val nameAr: String,
    val nameEn: String?,
    val author: String,
    val description: String?,
    val hadithCount: Int,
)

data class Chapter(
    val id: Long,
    val collectionId: String,
    val parentId: Long?,
    val level: Int,
    val sourceNumber: String?,
    val nameAr: String,
    val childCount: Int,
    val hadithCount: Int,
)

data class HadithSummary(
    /** Stable key "<collection>:<number>". */
    val key: String,
    val collectionId: String,
    val collectionName: String,
    val number: String,
    val sortIndex: Int,
    val text: String,
)

data class SourceReference(
    val volume: String?,
    val page: String?,
    val number: String?,
    val edition: String?,
    val numberingScheme: String?,
    val sourceIdentifier: String,
)

data class NarratorLink(val nameAr: String, val role: String, val position: Int)

/** A grading exactly as attributed in the dataset: never merged, summarised or computed. */
data class AttributedGrading(
    val scholarName: String,
    val gradingText: String,
    val gradingReference: String,
    val dateOrEdition: String?,
)

/** "About this record": where the record came from. */
data class Provenance(
    val datasetId: String,
    val datasetVersion: String,
    val sourceName: String,
    val sourceReference: String,
    val license: String,
    val licenseEvidence: String,
    val textSha256: String,
    val importDate: Long,
)

data class HadithDetail(
    val summary: HadithSummary,
    /** Present only when the source itself separates them. */
    val isnadText: String?,
    val matnText: String?,
    val chapterPath: List<Chapter>,
    val canonicalReference: String,
    val references: List<SourceReference>,
    val narrators: List<NarratorLink>,
    val gradings: List<AttributedGrading>,
    val provenance: Provenance,
)

/** How the words of a search are matched (Phase 2: lexical only, no ranking, no semantics). */
enum class SearchMode {
    /** The exact phrase: these words, in this order, next to each other. */
    EXACT_PHRASE,

    /** Every word must appear; each word may be the beginning of a longer word. */
    ALL_WORDS_PREFIX,
}

data class SearchQuery(
    val text: String,
    val mode: SearchMode,
    val collectionId: String? = null,
    /** Includes the chapter and all of its sub-chapters. */
    val chapterId: Long? = null,
)

/** A highlighted span [start, end) inside [SearchHit.snippet]. */
data class Highlight(val start: Int, val end: Int)

data class SearchHit(val hadith: HadithSummary, val snippet: String, val highlights: List<Highlight>)

data class SearchPage(val hits: List<SearchHit>, val total: Int, val nextOffset: Int?)
