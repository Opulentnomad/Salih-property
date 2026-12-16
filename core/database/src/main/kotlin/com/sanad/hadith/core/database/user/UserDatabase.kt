package com.sanad.hadith.core.database.user

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BookmarkGroupEntity::class, BookmarkEntity::class, NoteEntity::class,
        RecentViewEntity::class, SearchHistoryEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class UserDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao

    companion object {
        const val FILE_NAME = "user.db"

        /**
         * Destructive migration is deliberately NOT enabled: user data must never be
         * silently wiped. Future schema changes ship explicit, tested migrations.
         */
        fun create(context: Context): UserDatabase =
            Room.databaseBuilder(context, UserDatabase::class.java, FILE_NAME).build()
    }
}
