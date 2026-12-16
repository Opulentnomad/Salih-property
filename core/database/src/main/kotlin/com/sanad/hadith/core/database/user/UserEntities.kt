package com.sanad.hadith.core.database.user

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * USER DATABASE — only what the user creates. Kept separate from Hadith content so
 * dataset updates can never touch it. Records refer to Hadith by stable text key
 * (e.g. "<collection>:<number>"), not by an internal row id.
 */

@Entity(tableName = "bookmark_group")
data class BookmarkGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "sort_index") val sortIndex: Int,
)

@Entity(
    tableName = "bookmark",
    foreignKeys = [ForeignKey(
        entity = BookmarkGroupEntity::class, parentColumns = ["id"], childColumns = ["group_id"],
        onDelete = ForeignKey.SET_NULL,
    )],
    indices = [Index(value = ["hadith_key", "group_id"], unique = true), Index("group_id")],
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "hadith_key") val hadithKey: String,
    @ColumnInfo(name = "group_id") val groupId: Long?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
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
)
