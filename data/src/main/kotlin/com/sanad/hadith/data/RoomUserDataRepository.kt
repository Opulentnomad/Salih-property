package com.sanad.hadith.data

import com.sanad.hadith.core.database.user.BookmarkEntity
import com.sanad.hadith.core.database.user.BookmarkGroupEntity
import com.sanad.hadith.core.database.user.BookmarkGroupMemberEntity
import com.sanad.hadith.core.database.user.NoteEntity
import com.sanad.hadith.core.database.user.RecentViewEntity
import com.sanad.hadith.core.database.user.SearchHistoryEntity
import com.sanad.hadith.core.database.user.UserDatabase
import com.sanad.hadith.domain.model.BookmarkGroup
import com.sanad.hadith.domain.model.NoteEntry
import com.sanad.hadith.domain.model.RecentRecord
import com.sanad.hadith.domain.model.SavedRecord
import com.sanad.hadith.domain.model.SearchHistoryEntry
import com.sanad.hadith.domain.model.SearchMode
import com.sanad.hadith.domain.model.UserNote
import com.sanad.hadith.domain.repository.LibraryRepository
import com.sanad.hadith.domain.repository.UserDataRepository
import com.sanad.hadith.domain.repository.UserDataRepository.Companion.HISTORY_KEPT
import com.sanad.hadith.domain.repository.UserDataRepository.Companion.MAX_GROUP_NAME_LENGTH
import com.sanad.hadith.domain.repository.UserDataRepository.Companion.MAX_NOTE_LENGTH
import com.sanad.hadith.domain.repository.UserDataRepository.Companion.RECENTS_KEPT
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * User data in user.db. Records are looked up in the installed dataset only to DISPLAY them;
 * a key that is not installed is kept and returned with `record = null` (labelled in the UI).
 */
class RoomUserDataRepository(
    private val db: UserDatabase,
    private val library: LibraryRepository,
    /** Saved items are joined with the active dataset again whenever it changes. */
    private val contentGeneration: Flow<Int> = flowOf(0),
    private val clock: () -> Long = System::currentTimeMillis,
) : UserDataRepository {
    private val dao = db.userDao()

    private fun <T> Flow<T>.withContent(): Flow<T> = combine(contentGeneration) { rows, _ -> rows }

    override fun isSaved(key: String): Flow<Boolean> = dao.observeIsBookmarked(key).distinctUntilChanged()

    override suspend fun save(key: String, label: String) {
        dao.insertBookmark(BookmarkEntity(hadithKey = key, label = label, createdAt = clock()))
    }

    override suspend fun unsave(key: String) = dao.deleteBookmark(key)

    override fun saved(groupId: Long?): Flow<List<SavedRecord>> = dao.observeBookmarks(groupId).withContent().map { rows ->
        val found = library.summaries(rows.map { it.hadithKey })
        rows.map { r ->
            SavedRecord(r.hadithKey, r.label, r.createdAt, parseIds(r.groupIds), found[r.hadithKey])
        }
    }

    override fun groups(): Flow<List<BookmarkGroup>> =
        dao.observeGroups().map { list -> list.map { BookmarkGroup(it.id, it.name, it.sortIndex, it.count) } }

    override suspend fun createGroup(name: String): Long = db.inTransaction {
        dao.insertGroup(BookmarkGroupEntity(name = cleanName(name), createdAt = clock(), sortIndex = dao.nextGroupSortIndex()))
    }

    override suspend fun renameGroup(id: Long, name: String) = dao.renameGroup(id, cleanName(name))

    override suspend fun deleteGroup(id: Long) = dao.deleteGroup(id)

    override suspend fun setGroups(key: String, label: String, groupIds: Set<Long>) = db.inTransaction {
        val bookmark = dao.bookmark(key) ?: run {
            dao.insertBookmark(BookmarkEntity(hadithKey = key, label = label, createdAt = clock()))
            dao.bookmark(key)!!
        }
        dao.clearMemberships(bookmark.id)
        groupIds.forEach { dao.insertMembership(BookmarkGroupMemberEntity(bookmark.id, it)) }
    }

    override suspend fun groupsOf(key: String): Set<Long> {
        val b = dao.bookmark(key) ?: return emptySet()
        return dao.allMemberships().filter { it.bookmarkId == b.id }.map { it.groupId }.toSet()
    }

    override fun note(key: String): Flow<UserNote?> = dao.observeNote(key).map { it?.toModel() }

    override suspend fun setNote(key: String, text: String) = db.inTransaction {
        val clean = text.trim().take(MAX_NOTE_LENGTH)
        val existing = dao.latestNote(key)
        when {
            clean.isEmpty() -> dao.deleteNotes(key)
            existing == null -> { dao.insertNote(NoteEntity(hadithKey = key, noteText = clean, createdAt = clock(), updatedAt = clock())); Unit }
            existing.noteText != clean -> dao.updateNote(existing.id, clean, clock())
        }
    }

    override fun notes(): Flow<List<NoteEntry>> = dao.observeAllNotes().withContent().map { list ->
        val latest = list.distinctBy { it.hadithKey } // newest first, one per record
        val found = library.summaries(latest.map { it.hadithKey })
        latest.map { NoteEntry(it.toModel(), found[it.hadithKey]) }
    }

    override suspend fun recordView(key: String) = db.inTransaction {
        dao.upsertRecentView(RecentViewEntity(key, clock()))
        dao.trimRecentViews(RECENTS_KEPT)
    }

    override fun recents(limit: Int): Flow<List<RecentRecord>> = dao.observeRecentViews(limit).withContent().map { list ->
        val found = library.summaries(list.map { it.hadithKey })
        list.map { RecentRecord(it.hadithKey, it.viewedAt, found[it.hadithKey]) }
    }

    override suspend fun clearRecents() = dao.clearRecentViews()

    override suspend fun addSearch(text: String, mode: SearchMode) {
        val clean = text.trim().take(MAX_SEARCH_LENGTH)
        if (clean.isEmpty()) return
        db.inTransaction {
            dao.deleteSearchText(clean) // keep one entry per text, moved to the top
            dao.insertSearch(SearchHistoryEntity(queryText = clean, createdAt = clock(), mode = mode.name))
            dao.trimSearchHistory(HISTORY_KEPT)
        }
    }

    override fun searchHistory(limit: Int): Flow<List<SearchHistoryEntry>> = dao.observeSearchHistory(limit).map { list ->
        list.map { SearchHistoryEntry(it.queryText, modeOf(it.mode), it.createdAt) }
    }

    override suspend fun clearSearchHistory() = dao.clearSearchHistory()

    private fun cleanName(name: String): String {
        val n = name.trim().take(MAX_GROUP_NAME_LENGTH)
        require(n.isNotEmpty()) { "group name is empty" }
        return n
    }

    private fun NoteEntity.toModel() = UserNote(hadithKey, noteText, createdAt, updatedAt)

    companion object {
        const val MAX_SEARCH_LENGTH = 200

        internal fun parseIds(csv: String?): Set<Long> =
            csv?.split(',')?.mapNotNull { it.trim().toLongOrNull() }?.toSet() ?: emptySet()

        internal fun modeOf(stored: String): SearchMode = SearchMode.entries.firstOrNull { it.name == stored } ?: SearchMode.ALL_WORDS
    }
}
