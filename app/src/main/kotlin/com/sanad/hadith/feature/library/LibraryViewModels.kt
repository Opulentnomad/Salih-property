package com.sanad.hadith.feature.library

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sanad.hadith.domain.model.Chapter
import com.sanad.hadith.domain.model.HadithCollection
import com.sanad.hadith.domain.model.HadithDetail
import com.sanad.hadith.domain.model.HadithSummary
import com.sanad.hadith.domain.repository.LibraryRepository
import com.sanad.hadith.domain.model.BookmarkGroup
import com.sanad.hadith.domain.model.UserNote
import com.sanad.hadith.domain.repository.UserDataRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Loads records page by page (keyset paging on the source order). */
class RecordPager(private val load: suspend (afterSortIndex: Int) -> List<HadithSummary>) {
    var items by mutableStateOf<List<HadithSummary>>(emptyList()); private set
    var loading by mutableStateOf(false); private set
    var endReached by mutableStateOf(false); private set

    suspend fun loadMore() {
        if (loading || endReached) return
        loading = true
        try {
            val page = load(items.lastOrNull()?.sortIndex ?: Int.MIN_VALUE)
            items = items + page
            if (page.size < PAGE_SIZE) endReached = true
        } finally {
            loading = false
        }
    }

    companion object { const val PAGE_SIZE = 30 }
}

class CollectionsViewModel(repo: LibraryRepository) : ViewModel() {
    var collections by mutableStateOf<List<HadithCollection>?>(null); private set
    init { viewModelScope.launch { collections = repo.collections() } }
}

class CollectionViewModel(private val repo: LibraryRepository, collectionId: String) : ViewModel() {
    var collection by mutableStateOf<HadithCollection?>(null); private set
    var chapters by mutableStateOf<List<Chapter>?>(null); private set
    init {
        viewModelScope.launch {
            collection = repo.collection(collectionId)
            chapters = repo.chapters(collectionId, null)
        }
    }
}

class ChapterViewModel(private val repo: LibraryRepository, chapterId: Long) : ViewModel() {
    var chapter by mutableStateOf<Chapter?>(null); private set
    var children by mutableStateOf<List<Chapter>>(emptyList()); private set
    val records = RecordPager { after -> repo.hadiths(chapter?.collectionId ?: "", chapterId, after, RecordPager.PAGE_SIZE) }
    init {
        viewModelScope.launch {
            val c = repo.chapter(chapterId)
            chapter = c
            if (c != null) {
                children = repo.chapters(c.collectionId, c.id)
                records.loadMore()
            }
        }
    }
    fun loadMore() { viewModelScope.launch { records.loadMore() } }
}

class RecordListViewModel(repo: LibraryRepository, collectionId: String) : ViewModel() {
    var collection by mutableStateOf<HadithCollection?>(null); private set
    val records = RecordPager { after -> repo.hadiths(collectionId, null, after, RecordPager.PAGE_SIZE) }
    init {
        viewModelScope.launch {
            collection = repo.collection(collectionId)
            records.loadMore()
        }
    }
    fun loadMore() { viewModelScope.launch { records.loadMore() } }
}

sealed interface DetailState {
    data object Loading : DetailState
    data object NotFound : DetailState
    data class Ready(val detail: HadithDetail) : DetailState
}

class HadithDetailViewModel(repo: LibraryRepository, private val user: UserDataRepository, private val key: String) : ViewModel() {
    var state by mutableStateOf<DetailState>(DetailState.Loading); private set

    val saved: StateFlow<Boolean> = user.isSaved(key).stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val note: StateFlow<UserNote?> = user.note(key).stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val groups: StateFlow<List<BookmarkGroup>> = user.groups().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Groups of this record, loaded when the groups dialog opens. */
    var memberOf by mutableStateOf<Set<Long>>(emptySet()); private set

    init {
        viewModelScope.launch {
            state = repo.hadith(key)?.let(DetailState::Ready) ?: DetailState.NotFound
            if (state is DetailState.Ready) user.recordView(key)
        }
    }

    fun toggleSaved(label: String) = viewModelScope.launch { if (saved.value) user.unsave(key) else user.save(key, label) }
    fun loadMemberships() = viewModelScope.launch { memberOf = user.groupsOf(key) }
    fun setGroups(label: String, ids: Set<Long>) = viewModelScope.launch { user.setGroups(key, label, ids); memberOf = ids }
    fun createGroup(name: String, onCreated: (Long) -> Unit) = viewModelScope.launch {
        if (name.isNotBlank()) onCreated(user.createGroup(name))
    }
    fun setNote(text: String) = viewModelScope.launch { user.setNote(key, text) }
}
