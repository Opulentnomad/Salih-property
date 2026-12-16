package com.sanad.hadith.core.database.user

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * USER DATABASE — only what the user creates. Kept separate from Hadith content so
 * dataset updates can never touch it. Records refer to Hadith by stable text key
 * (e.g. "<collection>:<number>"), not by an internal row id, so a bookmark survives a dataset
 * change even when its record is no longer installed (it is then labelled, never deleted).
 *
 * Version 2 (Phase 4): one bookmark per record + many-to-many group membership; a saved label;
 * search mode in history. See UserMigrations.MIGRATION_1_2.
 */

@Entity(tableName = "bookmark_group")
data class BookmarkGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "sort_index") val sortIndex: Int,
)

@Entity(tableName = "bookmark", indices = [Index(value = ["hadith_key"], unique = true)])
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "hadith_key") val hadithKey: String,
    /** "collection · number" as shown when saved; displayed if the record is later missing. */
    val label: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
    tableName = "bookmark_group_member",
    primaryKeys = ["bookmark_id", "group_id"],
    foreignKeys = [
        ForeignKey(entity = BookmarkEntity::class, parentColumns = ["id"], childColumns = ["bookmark_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = BookmarkGroupEntity::class, parentColumns = ["id"], childColumns = ["group_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("group_id")],
)
data class BookmarkGroupMemberEntity(
    @ColumnInfo(name = "bookmark_id") val bookmarkId: Long,
    @ColumnInfo(name = "group_id") val groupId: Long,
)

@Entity(tableName = "note", indices = [Index("hadith_key")])
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "hadith_key") val hadithKey: String,
    @ColumnInfo(name = "note_text") val noteText: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(tableName = "recent_view")
data class RecentViewEntity(
    @PrimaryKey @ColumnInfo(name = "hadith_key") val hadithKey: String,
    @ColumnInfo(name = "viewed_at") val viewedAt: Long,
)

@Entity(tableName = "search_history", indices = [Index("created_at")])
data class SearchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "query_text") val queryText: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(defaultValue = "ALL_WORDS") val mode: String = "ALL_WORDS",
)

/** A bookmark with the ids of its groups (comma-separated by SQLite, parsed by the repository). */
data class BookmarkWithGroups(
    val id: Long,
    @ColumnInfo(name = "hadith_key") val hadithKey: String,
    val label: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "group_ids") val groupIds: String?,
)

data class GroupWithCount(
    val id: Long,
    val name: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "sort_index") val sortIndex: Int,
    val count: Int,
)
