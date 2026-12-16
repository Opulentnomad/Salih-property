package com.sanad.hadith.domain.model

/*
 * Data the USER creates. Stored only on the device (user.db and the preferences file),
 * never mixed with Hadith content, and referring to records by their stable key.
 */

data class BookmarkGroup(val id: Long, val name: String, val sortIndex: Int, val count: Int)

/**
 * A saved record. [record] is null when the key is not in the installed dataset (for example after
 * a dataset change): the bookmark is then kept and labelled with [label] and [key], never deleted.
 */
data class SavedRecord(
    val key: String,
    val label: String,
    val savedAt: Long,
    val groupIds: Set<Long>,
    val record: HadithSummary?,
) {
    val isAvailable: Boolean get() = record != null
}

data class UserNote(val key: String, val text: String, val createdAt: Long, val updatedAt: Long)

/** A note with its record, which may be missing from the installed dataset (then [record] is null). */
data class NoteEntry(val note: UserNote, val record: HadithSummary?)

data class RecentRecord(val key: String, val viewedAt: Long, val record: HadithSummary?)

data class SearchHistoryEntry(val text: String, val mode: SearchMode, val createdAt: Long)

/** Reading text size steps. The factor multiplies the base reading size. */
enum class FontScale(val factor: Float) { SMALL(0.9f), NORMAL(1.0f), LARGE(1.15f), LARGER(1.3f), LARGEST(1.5f) }

/** Line spacing for reading text. The factor multiplies the base line height. */
enum class LineSpacing(val factor: Float) { COMPACT(0.9f), NORMAL(1.0f), RELAXED(1.2f) }

data class ReadingSettings(val fontScale: FontScale = FontScale.NORMAL, val lineSpacing: LineSpacing = LineSpacing.NORMAL)
