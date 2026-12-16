package com.sanad.hadith.data

import com.sanad.hadith.core.arabic.FtsQuery
import com.sanad.hadith.core.arabic.MatchHighlighter
import com.sanad.hadith.core.arabic.MatchMode
import com.sanad.hadith.domain.model.Highlight
import com.sanad.hadith.domain.model.SearchHit
import com.sanad.hadith.domain.model.SearchMode
import com.sanad.hadith.domain.model.SearchPage
import com.sanad.hadith.domain.model.SearchQuery
import com.sanad.hadith.domain.repository.SearchRepository

/**
 * Lexical search (Phase 2): exact phrase or all-words-prefix over the normalized FTS4 index,
 * optionally limited to one collection or one chapter (with its sub-chapters).
 * Results are listed in source order. No ranking, no semantic matching, no scores.
 */
class RoomSearchRepository(private val provider: ContentDaoProvider) : SearchRepository {

    override suspend fun search(query: SearchQuery, offset: Int, limit: Int): SearchPage {
        val mode = when (query.mode) {
            SearchMode.EXACT_PHRASE -> MatchMode.EXACT_PHRASE
            SearchMode.ALL_WORDS_PREFIX -> MatchMode.ALL_WORDS_PREFIX
        }
        val match = FtsQuery.build(query.text, mode) ?: return SearchPage(emptyList(), 0, null)
        val dao = provider.dao()
        val chapterId = query.chapterId
        val (rows, total) = if (chapterId != null) {
            val root = dao.chapter(chapterId) ?: return SearchPage(emptyList(), 0, null)
            val ids = subtree(dao.chapterTree(root.chapter.collectionId).map { it.id to it.parentId }, root.chapter.id)
            dao.searchInChapters(match, ids, limit, offset) to dao.searchInChaptersCount(match, ids)
        } else {
            dao.search(match, query.collectionId, limit, offset) to dao.searchCount(match, query.collectionId)
        }
        val hits = rows.map { row ->
            val ranges = MatchHighlighter.ranges(row.canonicalText, query.text, mode)
            val (snippet, shifted) = MatchHighlighter.snippet(row.canonicalText, ranges)
            SearchHit(row.toModel(), snippet, shifted.map { Highlight(it.start, it.end) })
        }
        val next = (offset + rows.size).takeIf { rows.size == limit && it < total }
        return SearchPage(hits, total, next)
    }

    /** [root] and every chapter below it. */
    internal fun subtree(links: List<Pair<Long, Long?>>, root: Long): List<Long> {
        val children = links.groupBy({ it.second }, { it.first })
        val out = mutableListOf<Long>()
        val stack = ArrayDeque(listOf(root))
        while (stack.isNotEmpty()) {
            val id = stack.removeLast()
            if (id in out) continue
            out += id
            children[id]?.let(stack::addAll)
        }
        return out
    }
}
