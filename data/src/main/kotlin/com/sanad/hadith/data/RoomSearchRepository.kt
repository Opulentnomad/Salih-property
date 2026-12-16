package com.sanad.hadith.data

import com.sanad.hadith.core.arabic.ArabicNormalizer
import com.sanad.hadith.core.arabic.FtsQuery
import com.sanad.hadith.core.arabic.MatchHighlighter
import com.sanad.hadith.core.arabic.MatchMode
import com.sanad.hadith.core.database.content.ContentDao
import com.sanad.hadith.core.database.content.RecordScope
import com.sanad.hadith.domain.model.Highlight
import com.sanad.hadith.domain.model.MatchKind
import com.sanad.hadith.domain.model.SearchHit
import com.sanad.hadith.domain.model.SearchMode
import com.sanad.hadith.domain.model.SearchPage
import com.sanad.hadith.domain.model.SearchQuery
import com.sanad.hadith.domain.repository.SearchRepository

/**
 * Lexical search with transparent, rule-based ranking (docs/SEARCH_DESIGN.md):
 *
 *  1. EXACT_PHRASE — the words next to each other, in order;
 *  2. ALL_WORDS    — every word as a whole word, anywhere in the record;
 *  3. APPROXIMATE  — every word in a spelling form (with/without ال, attached prefixes, longer word).
 *
 * A record appears once, in the best group it qualifies for; inside a group the source order is kept.
 * There are no numeric scores, no semantic matching and no synonyms (none has been reviewed).
 * Filters: one collection, or one chapter with all of its sub-chapters.
 */
class RoomSearchRepository(private val provider: ContentDaoProvider) : SearchRepository {

    private class Ranked(val ids: List<Long>, val kinds: Map<Long, MatchKind>)

    private data class CacheKey(val dao: ContentDao, val query: SearchQuery)

    @Volatile private var sourceOrder: Pair<ContentDao, List<RecordScope>>? = null
    @Volatile private var last: Pair<CacheKey, Ranked>? = null

    override suspend fun search(query: SearchQuery, offset: Int, limit: Int): SearchPage {
        val tokens = ArabicNormalizer.tokens(query.text).take(MAX_QUERY_WORDS)
        if (tokens.isEmpty()) return SearchPage(emptyList(), 0, null)
        val dao = provider.dao()
        val key = CacheKey(dao, query)
        val ranked = last?.takeIf { it.first == key }?.second ?: rank(dao, query, tokens).also { last = key to it }

        val pageIds = ranked.ids.drop(offset).take(limit)
        val rows = if (pageIds.isEmpty()) emptyMap() else dao.recordsByIds(pageIds).associateBy { it.id }
        val hits = pageIds.mapNotNull { id ->
            val r = rows[id] ?: return@mapNotNull null
            val kind = ranked.kinds.getValue(id)
            val ranges = MatchHighlighter.ranges(r.row.canonicalText, query.text, kind.toMatchMode())
            val (snippet, shifted) = MatchHighlighter.snippet(r.row.canonicalText, ranges)
            SearchHit(r.row.toModel(), snippet, shifted.map { Highlight(it.start, it.end) }, kind)
        }
        val next = (offset + pageIds.size).takeIf { pageIds.size == limit && it < ranked.ids.size }
        return SearchPage(hits, ranked.ids.size, next)
    }

    private suspend fun rank(dao: ContentDao, query: SearchQuery, tokens: List<String>): Ranked {
        val scope = scope(dao, query) ?: return Ranked(emptyList(), emptyMap())
        val exact = dao.matchDocids(FtsQuery.phrase(tokens)).toHashSet()
        val groups = mutableListOf<Pair<MatchKind, Set<Long>>>(MatchKind.EXACT_PHRASE to exact)
        if (query.mode == SearchMode.ALL_WORDS) {
            val all = if (tokens.size == 1) exact else dao.matchDocids(tokens.joinToString(" ") { FtsQuery.word(it) }).toHashSet()
            groups.add(MatchKind.ALL_WORDS to all)
            var approx: MutableSet<Long>? = null
            for (t in tokens.distinct()) {
                val ids = dao.matchDocids(FtsQuery.anyForm(t))
                approx = approx?.apply { retainAll(ids.toHashSet()) } ?: ids.toHashSet()
                if (approx.isEmpty()) break
            }
            groups.add(MatchKind.APPROXIMATE to (approx ?: emptySet()))
        }
        val ids = ArrayList<Long>()
        val kinds = HashMap<Long, MatchKind>()
        for ((kind, set) in groups) {
            if (set.isEmpty()) continue
            for (id in scope) if (id in set && id !in kinds) { kinds[id] = kind; ids += id }
        }
        return Ranked(ids, kinds)
    }

    /** Record ids allowed by the filters, in source order; null when the chapter does not exist. */
    private suspend fun scope(dao: ContentDao, query: SearchQuery): List<Long>? {
        val all = sourceOrder?.takeIf { it.first == dao }?.second
            ?: dao.recordsInSourceOrder().also { sourceOrder = dao to it }
        val chapterId = query.chapterId
        return when {
            chapterId != null -> {
                val root = dao.chapter(chapterId) ?: return null
                val ids = subtree(dao.chapterTree(root.chapter.collectionId).map { it.id to it.parentId }, root.chapter.id).toHashSet()
                all.filter { s -> s.chapterId?.let { it in ids } == true }.map { it.id }
            }
            query.collectionId != null -> all.filter { it.collectionId == query.collectionId }.map { it.id }
            else -> all.map { it.id }
        }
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

    private fun MatchKind.toMatchMode() = when (this) {
        MatchKind.EXACT_PHRASE -> MatchMode.EXACT_PHRASE
        MatchKind.ALL_WORDS -> MatchMode.ALL_WORDS
        MatchKind.APPROXIMATE -> MatchMode.APPROXIMATE
    }

    companion object {
        /** Longer queries are searched on their first 20 words. */
        const val MAX_QUERY_WORDS = 20
    }
}
