package com.sanad.hadith.data

import androidx.test.core.app.ApplicationProvider
import com.sanad.hadith.core.database.content.ContentDatabase
import com.sanad.hadith.domain.model.DatasetStatus
import com.sanad.hadith.domain.model.MatchKind
import com.sanad.hadith.domain.model.SearchMode
import com.sanad.hadith.domain.model.SearchQuery
import com.sanad.hadith.tools.builder.fixtures.NeutralFixture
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

/** Runs against a database produced by the real dataset builder from NEUTRAL fixture text. */
@RunWith(RobolectricTestRunner::class)
class LibraryAndSearchRepositoryTest {
    private lateinit var db: ContentDatabase
    private lateinit var library: RoomLibraryRepository
    private lateinit var search: RoomSearchRepository

    @Before fun setUp() {
        db = FixtureDatabase.open(ApplicationProvider.getApplicationContext())
        val provider = ContentDaoProvider { db.contentDao() }
        library = RoomLibraryRepository(provider)
        search = RoomSearchRepository(provider)
    }

    @After fun tearDown() = db.close()

    @Test fun builderOutputOpensInRoomAndReportsInstalled() = runTest {
        val status = RoomDatasetRepository { db.contentDao() }.status.first()
        assertEquals(NeutralFixture.DATASET_ID, (status as DatasetStatus.Installed).datasetId)
        assertEquals(6, status.recordCount)
    }

    @Test fun collectionsAndChapterTree() = runTest {
        val cols = library.collections()
        assertEquals(listOf("fx-a" to 4, "fx-b" to 2), cols.map { it.id to it.hadithCount })
        val top = library.chapters("fx-a", null)
        assertEquals(listOf(1L, 3L), top.map { it.id })
        assertEquals(1, top[0].childCount)
        assertEquals(listOf(2L), library.chapters("fx-a", 1L).map { it.id })
    }

    @Test fun pagedListKeepsSourceOrder() = runTest {
        val first = library.hadiths("fx-a", null, afterSortIndex = 0, limit = 3)
        assertEquals(listOf("1", "2", "3"), first.map { it.number })
        val next = library.hadiths("fx-a", null, afterSortIndex = first.last().sortIndex, limit = 3)
        assertEquals(listOf("4"), next.map { it.number })
        assertEquals(listOf("fx-a:3"), library.hadiths("fx-a", 2L, 0, 50).map { it.key })
    }

    @Test fun detailHasProvenanceAndNoInventedGrading() = runTest {
        val d = library.hadith("fx-a:3")!!
        assertEquals(NeutralFixture.texts[2], d.summary.text)
        assertEquals(listOf(1L, 2L), d.chapterPath.map { it.id })
        assertTrue(d.gradings.isEmpty()) // none in the source → none shown
        assertNull(d.isnadText)
        assertEquals(NeutralFixture.DATASET_ID, d.provenance.datasetId)
        assertEquals(64, d.provenance.textSha256.length)
        assertEquals("fixture:references.csv#1", library.hadith("fx-a:1")!!.references.single().sourceIdentifier)
        assertNull(library.hadith("fx-a:999"))
    }

    @Test fun hadithForDayIsDeterministic() = runTest {
        assertEquals(library.hadithForDay(20_000), library.hadithForDay(20_000 + 6))
        assertEquals("fx-a:1", library.hadithForDay(0)!!.key)
    }

    @Test fun exactPhraseIgnoresDiacriticsAndHighlightsOriginal() = runTest {
        val page = search.search(SearchQuery("الكتاب الجديد", SearchMode.EXACT_PHRASE), 0, 20)
        assertEquals(listOf("fx-a:1", "fx-b:1"), page.hits.map { it.hadith.key })
        val hit = page.hits.first()
        val h = hit.highlights.single()
        assertEquals("الكِتَابَ الجَدِيدَ", hit.snippet.substring(h.start, h.end))
    }

    @Test fun prefixSearchAndFilters() = runTest {
        val all = search.search(SearchQuery("المكتب", SearchMode.ALL_WORDS), 0, 20)
        assertEquals(listOf("fx-a:1", "fx-a:2", "fx-a:3"), all.hits.map { it.hadith.key })
        val inChapter1 = search.search(SearchQuery("المكتب", SearchMode.ALL_WORDS, chapterId = 1L), 0, 20)
        assertEquals(listOf("fx-a:1", "fx-a:2", "fx-a:3"), inChapter1.hits.map { it.hadith.key }) // includes sub-chapter 2
        val inChapter2 = search.search(SearchQuery("المكتب", SearchMode.ALL_WORDS, chapterId = 2L), 0, 20)
        assertEquals(listOf("fx-a:3"), inChapter2.hits.map { it.hadith.key })
        val colB = search.search(SearchQuery("الكتاب", SearchMode.ALL_WORDS, collectionId = "fx-b"), 0, 20)
        assertEquals(listOf("fx-b:1"), colB.hits.map { it.hadith.key })
    }

    @Test fun rankingPutsExactBeforeApproximateAndLabelsEveryHit() = runTest {
        // "كتب" is a whole word in fx-b:2; fx-a:3 only has the form "الكتب" (approximate).
        val page = search.search(SearchQuery("كتب", SearchMode.ALL_WORDS), 0, 20)
        assertEquals(listOf("fx-b:2" to MatchKind.EXACT_PHRASE, "fx-a:3" to MatchKind.APPROXIMATE), page.hits.map { it.hadith.key to it.matchKind })
        val approx = page.hits[1]
        assertEquals("الكتبَ", approx.snippet.substring(approx.highlights.single().start, approx.highlights.single().end))
        // Exact-phrase mode never returns approximate matches.
        assertEquals(listOf("fx-b:2"), search.search(SearchQuery("كتب", SearchMode.EXACT_PHRASE), 0, 20).hits.map { it.hadith.key })
    }

    @Test fun allWordsGroupWhenWordsAreApart() = runTest {
        val page = search.search(SearchQuery("الجديد الكتاب", SearchMode.ALL_WORDS), 0, 20)
        assertEquals(listOf("fx-a:1", "fx-b:1"), page.hits.map { it.hadith.key })
        assertTrue(page.hits.all { it.matchKind == MatchKind.ALL_WORDS })
        val spelled = search.search(SearchQuery("كتاب جديد", SearchMode.ALL_WORDS), 0, 20)
        assertEquals(listOf("fx-a:1", "fx-b:1"), spelled.hits.map { it.hadith.key })
        assertTrue(spelled.hits.all { it.matchKind == MatchKind.APPROXIMATE })
        assertEquals(0, search.search(SearchQuery("كتاب جديد", SearchMode.EXACT_PHRASE), 0, 20).total)
    }

    @Test fun ftsOperatorsInInputAreInert() = runTest {
        for (q in listOf("OR", "NEAR", "\"", "*", "- كتب", "كتب OR ورق", "(كتب)")) {
            search.search(SearchQuery(q, SearchMode.ALL_WORDS), 0, 20) // must not throw
        }
        assertEquals(1, search.search(SearchQuery("(كتب)", SearchMode.EXACT_PHRASE), 0, 20).total)
    }

    @Test fun pagingAndEmptyQueries() = runTest {
        val p1 = search.search(SearchQuery("اختبار", SearchMode.ALL_WORDS), 0, 4)
        assertEquals(6, p1.total)
        assertEquals(4, p1.nextOffset)
        val p2 = search.search(SearchQuery("اختبار", SearchMode.ALL_WORDS), 4, 4)
        assertEquals(2, p2.hits.size)
        assertNull(p2.nextOffset)
        assertEquals(0, search.search(SearchQuery(" \"*-() ", SearchMode.EXACT_PHRASE), 0, 20).total)
        assertEquals(0, search.search(SearchQuery("كلمة غير موجودة", SearchMode.EXACT_PHRASE), 0, 20).total)
    }
}
