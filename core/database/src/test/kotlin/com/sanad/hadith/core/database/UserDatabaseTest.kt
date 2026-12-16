package com.sanad.hadith.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sanad.hadith.core.database.user.BookmarkEntity
import com.sanad.hadith.core.database.user.BookmarkGroupEntity
import com.sanad.hadith.core.database.user.SearchHistoryEntity
import com.sanad.hadith.core.database.user.UserDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    @Test
    fun duplicateBookmarkInSameGroupIsIgnored() = runTest {
        val dao = db.userDao()
        val group = dao.insertGroup(BookmarkGroupEntity(name = "Group A", createdAt = 1, sortIndex = 0))
        dao.insertBookmark(BookmarkEntity(hadithKey = "test:1", groupId = group, createdAt = 1))
        dao.insertBookmark(BookmarkEntity(hadithKey = "test:1", groupId = group, createdAt = 2))
        assertEquals(1, dao.observeBookmarks().first().size)
    }

    @Test
    fun deletingGroupKeepsBookmarks() = runTest {
        val dao = db.userDao()
        val group = dao.insertGroup(BookmarkGroupEntity(name = "Group A", createdAt = 1, sortIndex = 0))
        dao.insertBookmark(BookmarkEntity(hadithKey = "test:1", groupId = group, createdAt = 1))
        dao.deleteGroup(group)
        val remaining = dao.observeBookmarks().first()
        assertEquals(1, remaining.size)
        assertNull(remaining.single().groupId)
    }

    @Test
    fun searchHistoryCanBeCleared() = runTest {
        val dao = db.userDao()
        dao.insertSearch(SearchHistoryEntity(queryText = "query one", createdAt = 1))
        dao.insertSearch(SearchHistoryEntity(queryText = "query two", createdAt = 2))
        assertEquals(2, dao.searchHistoryCount())
        dao.clearSearchHistory()
        assertEquals(0, dao.searchHistoryCount())
    }
}
