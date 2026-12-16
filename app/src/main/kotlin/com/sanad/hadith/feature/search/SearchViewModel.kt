package com.sanad.hadith.feature.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sanad.hadith.domain.model.Chapter
import com.sanad.hadith.domain.model.HadithCollection
import com.sanad.hadith.domain.model.SearchHit
import com.sanad.hadith.domain.model.SearchMode
import com.sanad.hadith.domain.model.SearchQuery
import com.sanad.hadith.domain.repository.LibraryRepository
import com.sanad.hadith.domain.repository.SearchRepository
import com.sanad.hadith.domain.model.SearchHistoryEntry
import com.sanad.hadith.domain.repository.PreferencesRepository
import com.sanad.hadith.domain.repository.UserDataRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SearchViewModel(
    private val search: SearchRepository,
    private val library: LibraryRepository,
    private val user: UserDataRepository,
    private val preferences: PreferencesRepository,
) : ViewModel() {
    /** Recent searches (local only). Recorded only while the setting is on. */
    val history: StateFlow<List<SearchHistoryEntry>> =
        user.searchHistory().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var query by mutableStateOf(""); private set
    var mode by mutableStateOf(SearchMode.ALL_WORDS); private set
    var collectionId by mutableStateOf<String?>(null); private set
    var chapter by mutableStateOf<Chapter?>(null); private set
    var collections by mutableStateOf<List<HadithCollection>>(emptyList()); private set
    /** Chapters of the selected collection, depth-first (parents before children). */
    var chapterOutline by mutableStateOf<List<Chapter>>(emptyList()); private set

    var hits by mutableStateOf<List<SearchHit>>(emptyList()); private set
    var total by mutableIntStateOf(0); private set
    var nextOffset by mutableStateOf<Int?>(null); private set
    var loading by mutableStateOf(false); private set
    /** True once a search has completed for the current input (so "no results" can be shown). */
    var searched by mutableStateOf(false); private set

    private var job: Job? = null

    init { viewModelScope.launch { collections = library.collections() } }

    fun onQueryChange(value: String) { query = value; schedule(DEBOUNCE_MS) }
    fun onModeChange(value: SearchMode) { mode = value; schedule(0) }
    fun submit() { schedule(0); remember() }

    /** Re-runs a search from the history. */
    fun useHistory(entry: SearchHistoryEntry) { query = entry.text; mode = entry.mode; schedule(0) }

    fun clearHistory() = viewModelScope.launch { user.clearSearchHistory() }

    /** Called when the user submits the search or opens one of its results. */
    fun remember() {
        val text = query
        if (text.isBlank()) return
        viewModelScope.launch { if (preferences.searchHistoryEnabled.first()) user.addSearch(text, mode) }
    }

    fun onCollectionChange(id: String?) {
        collectionId = id
        chapter = null
        chapterOutline = emptyList()
        if (id != null) viewModelScope.launch { chapterOutline = outline(id, null) }
        schedule(0)
    }

    fun onChapterChange(value: Chapter?) { chapter = value; schedule(0) }

    fun loadMore() {
        val offset = nextOffset ?: return
        if (loading) return
        viewModelScope.launch {
            loading = true
            val page = search.search(currentQuery(), offset, PAGE_SIZE)
            hits = hits + page.hits
            nextOffset = page.nextOffset
            loading = false
        }
    }

    private fun currentQuery() = SearchQuery(query, mode, collectionId, chapter?.id)

    private fun schedule(delayMs: Long) {
        job?.cancel()
        searched = false
        if (query.isBlank()) { hits = emptyList(); total = 0; nextOffset = null; return }
        job = viewModelScope.launch {
            delay(delayMs)
            loading = true
            val page = search.search(currentQuery(), 0, PAGE_SIZE)
            hits = page.hits
            total = page.total
            nextOffset = page.nextOffset
            loading = false
            searched = true
        }
    }

    private suspend fun outline(collectionId: String, parent: Long?): List<Chapter> =
        library.chapters(collectionId, parent).flatMap { c -> listOf(c) + if (c.childCount > 0) outline(collectionId, c.id) else emptyList() }

    companion object {
        const val PAGE_SIZE = 30
        const val DEBOUNCE_MS = 350L
    }
}
