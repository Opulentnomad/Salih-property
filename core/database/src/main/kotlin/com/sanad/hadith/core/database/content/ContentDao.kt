package com.sanad.hadith.core.database.content

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class CollectionWithCount(
    @Embedded val collection: CollectionEntity,
    @ColumnInfo(name = "hadith_count") val hadithCount: Int,
)

data class ChapterWithCounts(
    @Embedded val chapter: ChapterEntity,
    @ColumnInfo(name = "child_count") val childCount: Int,
    @ColumnInfo(name = "hadith_count") val hadithCount: Int,
)

/** A record row plus its collection name, for lists. */
data class HadithRow(
    val key: String,
    @ColumnInfo(name = "collection_id") val collectionId: String,
    @ColumnInfo(name = "collection_name") val collectionName: String,
    @ColumnInfo(name = "hadith_number") val hadithNumber: String,
    @ColumnInfo(name = "sort_index") val sortIndex: Int,
    @ColumnInfo(name = "canonical_text") val canonicalText: String,
)

data class RecordScope(
    val id: Long,
    @ColumnInfo(name = "collection_id") val collectionId: String,
    @ColumnInfo(name = "chapter_id") val chapterId: Long?,
)

data class RecordById(
    val id: Long,
    @Embedded val row: HadithRow,
    @ColumnInfo(name = "matn_text") val matnText: String?,
    @ColumnInfo(name = "canonical_reference") val canonicalReference: String,
)

data class NarratorRow(
    @ColumnInfo(name = "name_ar") val nameAr: String,
    val role: String,
    val position: Int,
)

/** Read-only queries. There are intentionally no @Insert/@Update/@Delete methods. */
@Dao
interface ContentDao {
    @Query("SELECT * FROM dataset_metadata WHERE validation_status = 'PASSED' ORDER BY import_date DESC LIMIT 1")
    fun observeInstalledDataset(): Flow<DatasetMetadataEntity?>

    @Query("SELECT * FROM dataset_metadata WHERE dataset_id = :datasetId")
    suspend fun datasetMetadata(datasetId: String): DatasetMetadataEntity?

    @Query("SELECT * FROM import_report WHERE dataset_id = :datasetId ORDER BY created_at DESC LIMIT 1")
    suspend fun importReport(datasetId: String): ImportReportEntity?

    @Query("SELECT COUNT(*) FROM hadith")
    suspend fun hadithCount(): Int

    @Query("SELECT * FROM collection ORDER BY sort_index")
    fun observeCollections(): Flow<List<CollectionEntity>>

    // ---------------------------------------------------------------- library
    @Query("SELECT c.*, (SELECT COUNT(*) FROM hadith h WHERE h.collection_id = c.id) AS hadith_count FROM collection c ORDER BY c.sort_index")
    suspend fun collectionsWithCounts(): List<CollectionWithCount>

    @Query("SELECT c.*, (SELECT COUNT(*) FROM hadith h WHERE h.collection_id = c.id) AS hadith_count FROM collection c WHERE c.id = :id")
    suspend fun collectionWithCount(id: String): CollectionWithCount?

    @Query(
        """SELECT ch.*,
             (SELECT COUNT(*) FROM chapter c2 WHERE c2.parent_id = ch.id) AS child_count,
             (SELECT COUNT(*) FROM hadith h WHERE h.chapter_id = ch.id) AS hadith_count
           FROM chapter ch
           WHERE ch.collection_id = :collectionId
             AND ((:parentId IS NULL AND ch.parent_id IS NULL) OR ch.parent_id = :parentId)
           ORDER BY ch.order_index, ch.id""",
    )
    suspend fun chapters(collectionId: String, parentId: Long?): List<ChapterWithCounts>

    @Query(
        """SELECT ch.*,
             (SELECT COUNT(*) FROM chapter c2 WHERE c2.parent_id = ch.id) AS child_count,
             (SELECT COUNT(*) FROM hadith h WHERE h.chapter_id = ch.id) AS hadith_count
           FROM chapter ch WHERE ch.id = :id""",
    )
    suspend fun chapter(id: Long): ChapterWithCounts?

    @Query("SELECT id, parent_id FROM chapter WHERE collection_id = :collectionId")
    suspend fun chapterTree(collectionId: String): List<ChapterLink>

    @Query(
        """SELECT h.key, h.collection_id, c.name_ar AS collection_name, h.hadith_number, h.sort_index, h.canonical_text
           FROM hadith h JOIN collection c ON c.id = h.collection_id
           WHERE h.collection_id = :collectionId AND h.sort_index > :afterSortIndex
           ORDER BY h.sort_index LIMIT :limit""",
    )
    suspend fun hadithsInCollection(collectionId: String, afterSortIndex: Int, limit: Int): List<HadithRow>

    @Query(
        """SELECT h.key, h.collection_id, c.name_ar AS collection_name, h.hadith_number, h.sort_index, h.canonical_text
           FROM hadith h JOIN collection c ON c.id = h.collection_id
           WHERE h.chapter_id = :chapterId AND h.sort_index > :afterSortIndex
           ORDER BY h.sort_index LIMIT :limit""",
    )
    suspend fun hadithsInChapter(chapterId: Long, afterSortIndex: Int, limit: Int): List<HadithRow>

    @Query(
        """SELECT h.key, h.collection_id, c.name_ar AS collection_name, h.hadith_number, h.sort_index, h.canonical_text
           FROM hadith h JOIN collection c ON c.id = h.collection_id
           ORDER BY c.sort_index, h.sort_index LIMIT 1 OFFSET :offset""",
    )
    suspend fun hadithAtPosition(offset: Int): HadithRow?

    @Query("SELECT * FROM hadith WHERE key = :key")
    suspend fun hadithByKey(key: String): HadithEntity?

    /** At most a few hundred keys per call (the repository splits longer lists). */
    @Query(
        """SELECT h.key, h.collection_id, c.name_ar AS collection_name, h.hadith_number, h.sort_index, h.canonical_text
           FROM hadith h JOIN collection c ON c.id = h.collection_id WHERE h.key IN (:keys)""",
    )
    suspend fun hadithsByKeys(keys: List<String>): List<HadithRow>

    @Query("SELECT * FROM source_reference WHERE hadith_id = :hadithId ORDER BY id")
    suspend fun references(hadithId: Long): List<SourceReferenceEntity>

    @Query(
        """SELECT n.name_ar, hn.role, hn.position FROM hadith_narrator hn
           JOIN narrator n ON n.id = hn.narrator_id WHERE hn.hadith_id = :hadithId ORDER BY hn.position""",
    )
    suspend fun narrators(hadithId: Long): List<NarratorRow>

    @Query("SELECT * FROM scholarly_grading WHERE hadith_id = :hadithId ORDER BY id")
    suspend fun gradings(hadithId: Long): List<ScholarlyGradingEntity>

    // ---------------------------------------------------------------- search (FTS4)
    // :match must come from FtsQuery (letters/digits plus our own quotes, * and OR).
    // Ranking and filtering happen in RoomSearchRepository (docs/SEARCH_DESIGN.md).
    @Query("SELECT docid FROM hadith_fts WHERE hadith_fts MATCH :match")
    suspend fun matchDocids(match: String): List<Long>

    @Query("SELECT COUNT(*) FROM hadith_fts WHERE hadith_fts MATCH :match")
    suspend fun matchCount(match: String): Int

    /** Every record id with its collection and chapter, in source order (collection, then position). */
    @Query(
        """SELECT h.id, h.collection_id, h.chapter_id FROM hadith h JOIN collection c ON c.id = h.collection_id
           ORDER BY c.sort_index, h.sort_index""",
    )
    suspend fun recordsInSourceOrder(): List<RecordScope>

    /** At most a few dozen ids per call (one page, or verification candidates). */
    @Query(
        """SELECT h.id, h.key, h.collection_id, c.name_ar AS collection_name, h.hadith_number, h.sort_index,
                  h.canonical_text, h.matn_text, h.canonical_reference
           FROM hadith h JOIN collection c ON c.id = h.collection_id WHERE h.id IN (:ids)""",
    )
    suspend fun recordsByIds(ids: List<Long>): List<RecordById>
}

data class ChapterLink(val id: Long, @ColumnInfo(name = "parent_id") val parentId: Long?)
