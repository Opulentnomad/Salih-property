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
         * Phase 1: no dataset asset exists, so Room creates an EMPTY database with the
         * schema. From Phase 2 a validated, prebuilt file will be supplied instead.
         * No fallbackToDestructiveMigration(): content is replaced as a whole file.
         */
        fun create(context: Context): ContentDatabase =
            Room.databaseBuilder(context, ContentDatabase::class.java, FILE_NAME).build()
    }
}
