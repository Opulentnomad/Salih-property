package com.sanad.hadith.domain.repository

import com.sanad.hadith.domain.model.BookmarkGroup
import com.sanad.hadith.domain.model.NoteEntry
import com.sanad.hadith.domain.model.RecentRecord
import com.sanad.hadith.domain.model.SavedRecord
import com.sanad.hadith.domain.model.SearchHistoryEntry
import com.sanad.hadith.domain.model.SearchMode
import com.sanad.hadith.domain.model.UserNote
import kotlinx.coroutines.flow.Flow

/** Bookmarks, groups, notes, recently viewed records and search history. Local only. */
interface UserDataRepository {
    fun isSaved(key: String): Flow<Boolean>
    suspend fun save(key: String, label: String)

    /** Removes the bookmark and its group memberships. Notes are kept. */
    suspend fun unsave(key: String)

    /** Saved records, newest first; only those in [groupId] when given. Missing records are included and labelled. */
    fun saved(groupId: Long?): Flow<List<SavedRecord>>

    fun groups(): Flow<List<BookmarkGroup>>
    suspend fun createGroup(name: String): Long
    suspend fun renameGroup(id: Long, name: String)

    /** Deletes the group only; its records stay saved. */
    suspend fun deleteGroup(id: Long)

    /** Sets exactly which groups a saved record belongs to (saving it first if needed). */
    suspend fun setGroups(key: String, label: String, groupIds: Set<Long>)
    suspend fun groupsOf(key: String): Set<Long>

    fun note(key: String): Flow<UserNote?>

    /** Saves the note; blank text deletes it. */
    suspend fun setNote(key: String, text: String)
    fun notes(): Flow<List<NoteEntry>>

    suspend fun recordView(key: String)
    fun recents(limit: Int = RECENTS_SHOWN): Flow<List<RecentRecord>>
    suspend fun clearRecents()

    suspend fun addSearch(text: String, mode: SearchMode)
    fun searchHistory(limit: Int = HISTORY_SHOWN): Flow<List<SearchHistoryEntry>>
    suspend fun clearSearchHistory()

    companion object {
        const val RECENTS_KEPT = 100
        const val RECENTS_SHOWN = 30
        const val HISTORY_KEPT = 50
        const val HISTORY_SHOWN = 10
        const val MAX_NOTE_LENGTH = 10_000
        const val MAX_GROUP_NAME_LENGTH = 60
    }
}

/** Exports and restores all user data as one JSON document (format "sanad-backup/1"). */
interface BackupRepository {
    suspend fun export(): String

    /** Replaces ALL user data with the backup, atomically. Throws [InvalidBackup] and changes nothing if the file is not valid. */
    suspend fun restore(json: String): RestoreSummary

    class InvalidBackup(message: String) : Exception(message)

    data class RestoreSummary(val bookmarks: Int, val groups: Int, val notes: Int, val recents: Int, val searches: Int)
}
