package com.sanad.hadith.core.database.user

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Foundation DAO. Bookmarks, notes and history features are built on it in Phase 4. */
@Dao
interface UserDao {
    @Insert
    suspend fun insertGroup(group: BookmarkGroupEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBookmark(bookmark: BookmarkEntity): Long

    @Query("SELECT * FROM bookmark ORDER BY created_at DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Query("DELETE FROM bookmark_group WHERE id = :groupId")
    suspend fun deleteGroup(groupId: Long)

    @Insert
    suspend fun insertNote(note: NoteEntity): Long

    @Query("SELECT * FROM note WHERE hadith_key = :hadithKey ORDER BY updated_at DESC")
    fun observeNotes(hadithKey: String): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentView(view: RecentViewEntity)

    @Query("SELECT * FROM recent_view ORDER BY viewed_at DESC LIMIT :limit")
    fun observeRecentViews(limit: Int): Flow<List<RecentViewEntity>>

    @Insert
    suspend fun insertSearch(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    @Query("SELECT COUNT(*) FROM search_history")
    suspend fun searchHistoryCount(): Int
}
