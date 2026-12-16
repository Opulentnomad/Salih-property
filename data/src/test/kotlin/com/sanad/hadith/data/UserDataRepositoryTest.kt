package com.sanad.hadith.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sanad.hadith.core.database.content.ContentDatabase
import com.sanad.hadith.core.database.user.UserDatabase
import com.sanad.hadith.domain.model.SearchMode
import com.sanad.hadith.domain.repository.UserDataRepository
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

/** User data over the NEUTRAL fixture dataset. Keys like "gone:1" stand for records not installed. */
@RunWith(RobolectricTestRunner::class)
class UserDataRepositoryTest {
    private lateinit var content: ContentDatabase
    private lateinit var user: UserDatabase
    private var now = 1_000L
    private lateinit var repo: RoomUserDataRepository

    private fun repoOver(contentDb: ContentDatabase) =
        RoomUserDataRepository(user, RoomLibraryRepository { contentDb.contentDao() }) { now++ }

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        content = FixtureDatabase.open(ctx)
        user = Room.inMemoryDatabaseBuilder(ctx, UserDatabase::class.java).build()
        repo = repoOver(content)
    }

    @After fun tearDown() { content.close(); user.close() }

    @Test fun saveUnsaveAndGroups() = runTest {
        repo.save("fx-a:1", "A · 1")
        repo.save("fx-a:1", "A · 1") // idempotent
        assertTrue(repo.isSaved("fx-a:1").first())
        val g1 = repo.createGroup("  مجموعة أولى  ")
        val g2 = repo.createGroup("مجموعة ثانية")
        assertEquals(listOf("مجموعة أولى", "مجموعة ثانية"), repo.groups().first().map { it.name })
        repo.setGroups("fx-a:1", "A · 1", setOf(g1, g2))
        repo.setGroups("fx-b:2", "B · 2", setOf(g2)) // saves it too
        assertEquals(setOf(g1, g2), repo.groupsOf("fx-a:1"))
        assertEquals(listOf("fx-b:2", "fx-a:1"), repo.saved(g2).first().map { it.key })
        assertEquals(listOf("fx-a:1"), repo.saved(g1).first().map { it.key })

        repo.deleteGroup(g2) // records stay saved
        assertEquals(2, repo.saved(null).first().size)
        assertEquals(setOf(g1), repo.groupsOf("fx-a:1"))

        repo.renameGroup(g1, "اسم جديد")
        assertEquals("اسم جديد", repo.groups().first().single().name)

        repo.unsave("fx-a:1")
        assertFalse(repo.isSaved("fx-a:1").first())
        assertEquals(0, repo.groups().first().single().count)
    }

    /** Roadmap acceptance: bookmarks to keys missing from a new dataset are kept and labelled, not deleted. */
    @Test fun bookmarksToMissingRecordsAreKeptAndLabelled() = runTest {
        repo.save("fx-a:1", "مجموعة اختبار (أ) · 1")
        repo.save("gone:7", "مجموعة لم تعد مثبتة · 7")
        repo.setNote("gone:7", "ملاحظة محايدة")
        val saved = repo.saved(null).first().associateBy { it.key }
        assertTrue(saved.getValue("fx-a:1").isAvailable)
        assertEquals("fx-a:1", saved.getValue("fx-a:1").record!!.key)
        assertFalse(saved.getValue("gone:7").isAvailable)
        assertEquals("مجموعة لم تعد مثبتة · 7", saved.getValue("gone:7").label)

        // "New dataset" without any of these records: nothing is deleted, everything is labelled.
        val empty = ContentDatabase.create(ApplicationProvider.getApplicationContext(), "content-empty-${System.nanoTime()}.db")
        try {
            val other = repoOver(empty)
            val after = other.saved(null).first()
            assertEquals(setOf("fx-a:1", "gone:7"), after.map { it.key }.toSet())
            assertTrue(after.none { it.isAvailable })
            assertEquals("ملاحظة محايدة", other.notes().first().single().note.text)
            assertNull(other.notes().first().single().record)
        } finally {
            empty.close()
        }
        assertEquals(2, repo.saved(null).first().size)
    }

    @Test fun notesCreateUpdateAndBlankDeletes() = runTest {
        repo.setNote("fx-a:2", "  ملاحظة  ")
        val first = repo.note("fx-a:2").first()!!
        assertEquals("ملاحظة", first.text)
        repo.setNote("fx-a:2", "ملاحظة معدلة")
        val second = repo.note("fx-a:2").first()!!
        assertEquals(first.createdAt, second.createdAt)
        assertTrue(second.updatedAt > first.updatedAt)
        assertEquals("fx-a:2", repo.notes().first().single().record!!.key)
        repo.setNote("fx-a:2", "   ")
        assertNull(repo.note("fx-a:2").first())
        repo.setNote("fx-a:2", "x".repeat(UserDataRepository.MAX_NOTE_LENGTH + 50))
        assertEquals(UserDataRepository.MAX_NOTE_LENGTH, repo.note("fx-a:2").first()!!.text.length)
    }

    @Test fun recentsNewestFirstAndTrimmed() = runTest {
        repo.recordView("fx-a:1"); repo.recordView("fx-a:2"); repo.recordView("fx-a:1")
        assertEquals(listOf("fx-a:1", "fx-a:2"), repo.recents().first().map { it.key })
        repeat(UserDataRepository.RECENTS_KEPT + 5) { repo.recordView("gone:$it") }
        assertEquals(UserDataRepository.RECENTS_KEPT, repo.recents(500).first().size)
        repo.clearRecents()
        assertTrue(repo.recents().first().isEmpty())
    }

    @Test fun searchHistoryDedupesTrimsAndClears() = runTest {
        repo.addSearch("كتب", SearchMode.ALL_WORDS)
        repo.addSearch("الكتاب الجديد", SearchMode.EXACT_PHRASE)
        repo.addSearch("  كتب ", SearchMode.ALL_WORDS)
        repo.addSearch("   ", SearchMode.ALL_WORDS)
        val h = repo.searchHistory().first()
        assertEquals(listOf("كتب", "الكتاب الجديد"), h.map { it.text })
        assertEquals(SearchMode.EXACT_PHRASE, h[1].mode)
        repeat(UserDataRepository.HISTORY_KEPT + 3) { repo.addSearch("q$it", SearchMode.ALL_WORDS) }
        assertEquals(UserDataRepository.HISTORY_KEPT, repo.searchHistory(500).first().size)
        repo.clearSearchHistory()
        assertTrue(repo.searchHistory().first().isEmpty())
    }
}
