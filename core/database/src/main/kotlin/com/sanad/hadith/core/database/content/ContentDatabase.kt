package com.sanad.hadith.core.database.content

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DatasetMetadataEntity::class, CollectionEntity::class, ChapterEntity::class,
        HadithEntity::class, HadithFtsEntity::class, NarratorEntity::class,
        HadithNarratorEntity::class, SourceReferenceEntity::class, NarrationEntity::class,
        ScholarlyGradingEntity::class, TopicEntity::class, HadithTopicEntity::class,
        ImportReportEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class ContentDatabase : RoomDatabase() {
    abstract fun contentDao(): ContentDao

    companion object {
        const val FILE_NAME = "content.db"

        /** Schema version and Room identity hash this app expects in a dataset (checked before install). */
        const val SCHEMA_VERSION = 1
        const val SCHEMA_IDENTITY_HASH = "f402fcfaebb80a7658b06a4824f27fc9"

        /**
         * Opens a content database. For an installed dataset [name] is the absolute path of its slot
         * (data/dataset/DatasetStore), which Room opens as a prebuilt file; with no dataset installed,
         * an EMPTY content.db with the schema is created.
         * TRUNCATE journal mode (not WAL) so opening never rewrites the file header.
         * No fallbackToDestructiveMigration(): content is replaced as a whole file.
         */
        fun create(context: Context, name: String = FILE_NAME): ContentDatabase =
            Room.databaseBuilder(context, ContentDatabase::class.java, name)
                .setJournalMode(JournalMode.TRUNCATE)
                .build()
    }
}
