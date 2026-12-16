package com.sanad.hadith

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.sanad.hadith.core.database.content.ContentDatabase
import com.sanad.hadith.core.designsystem.theme.SanadTheme
import com.sanad.hadith.tools.builder.fixtures.NeutralFixture
import com.sanad.hadith.ui.SanadApp
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** End-to-end UI checks on the NEUTRAL fixture dataset (Arabic, RTL, offline). */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ar-w393dp-h852dp-xxhdpi")
class LibraryAndSearchUiTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var db: ContentDatabase
    private fun str(id: Int, vararg args: Any) = ApplicationProvider.getApplicationContext<SanadApplication>().getString(id, *args)

    @Before fun setUp() {
        db = FixtureApp.install()
        rule.setContent { SanadTheme(darkTheme = false) { SanadApp() } }
        rule.awaitNode(hasTestTag("nav_library"))
    }

    @After fun tearDown() { db.close(); FixtureApp.reset() }

    @Test fun browseCollectionChapterAndRecordDetails() {
        rule.onNodeWithTag("nav_library").performClick()
        rule.awaitNode(hasTestTag("collection_fx-a"))
        rule.onNodeWithTag("collection_fx-a").performClick()
        rule.awaitNode(hasTestTag("chapter_1"))
        rule.onNodeWithTag("chapter_1").performClick()
        rule.awaitNode(hasTestTag("record_fx-a:1"))
        rule.onNodeWithTag("chapter_2").assertIsDisplayed() // sub-chapter listed
        rule.onNodeWithTag("record_fx-a:1").performClick()
        rule.awaitNode(hasTestTag("hadith_text"))
        // The text is shown exactly as stored.
        rule.onNodeWithTag("hadith_text").assertTextEquals(NeutralFixture.texts[0])
        // No grading in the dataset → an explicit statement, nothing invented.
        rule.awaitNode(hasTestTag("gradings_none"))
        rule.awaitNode(hasTestTag("about_record"))
    }

    @Test fun recordOfTheDayAppearsOnHomeOnlyFromInstalledData() {
        rule.awaitNode(hasTestTag("daily_record"))
    }

    @Test fun searchFindsPhraseIgnoringDiacriticsAndSaysWhenNothingMatches() {
        rule.onNodeWithTag("nav_search").performClick()
        rule.awaitNode(hasTestTag("mode_exact_phrase"))
        rule.onNodeWithTag("mode_exact_phrase").performClick()
        rule.onNodeWithTag("search_field").performTextInput("الكتاب الجديد")
        rule.awaitNode(hasTestTag("results_count") and hasText(str(R.string.search_results_count, 2)))
        rule.awaitNode(hasTestTag("record_fx-a:1"))
        rule.onNodeWithTag("screen_list").performScrollToNode(hasTestTag("record_fx-b:1"))

        rule.onNodeWithTag("search_field").performTextClearance()
        rule.onNodeWithTag("search_field").performTextInput("كلمة غير موجودة")
        rule.awaitNode(hasTestTag("no_results"))
    }

    @Test fun chapterFilterIncludesSubChaptersOnly() {
        rule.onNodeWithTag("nav_search").performClick()
        rule.awaitNode(hasTestTag("filter_fx-a"))
        rule.onNodeWithTag("filter_fx-a").performClick()
        rule.awaitNode(hasTestTag("chapter_filter"))
        rule.onNodeWithTag("chapter_filter").performClick()
        rule.awaitNode(hasTestTag("chapter_option_2"))
        rule.onNodeWithTag("chapter_option_2").performClick()
        rule.onNodeWithTag("search_field").performTextInput("المكتب")
        rule.awaitNode(hasTestTag("results_count") and hasText(str(R.string.search_results_count, 1)))
        rule.awaitNode(hasTestTag("record_fx-a:3"))
    }
}
