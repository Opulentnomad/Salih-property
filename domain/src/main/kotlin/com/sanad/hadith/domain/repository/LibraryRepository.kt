package com.sanad.hadith.domain.repository

import com.sanad.hadith.domain.model.Chapter
import com.sanad.hadith.domain.model.HadithCollection
import com.sanad.hadith.domain.model.HadithDetail
import com.sanad.hadith.domain.model.HadithSummary
import com.sanad.hadith.domain.model.SearchPage
import com.sanad.hadith.domain.model.SearchQuery

/** Read-only browsing of the installed dataset. */
interface LibraryRepository {
    suspend fun collections(): List<HadithCollection>
    suspend fun collection(id: String): HadithCollection?
    suspend fun chapter(id: Long): Chapter?

    /** Chapters directly under [parentId] (or the top level of the collection when null). */
    suspend fun chapters(collectionId: String, parentId: Long?): List<Chapter>

    /**
     * One page of records, ordered as in the source. With [chapterId] only records placed
     * directly in that chapter; otherwise the whole collection. Pass the last [HadithSummary.sortIndex]
     * seen as [afterSortIndex] to get the next page.
     */
    suspend fun hadiths(collectionId: String, chapterId: Long?, afterSortIndex: Int, limit: Int): List<HadithSummary>

    suspend fun hadith(key: String): HadithDetail?

    /** The installed records among [keys]. A key that is not installed is simply absent from the map. */
    suspend fun summaries(keys: Collection<String>): Map<String, HadithSummary>

    /** A record chosen deterministically from the day number, or null when nothing is installed. */
    suspend fun hadithForDay(epochDay: Long): HadithSummary?
}

/** Lexical search over the installed dataset (works fully offline). Ranking: docs/SEARCH_DESIGN.md. */
interface SearchRepository {
    suspend fun search(query: SearchQuery, offset: Int, limit: Int): SearchPage
}
