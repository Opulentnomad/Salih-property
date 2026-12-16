package com.sanad.hadith.core.database.content

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.ForeignKey.Companion.RESTRICT
import androidx.room.Fts4
import androidx.room.FtsOptions
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * IMMUTABLE HADITH CONTENT DATABASE — schema only.
 *
 * Rules (see docs/DATABASE_SCHEMA.md):
 *  - The app never writes to these tables; the database is built and validated offline
 *    by the dataset builder (Phase 2) and replaced only as a whole file.
 *  - Phase 1 contains NO records. No placeholder or sample religious data exists.
 *  - canonical_text is stored exactly as supplied by the licensed source;
 *    normalized_search_text is a separate derived column used only for searching.
 *  - Foreign keys use RESTRICT: religious data is never cascade-deleted.
 */

@Entity(tableName = "dataset_metadata")
data class DatasetMetadataEntity(
    @PrimaryKey @ColumnInfo(name = "dataset_id") val datasetId: String,
    @ColumnInfo(name = "dataset_version") val datasetVersion: String,
    @ColumnInfo(name = "source_name") val sourceName: String,
    @ColumnInfo(name = "source_reference") val sourceReference: String,
    @ColumnInfo(name = "source_version") val sourceVersion: String?,
    @ColumnInfo(name = "retrieved_at") val retrievedAt: Long,
    @ColumnInfo(name = "license") val license: String,
    @ColumnInfo(name = "license_evidence") val licenseEvidence: String,
    @ColumnInfo(name = "import_date") val importDate: Long,
    @ColumnInfo(name = "checksum_sha256") val checksumSha256: String,
    @ColumnInfo(name = "record_count") val recordCount: Int,
    @ColumnInfo(name = "expected_record_count") val expectedRecordCount: Int?,
    @ColumnInfo(name = "validation_status") val validationStatus: String,
    @ColumnInfo(name = "builder_version") val builderVersion: String,
)

@Entity(
    tableName = "collection",
    foreignKeys = [ForeignKey(entity = DatasetMetadataEntity::class, parentColumns = ["dataset_id"], childColumns = ["dataset_id"], onDelete = RESTRICT)],
    indices = [Index("dataset_id")],
)
data class CollectionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "dataset_id") val datasetId: String,
    @ColumnInfo(name = "name_ar") val nameAr: String,
    @ColumnInfo(name = "name_en") val nameEn: String?,
    val author: String,
    val description: String?,
    val edition: String?,
    val publisher: String?,
    @ColumnInfo(name = "numbering_scheme") val numberingScheme: String,
    @ColumnInfo(name = "licensing_reference") val licensingReference: String,
    @ColumnInfo(name = "sort_index") val sortIndex: Int,
)

@Entity(
    tableName = "chapter",
    foreignKeys = [
        ForeignKey(entity = CollectionEntity::class, parentColumns = ["id"], childColumns = ["collection_id"], onDelete = RESTRICT),
        ForeignKey(entity = ChapterEntity::class, parentColumns = ["id"], childColumns = ["parent_id"], onDelete = RESTRICT),
    ],
    indices = [Index(value = ["collection_id", "parent_id", "order_index"]), Index("parent_id")],
)
data class ChapterEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "collection_id") val collectionId: String,
    @ColumnInfo(name = "parent_id") val parentId: Long?,
    val level: Int,
    @ColumnInfo(name = "source_number") val sourceNumber: String?,
    @ColumnInfo(name = "name_ar") val nameAr: String,
    @ColumnInfo(name = "name_en") val nameEn: String?,
    @ColumnInfo(name = "order_index") val orderIndex: Int,
)

@Entity(
    tableName = "hadith",
    foreignKeys = [
        ForeignKey(entity = CollectionEntity::class, parentColumns = ["id"], childColumns = ["collection_id"], onDelete = RESTRICT),
        ForeignKey(entity = ChapterEntity::class, parentColumns = ["id"], childColumns = ["chapter_id"], onDelete = RESTRICT),
    ],
    indices = [
        Index(value = ["key"], unique = true),
        Index(value = ["collection_id", "hadith_number"], unique = true),
        Index(value = ["collection_id", "sort_index"]),
        Index(value = ["chapter_id", "sort_index"]),
    ],
)
data class HadithEntity(
    @PrimaryKey val id: Long,
    /** Stable key, e.g. "<collection>:<number>". User data refers to this, never to [id]. */
    val key: String,
    @ColumnInfo(name = "collection_id") val collectionId: String,
    @ColumnInfo(name = "chapter_id") val chapterId: Long?,
    @ColumnInfo(name = "hadith_number") val hadithNumber: String,
    @ColumnInfo(name = "sort_index") val sortIndex: Int,
    /** Exactly as supplied by the approved source. Never modified. */
    @ColumnInfo(name = "canonical_text") val canonicalText: String,
    @ColumnInfo(name = "canonical_text_sha256") val canonicalTextSha256: String,
    /** Only when the source itself separates isnad / matn. Never inferred. */
    @ColumnInfo(name = "isnad_text") val isnadText: String?,
    @ColumnInfo(name = "matn_text") val matnText: String?,
    /** Derived for search only; never displayed. */
    @ColumnInfo(name = "normalized_search_text") val normalizedSearchText: String,
    val language: String,
    @ColumnInfo(name = "canonical_reference") val canonicalReference: String,
    @ColumnInfo(name = "dataset_version") val datasetVersion: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

/** FTS4 index over the normalized text (FTS4 is available on every Android version). */
@Fts4(contentEntity = HadithEntity::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "hadith_fts")
data class HadithFtsEntity(
    @ColumnInfo(name = "normalized_search_text") val normalizedSearchText: String,
)

@Entity(tableName = "narrator", indices = [Index("name_normalized")])
data class NarratorEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "name_ar") val nameAr: String,
    @ColumnInfo(name = "name_normalized") val nameNormalized: String,
    @ColumnInfo(name = "biographical_reference") val biographicalReference: String?,
)

@Entity(
    tableName = "hadith_narrator",
    primaryKeys = ["hadith_id", "narrator_id", "role"],
    foreignKeys = [
        ForeignKey(entity = HadithEntity::class, parentColumns = ["id"], childColumns = ["hadith_id"], onDelete = RESTRICT),
        ForeignKey(entity = NarratorEntity::class, parentColumns = ["id"], childColumns = ["narrator_id"], onDelete = RESTRICT),
    ],
    indices = [Index("narrator_id")],
)
data class HadithNarratorEntity(
    @ColumnInfo(name = "hadith_id") val hadithId: Long,
    @ColumnInfo(name = "narrator_id") val narratorId: Long,
    /** e.g. "companion" or "chain_member", only as stated by the source. */
    val role: String,
    val position: Int,
)

@Entity(
    tableName = "source_reference",
    foreignKeys = [
        ForeignKey(entity = HadithEntity::class, parentColumns = ["id"], childColumns = ["hadith_id"], onDelete = RESTRICT),
        ForeignKey(entity = CollectionEntity::class, parentColumns = ["id"], childColumns = ["collection_id"], onDelete = RESTRICT),
    ],
    indices = [Index("hadith_id"), Index("collection_id")],
)
data class SourceReferenceEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "hadith_id") val hadithId: Long,
    @ColumnInfo(name = "collection_id") val collectionId: String,
    val volume: String?,
    val page: String?,
    @ColumnInfo(name = "hadith_number") val hadithNumber: String?,
    val edition: String?,
    @ColumnInfo(name = "numbering_scheme") val numberingScheme: String?,
    /** Where this reference came from (dataset + field). Required. */
    @ColumnInfo(name = "source_identifier") val sourceIdentifier: String,
)

/** Used only when a dataset itself provides separate narrations / variants. */
@Entity(
    tableName = "narration",
    foreignKeys = [
        ForeignKey(entity = HadithEntity::class, parentColumns = ["id"], childColumns = ["hadith_id"], onDelete = RESTRICT),
        ForeignKey(entity = NarratorEntity::class, parentColumns = ["id"], childColumns = ["narrator_id"], onDelete = RESTRICT),
        ForeignKey(entity = SourceReferenceEntity::class, parentColumns = ["id"], childColumns = ["source_reference_id"], onDelete = RESTRICT),
    ],
    indices = [Index("hadith_id"), Index("narrator_id"), Index("source_reference_id")],
)
data class NarrationEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "hadith_id") val hadithId: Long,
    @ColumnInfo(name = "narration_text") val narrationText: String,
    @ColumnInfo(name = "narrator_id") val narratorId: Long?,
    @ColumnInfo(name = "source_reference_id") val sourceReferenceId: Long?,
    @ColumnInfo(name = "variation_notes") val variationNotes: String?,
)

/**
 * One attributed grading per row, verbatim from its source. Rows are never merged or
 * summarised, and a grading without a named scholar and reference is never stored.
 */
@Entity(
    tableName = "scholarly_grading",
    foreignKeys = [
        ForeignKey(entity = HadithEntity::class, parentColumns = ["id"], childColumns = ["hadith_id"], onDelete = RESTRICT),
        ForeignKey(entity = SourceReferenceEntity::class, parentColumns = ["id"], childColumns = ["source_reference_id"], onDelete = RESTRICT),
        ForeignKey(entity = DatasetMetadataEntity::class, parentColumns = ["dataset_id"], childColumns = ["dataset_id"], onDelete = RESTRICT),
    ],
    indices = [Index("hadith_id"), Index("source_reference_id"), Index("dataset_id")],
)
data class ScholarlyGradingEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "hadith_id") val hadithId: Long,
    @ColumnInfo(name = "scholar_name") val scholarName: String,
    @ColumnInfo(name = "grading_text") val gradingText: String,
    @ColumnInfo(name = "grading_reference") val gradingReference: String,
    @ColumnInfo(name = "source_reference_id") val sourceReferenceId: Long?,
    @ColumnInfo(name = "date_or_edition") val dateOrEdition: String?,
    @ColumnInfo(name = "dataset_id") val datasetId: String,
)

@Entity(tableName = "topic")
data class TopicEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "name_ar") val nameAr: String,
    @ColumnInfo(name = "name_en") val nameEn: String?,
)

@Entity(
    tableName = "hadith_topic",
    primaryKeys = ["hadith_id", "topic_id"],
    foreignKeys = [
        ForeignKey(entity = HadithEntity::class, parentColumns = ["id"], childColumns = ["hadith_id"], onDelete = RESTRICT),
        ForeignKey(entity = TopicEntity::class, parentColumns = ["id"], childColumns = ["topic_id"], onDelete = RESTRICT),
    ],
    indices = [Index("topic_id")],
)
data class HadithTopicEntity(
    @ColumnInfo(name = "hadith_id") val hadithId: Long,
    @ColumnInfo(name = "topic_id") val topicId: Long,
)

@Entity(
    tableName = "import_report",
    foreignKeys = [ForeignKey(entity = DatasetMetadataEntity::class, parentColumns = ["dataset_id"], childColumns = ["dataset_id"], onDelete = RESTRICT)],
    indices = [Index("dataset_id")],
)
data class ImportReportEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "dataset_id") val datasetId: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    val imported: Int,
    val rejected: Int,
    val duplicates: Int,
    @ColumnInfo(name = "missing_refs") val missingRefs: Int,
    @ColumnInfo(name = "warnings_json") val warningsJson: String,
    @ColumnInfo(name = "report_sha256") val reportSha256: String,
)
