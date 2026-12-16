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

        /**
         * Opens content.db. If a verified dataset was installed (BundledDatasetInstaller), Room
         * opens that prebuilt file; otherwise it creates an EMPTY database with the schema.
         * TRUNCATE journal mode (not WAL) so opening never rewrites the file header.
         * No fallbackToDestructiveMigration(): content is replaced as a whole file.
         */
        fun create(context: Context, name: String = FILE_NAME): ContentDatabase =
            Room.databaseBuilder(context, ContentDatabase::class.java, name)
                .setJournalMode(JournalMode.TRUNCATE)
                .build()
    }
}
