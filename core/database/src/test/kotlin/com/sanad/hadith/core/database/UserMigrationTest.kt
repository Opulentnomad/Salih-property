package com.sanad.hadith.core.database

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.sanad.hadith.core.database.user.UserDatabase
import com.sanad.hadith.core.database.user.UserMigrations
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Migration v1 → v2 against the committed v1 schema: no bookmark, group, note, recent view or
 * search entry may be lost. Neutral test keys only.
 */
@RunWith(RobolectricTestRunner::class)
class UserMigrationTest {
    private val name = "migration-test.db"

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), UserDatabase::class.java)

    @Test
    fun v1ToV2KeepsAllUserData() = runTest {
        helper.createDatabase(name, 1).apply {
            execSQL("INSERT INTO bookmark_group (id, name, created_at, sort_index) VALUES (1, 'A', 1, 0), (2, 'B', 2, 1)")
            // test:1 is in groups A and B (two v1 rows), test:2 has no group, test:3 is in A.
            execSQL("INSERT INTO bookmark (hadith_key, group_id, created_at) VALUES ('test:1', 1, 10), ('test:1', 2, 5), ('test:2', NULL, 20), ('test:3', 1, 30)")
            execSQL("INSERT INTO note (hadith_key, note_text, created_at, updated_at) VALUES ('test:2', 'neutral note', 1, 2)")
            execSQL("INSERT INTO recent_view (hadith_key, viewed_at) VALUES ('test:9', 99)")
            execSQL("INSERT INTO search_history (query_text, created_at) VALUES ('query', 7)")
            close()
        }
        // Validates the migrated schema against the exported v2 schema.
        helper.runMigrationsAndValidate(name, 2, true, *UserMigrations.ALL).close()

        val db = Room.databaseBuilder(ApplicationProvider.getApplicationContext(), UserDatabase::class.java, name)
            .addMigrations(*UserMigrations.ALL).allowMainThreadQueries().build()
        try {
            val dao = db.userDao()
            val bookmarks = dao.observeBookmarks(null).first().associateBy { it.hadithKey }
            assertEquals(setOf("test:1", "test:2", "test:3"), bookmarks.keys)
            assertEquals(5L, bookmarks.getValue("test:1").createdAt) // earliest kept
            assertEquals(setOf(1L, 2L), bookmarks.getValue("test:1").groupIds!!.split(',').map { it.toLong() }.toSet())
            assertEquals(null, bookmarks.getValue("test:2").groupIds)
            assertEquals("1", bookmarks.getValue("test:3").groupIds)
            assertEquals(listOf("A" to 2, "B" to 1), dao.observeGroups().first().map { it.name to it.count })
            assertEquals("neutral note", dao.latestNote("test:2")!!.noteText)
            assertEquals("test:9", dao.allRecentViews().single().hadithKey)
            val h = dao.allSearchHistory().single()
            assertEquals("query" to "ALL_WORDS", h.queryText to h.mode)
        } finally {
            db.close()
        }
    }
}
