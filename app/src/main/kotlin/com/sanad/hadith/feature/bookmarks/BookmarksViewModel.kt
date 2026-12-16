package com.sanad.hadith.feature.bookmarks

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sanad.hadith.domain.model.BookmarkGroup
import com.sanad.hadith.domain.model.NoteEntry
import com.sanad.hadith.domain.model.RecentRecord
import com.sanad.hadith.domain.model.SavedRecord
import com.sanad.hadith.domain.repository.UserDataRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class BookmarksTab { SAVED, NOTES, RECENTS }

@OptIn(ExperimentalCoroutinesApi::class)
class BookmarksViewModel(private val user: UserDataRepository) : ViewModel() {
    var tab by mutableStateOf(BookmarksTab.SAVED)

    private val filter = MutableStateFlow<Long?>(null)
    val groupFilter: StateFlow<Long?> = filter

    val groups: StateFlow<List<BookmarkGroup>> = user.groups().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** null while loading. */
    val saved: StateFlow<List<SavedRecord>?> =
        filter.flatMapLatest { user.saved(it) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val notes: StateFlow<List<NoteEntry>?> = user.notes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val recents: StateFlow<List<RecentRecord>?> = user.recents().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setFilter(groupId: Long?) { filter.value = groupId }
    fun unsave(key: String) = viewModelScope.launch { user.unsave(key) }
    fun createGroup(name: String) = viewModelScope.launch { if (name.isNotBlank()) user.createGroup(name) }
    fun renameGroup(id: Long, name: String) = viewModelScope.launch { if (name.isNotBlank()) user.renameGroup(id, name) }
    fun deleteGroup(id: Long) = viewModelScope.launch {
        if (filter.value == id) filter.value = null
        user.deleteGroup(id)
    }
    fun clearRecents() = viewModelScope.launch { user.clearRecents() }
}
