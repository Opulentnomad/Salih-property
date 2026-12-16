package com.sanad.hadith.core.database.user

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** User data only. Nothing here reads or writes Hadith content. */
@Dao
interface UserDao {
    // ------------------------------------------------------------------ bookmarks
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBookmark(bookmark: BookmarkEntity): Long

    @Query("SELECT * FROM bookmark WHERE hadith_key = :key")
    suspend fun bookmark(key: String): BookmarkEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM bookmark WHERE hadith_key = :key)")
    fun observeIsBookmarked(key: String): Flow<Boolean>

    /** Deleting a bookmark also removes its group memberships (ON DELETE CASCADE). */
    @Query("DELETE FROM bookmark WHERE hadith_key = :key")
    suspend fun deleteBookmark(key: String)

    @Query(
        """SELECT b.id, b.hadith_key, b.label, b.created_at,
                  (SELECT group_concat(m.group_id) FROM bookmark_group_member m WHERE m.bookmark_id = b.id) AS group_ids
           FROM bookmark b
           WHERE :groupId IS NULL OR EXISTS (SELECT 1 FROM bookmark_group_member m WHERE m.bookmark_id = b.id AND m.group_id = :groupId)
           ORDER BY b.created_at DESC, b.id DESC""",
    )
    fun observeBookmarks(groupId: Long?): Flow<List<BookmarkWithGroups>>

    @Query("SELECT * FROM bookmark ORDER BY id")
    suspend fun allBookmarks(): List<BookmarkEntity>

    // ------------------------------------------------------------------ groups
    @Insert
    suspend fun insertGroup(group: BookmarkGroupEntity): Long

    @Query("UPDATE bookmark_group SET name = :name WHERE id = :id")
    suspend fun renameGroup(id: Long, name: String)

    /** Removes the group and its memberships; the bookmarks themselves stay. */
    @Query("DELETE FROM bookmark_group WHERE id = :groupId")
    suspend fun deleteGroup(groupId: Long)

    @Query("SELECT COALESCE(MAX(sort_index), -1) + 1 FROM bookmark_group")
    suspend fun nextGroupSortIndex(): Int

    @Query(
        """SELECT g.id, g.name, g.created_at, g.sort_index,
                  (SELECT COUNT(*) FROM bookmark_group_member m WHERE m.group_id = g.id) AS count
           FROM bookmark_group g ORDER BY g.sort_index, g.id""",
    )
    fun observeGroups(): Flow<List<GroupWithCount>>

    @Query("SELECT * FROM bookmark_group ORDER BY id")
    suspend fun allGroups(): List<BookmarkGroupEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMembership(member: BookmarkGroupMemberEntity)

    @Query("DELETE FROM bookmark_group_member WHERE bookmark_id = :bookmarkId")
    suspend fun clearMemberships(bookmarkId: Long)

    @Query("SELECT * FROM bookmark_group_member ORDER BY bookmark_id, group_id")
    suspend fun allMemberships(): List<BookmarkGroupMemberEntity>

    // ------------------------------------------------------------------ notes
    @Insert
    suspend fun insertNote(note: NoteEntity): Long

    @Query("UPDATE note SET note_text = :text, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateNote(id: Long, text: String, updatedAt: Long)

    @Query("DELETE FROM note WHERE hadith_key = :key")
    suspend fun deleteNotes(key: String)

    @Query("SELECT * FROM note WHERE hadith_key = :key ORDER BY updated_at DESC, id DESC LIMIT 1")
    suspend fun latestNote(key: String): NoteEntity?

    @Query("SELECT * FROM note WHERE hadith_key = :key ORDER BY updated_at DESC, id DESC LIMIT 1")
    fun observeNote(key: String): Flow<NoteEntity?>

    @Query("SELECT * FROM note ORDER BY updated_at DESC, id DESC")
    fun observeAllNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM note ORDER BY id")
    suspend fun allNotes(): List<NoteEntity>

    // ------------------------------------------------------------------ recent views
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentView(view: RecentViewEntity)

    /** Keeps only the newest [keep] entries. */
    @Query("DELETE FROM recent_view WHERE hadith_key NOT IN (SELECT hadith_key FROM recent_view ORDER BY viewed_at DESC LIMIT :keep)")
    suspend fun trimRecentViews(keep: Int)

    @Query("SELECT * FROM recent_view ORDER BY viewed_at DESC LIMIT :limit")
    fun observeRecentViews(limit: Int): Flow<List<RecentViewEntity>>

    @Query("DELETE FROM recent_view")
    suspend fun clearRecentViews()

    @Query("SELECT * FROM recent_view ORDER BY viewed_at, hadith_key")
    suspend fun allRecentViews(): List<RecentViewEntity>

    // ------------------------------------------------------------------ search history
    @Insert
    suspend fun insertSearch(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE query_text = :text")
    suspend fun deleteSearchText(text: String)

    @Query("DELETE FROM search_history WHERE id NOT IN (SELECT id FROM search_history ORDER BY created_at DESC, id DESC LIMIT :keep)")
    suspend fun trimSearchHistory(keep: Int)

    @Query("SELECT * FROM search_history ORDER BY created_at DESC, id DESC LIMIT :limit")
    fun observeSearchHistory(limit: Int): Flow<List<SearchHistoryEntity>>

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    @Query("SELECT COUNT(*) FROM search_history")
    suspend fun searchHistoryCount(): Int

    @Query("SELECT * FROM search_history ORDER BY id")
    suspend fun allSearchHistory(): List<SearchHistoryEntity>

    // ------------------------------------------------------------------ wipe (restore only)
    @Query("DELETE FROM bookmark_group_member") suspend fun wipeMemberships()
    @Query("DELETE FROM bookmark") suspend fun wipeBookmarks()
    @Query("DELETE FROM bookmark_group") suspend fun wipeGroups()
    @Query("DELETE FROM note") suspend fun wipeNotes()
}
