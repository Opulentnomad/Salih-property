package com.sanad.hadith.core.database

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sanad.hadith.core.database.content.ContentDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Schema-level tests for the immutable content database.
 * Only neutral, non-religious test values are used (e.g. "TEST RECORD").
 */
@RunWith(RobolectricTestRunner::class)
class ContentDatabaseTest {
    private lateinit var db: ContentDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), ContentDatabase::class.java)
            .allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    private val sql get() = db.openHelper.writableDatabase

    @Test
    fun newDatabaseContainsNoHadithAndNoDataset() = runTest {
        assertEquals(0, db.contentDao().hadithCount())
        assertNull(db.contentDao().observeInstalledDataset().first())
        assertTrue(db.contentDao().observeCollections().first().isEmpty())
    }

    @Test
    fun allExpectedTablesExist() {
        val expected = setOf(
            "dataset_metadata", "collection", "chapter", "hadith", "hadith_fts", "narrator",
            "hadith_narrator", "source_reference", "narration", "scholarly_grading", "topic",
            "hadith_topic", "import_report",
        )
        val c = sql.query("SELECT name FROM sqlite_master WHERE type='table'")
        val names = mutableSetOf<String>()
        while (c.moveToNext()) names += c.getString(0)
        c.close()
        assertTrue("missing: ${expected - names}", names.containsAll(expected))
    }

    @Test
    fun ftsTableUsesFts4() {
        val c = sql.query("SELECT sql FROM sqlite_master WHERE name='hadith_fts'")
        c.moveToFirst()
        val ddl = c.getString(0)
        c.close()
        assertTrue(ddl, ddl.contains("fts4", ignoreCase = true))
        assertTrue(ddl, ddl.contains("unicode61"))
    }

    @Test
    fun foreignKeysAreEnforced() {
        val c = sql.query("PRAGMA foreign_keys")
        c.moveToFirst()
        assertEquals(1, c.getInt(0))
        c.close()
        // A record pointing at a collection that does not exist must be rejected.
        var rejected = false
        try {
            sql.execSQL(
                "INSERT INTO hadith (id, key, collection_id, chapter_id, hadith_number, sort_index, canonical_text, " +
                    "canonical_text_sha256, isnad_text, matn_text, normalized_search_text, language, canonical_reference, " +
                    "dataset_version, created_at) VALUES (1,'test:1','missing',NULL,'1',1,'TEST RECORD','x',NULL,NULL,'test record','und','TEST','0',0)",
            )
        } catch (e: SQLiteConstraintException) {
            rejected = true
        }
        assertTrue("orphan record must be rejected by FOREIGN KEY constraint", rejected)
    }

    @Test
    fun hadithKeyIsUnique() {
        val c = sql.query("SELECT name FROM sqlite_master WHERE type='index' AND tbl_name='hadith' AND sql LIKE '%UNIQUE%' AND sql LIKE '%`key`%'")
        assertTrue("a UNIQUE index on hadith.key must exist", c.count == 1)
        c.close()
    }
}
