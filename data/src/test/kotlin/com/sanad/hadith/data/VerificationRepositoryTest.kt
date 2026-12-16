package com.sanad.hadith.data

import androidx.test.core.app.ApplicationProvider
import com.sanad.hadith.core.database.content.ContentDatabase
import com.sanad.hadith.domain.verification.ComparedPart
import com.sanad.hadith.domain.verification.VerificationCategory
import com.sanad.hadith.domain.verification.VerificationClassifier
import com.sanad.hadith.domain.verification.VerificationResult
import com.sanad.hadith.tools.builder.fixtures.NeutralFixture
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Verification against a database built from NEUTRAL fixture text (not Hadith). */
@RunWith(RobolectricTestRunner::class)
class VerificationRepositoryTest {
    private var db: ContentDatabase? = null

    private fun open(mutate: (MutableMap<String, String>) -> Unit = {}): Pair<RoomVerificationRepository, RoomLibraryRepository> {
        val d = FixtureDatabase.open(ApplicationProvider.getApplicationContext(), mutate = mutate).also { db = it }
        val p = ContentDaoProvider { d.contentDao() }
        return RoomVerificationRepository(p) to RoomLibraryRepository(p)
    }

    @After fun tearDown() { db?.close() }

    /** Every supporting record must be an installed record (roadmap acceptance). */
    private suspend fun assertAllInstalled(r: VerificationResult, library: RoomLibraryRepository) {
        for (m in r.matches) {
            val d = library.hadith(m.hadith.key)
            assertNotNull("not installed: ${m.hadith.key}", d)
            d!!
            assertEquals(d.summary.text, m.hadith.text)
            assertEquals(d.canonicalReference, m.canonicalReference)
        }
    }

    @Test fun wholeRecordIsStrongMatch() = runTest {
        val (verify, library) = open()
        val r = verify.verify(NeutralFixture.texts[0])
        assertEquals(VerificationCategory.STRONG_TEXTUAL_MATCH, r.category)
        val m = r.matches.single()
        assertEquals("fx-a:1", m.hadith.key)
        assertEquals(ComparedPart.FULL_TEXT, m.comparedPart)
        assertEquals(m.metrics.inputWords, m.metrics.matchedInOrder)
        assertTrue(m.gradings.isEmpty()) // none in the data → none shown, never invented
        assertEquals("fixture:references.csv#1", m.references.single().sourceIdentifier)
        assertEquals(listOf("مجموعة اختبار (أ) — بيانات محايدة", "مجموعة اختبار (ب) — بيانات محايدة"), r.searchedCollections)
        assertFalse(r.semanticSearchAvailable)
        assertAllInstalled(r, library)
    }

    @Test fun differentDiacriticsAndPunctuationStillStrong() = runTest {
        val (verify, _) = open()
        val r = verify.verify("هذا نص اختبار محايد رقم 1 وضع الطالب الكتاب الجديد على رف المكتبة")
        assertEquals(VerificationCategory.STRONG_TEXTUAL_MATCH, r.category)
        assertEquals("fx-a:1", r.matches.single().hadith.key)
    }

    @Test fun partOfRecordIsPartialWithHighlightedPassage() = runTest {
        val (verify, library) = open()
        val r = verify.verify("تفتح المكتبة العامة أبوابها في الصباح")
        assertEquals(VerificationCategory.PARTIAL_TEXTUAL_MATCH, r.category)
        val m = r.matches.single()
        assertEquals("fx-a:2", m.hadith.key)
        assertEquals(6, m.metrics.longestRun)
        val h = m.highlights.single()
        assertEquals("تفتحُ المكتبةُ العامةُ أبوابَها في الصباح", m.comparedText.substring(h.start, h.end))
        assertAllInstalled(r, library)
    }

    @Test fun unrelatedTextIsNoResult() = runTest {
        val (verify, _) = open()
        val r = verify.verify("قطة صغيرة تلعب في الحديقة الخضراء قرب النافذة")
        assertEquals(VerificationCategory.NO_RESULT, r.category)
        assertTrue(r.matches.isEmpty())
        assertFalse(r.inputTooShort)
        assertEquals(2, r.searchedCollections.size)
    }

    @Test fun shortPhraseInsideLongRecordIsNoResultAndFlaggedShort() = runTest {
        val (verify, _) = open()
        val r = verify.verify("المكتبة العامة")
        assertEquals(VerificationCategory.NO_RESULT, r.category)
        assertTrue(r.inputTooShort)
        assertEquals(VerificationCategory.NO_RESULT, verify.verify(" ،.! ").category)
    }

    @Test fun reorderedWordsAreNotStrong() = runTest {
        val (verify, _) = open()
        val words = NeutralFixture.texts[1].split(' ')
        val r = verify.verify(words.reversed().joinToString(" "))
        assertTrue(r.category != VerificationCategory.STRONG_TEXTUAL_MATCH)
    }

    @Test fun longInputIsTruncatedAndSaysSo() = runTest {
        val (verify, _) = open()
        val r = verify.verify((NeutralFixture.texts[0] + " ").repeat(30))
        assertTrue(r.inputTruncated)
        assertEquals(VerificationClassifier.MAX_INPUT_WORDS, r.inputWords)
    }

    @Test fun separatedMatnIsComparedOnItsOwn() = runTest {
        val matn = "تفتحُ المكتبةُ العامةُ أبوابَها في الصباح للقرّاء."
        val (verify, library) = open { files ->
            val lines = files.getValue("hadiths").trimEnd('\n').lines()
            files["hadiths"] = (listOf(lines[0] + ",matn_text") + lines.drop(1).mapIndexed { i, l -> if (i == 1) "$l,$matn" else "$l," })
                .joinToString("\n", postfix = "\n")
        }
        val r = verify.verify(matn)
        assertEquals(VerificationCategory.STRONG_TEXTUAL_MATCH, r.category)
        val m = r.matches.single()
        assertEquals("fx-a:2", m.hadith.key)
        assertEquals(ComparedPart.MATN, m.comparedPart)
        assertEquals(matn, m.comparedText)
        assertAllInstalled(r, library)
    }
}
