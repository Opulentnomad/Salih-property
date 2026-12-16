package com.sanad.hadith.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sanad.hadith.core.database.user.BookmarkEntity
import com.sanad.hadith.core.database.user.BookmarkGroupEntity
import com.sanad.hadith.core.database.user.BookmarkGroupMemberEntity
import com.sanad.hadith.core.database.user.NoteEntity
import com.sanad.hadith.core.database.user.RecentViewEntity
import com.sanad.hadith.core.database.user.SearchHistoryEntity
import com.sanad.hadith.core.database.user.UserDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Uses neutral test keys like "test:1"; no Hadith content is involved. */
@RunWith(RobolectricTestRunner::class)
class UserDatabaseTest {
    private lateinit var db: UserDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), UserDatabase::class.java)
            .allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    private suspend fun group(name: String) =
        db.userDao().insertGroup(BookmarkGroupEntity(name = name, createdAt = 1, sortIndex = db.userDao().nextGroupSortIndex()))

    @Test
    fun oneBookmarkPerRecord() = runTest {
        val dao = db.userDao()
        assertTrue(dao.insertBookmark(BookmarkEntity(hadithKey = "test:1", label = "L", createdAt = 1)) > 0)
        assertEquals(-1L, dao.insertBookmark(BookmarkEntity(hadithKey = "test:1", label = "L", createdAt = 2)))
        assertEquals(1, dao.observeBookmarks(null).first().size)
        assertTrue(dao.observeIsBookmarked("test:1").first())
        assertFalse(dao.observeIsBookmarked("test:2").first())
    }

    @Test
    fun bookmarkCanBeInSeveralGroupsAndGroupDeletionKeepsIt() = runTest {
        val dao = db.userDao()
        val a = group("A")
        val b = group("B")
        assertEquals(listOf(0, 1), dao.observeGroups().first().map { it.sortIndex })
        val id = dao.insertBookmark(BookmarkEntity(hadithKey = "test:1", label = "L", createdAt = 1))
        dao.insertMembership(BookmarkGroupMemberEntity(id, a))
        dao.insertMembership(BookmarkGroupMemberEntity(id, b))
        assertEquals(setOf(a, b), dao.observeBookmarks(null).first().single().groupIds!!.split(',').map { it.toLong() }.toSet())
        assertEquals(1, dao.observeBookmarks(a).first().size)
        dao.deleteGroup(a)
        assertEquals(0, dao.observeBookmarks(a).first().size)
        assertEquals(b.toString(), dao.observeBookmarks(null).first().single().groupIds)
        assertEquals(1, dao.observeGroups().first().single().count)
    }

    @Test
    fun deletingBookmarkRemovesMemberships() = runTest {
        val dao = db.userDao()
        val a = group("A")
        val id = dao.insertBookmark(BookmarkEntity(hadithKey = "test:1", label = "L", createdAt = 1))
        dao.insertMembership(BookmarkGroupMemberEntity(id, a))
        dao.deleteBookmark("test:1")
        assertTrue(dao.allMemberships().isEmpty())
        assertEquals(0, dao.observeGroups().first().single().count)
    }

    @Test
    fun notesRecentsAndHistory() = runTest {
        val dao = db.userDao()
        val n = dao.insertNote(NoteEntity(hadithKey = "test:1", noteText = "one", createdAt = 1, updatedAt = 1))
        dao.updateNote(n, "two", 5)
        assertEquals("two", dao.observeNote("test:1").first()!!.noteText)
        dao.deleteNotes("test:1")
        assertNull(dao.latestNote("test:1"))

        for (i in 1..5) dao.upsertRecentView(RecentViewEntity("test:$i", i.toLong()))
        dao.upsertRecentView(RecentViewEntity("test:1", 10))
        dao.trimRecentViews(3)
        assertEquals(listOf("test:1", "test:5", "test:4"), dao.observeRecentViews(10).first().map { it.hadithKey })

        dao.insertSearch(SearchHistoryEntity(queryText = "query one", createdAt = 1))
        dao.insertSearch(SearchHistoryEntity(queryText = "query two", createdAt = 2, mode = "EXACT_PHRASE"))
        assertEquals("ALL_WORDS", dao.allSearchHistory().first().mode)
        dao.trimSearchHistory(1)
        assertEquals(listOf("query two"), dao.observeSearchHistory(10).first().map { it.queryText })
        dao.clearSearchHistory()
        assertEquals(0, dao.searchHistoryCount())
    }
}
