package com.sanad.hadith.core.database.user

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BookmarkGroupEntity::class, BookmarkEntity::class, BookmarkGroupMemberEntity::class, NoteEntity::class,
        RecentViewEntity::class, SearchHistoryEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class UserDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao

    /** Runs [block] atomically: either every change is kept, or none. */
    suspend fun <R> inTransaction(block: suspend () -> R): R = withTransaction(block)

    companion object {
        const val FILE_NAME = "user.db"

        /**
         * Destructive migration is deliberately NOT enabled: user data must never be
         * silently wiped. Every schema change ships an explicit, tested migration.
         */
        fun create(context: Context, name: String = FILE_NAME): UserDatabase =
            Room.databaseBuilder(context, UserDatabase::class.java, name)
                .addMigrations(*UserMigrations.ALL)
                .build()
    }
}

object UserMigrations {
    /**
     * v1 → v2 (Phase 4), keeping every bookmark and group:
     *  - bookmark becomes one row per record (earliest creation time kept), with a label;
     *  - group membership moves to bookmark_group_member (many-to-many);
     *  - search_history gains the search mode.
     */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE TABLE `_v1_bookmark_groups` AS SELECT `hadith_key`, `group_id` FROM `bookmark` WHERE `group_id` IS NOT NULL")
            db.execSQL(
                "CREATE TABLE `bookmark_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `hadith_key` TEXT NOT NULL, " +
                    "`label` TEXT NOT NULL, `created_at` INTEGER NOT NULL)",
            )
            db.execSQL(
                "INSERT INTO `bookmark_new` (`hadith_key`, `label`, `created_at`) " +
                    "SELECT `hadith_key`, '', MIN(`created_at`) FROM `bookmark` GROUP BY `hadith_key` ORDER BY MIN(`id`)",
            )
            db.execSQL("DROP TABLE `bookmark`")
            db.execSQL("ALTER TABLE `bookmark_new` RENAME TO `bookmark`")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_bookmark_hadith_key` ON `bookmark` (`hadith_key`)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `bookmark_group_member` (`bookmark_id` INTEGER NOT NULL, `group_id` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`bookmark_id`, `group_id`), " +
                    "FOREIGN KEY(`bookmark_id`) REFERENCES `bookmark`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                    "FOREIGN KEY(`group_id`) REFERENCES `bookmark_group`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_bookmark_group_member_group_id` ON `bookmark_group_member` (`group_id`)")
            db.execSQL(
                "INSERT OR IGNORE INTO `bookmark_group_member` (`bookmark_id`, `group_id`) " +
                    "SELECT b.`id`, o.`group_id` FROM `_v1_bookmark_groups` o JOIN `bookmark` b ON b.`hadith_key` = o.`hadith_key` " +
                    "WHERE o.`group_id` IN (SELECT `id` FROM `bookmark_group`)",
            )
            db.execSQL("DROP TABLE `_v1_bookmark_groups`")
            db.execSQL("ALTER TABLE `search_history` ADD COLUMN `mode` TEXT NOT NULL DEFAULT 'ALL_WORDS'")
        }
    }

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2)
}
