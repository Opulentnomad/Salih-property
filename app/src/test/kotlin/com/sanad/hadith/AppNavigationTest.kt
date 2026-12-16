package com.sanad.hadith

import android.view.View
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.sanad.hadith.domain.model.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppNavigationTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun text(id: Int) = rule.activity.getString(id)

    @Test
    fun interfaceIsArabicAndRightToLeft() {
        rule.waitUntil(5_000) { rule.onAllNodes(androidx.compose.ui.test.hasTestTag("nav_home")).fetchSemanticsNodes().isNotEmpty() }
        val config = rule.activity.resources.configuration
        assertEquals("ar", config.locales[0].language)
        assertEquals(View.LAYOUT_DIRECTION_RTL, config.layoutDirection)
        // In RTL the first tab (Home) is on the right, after it comes Library to its left.
        val home = rule.onNodeWithTag("nav_home").fetchSemanticsNode().boundsInRoot
        val library = rule.onNodeWithTag("nav_library").fetchSemanticsNode().boundsInRoot
        assertTrue("Home ($home) should be to the right of Library ($library)", home.left > library.left)
    }

    @Test
    fun bottomNavigationReachesEveryPrimaryScreen() {
        rule.waitUntil(5_000) { rule.onAllNodes(androidx.compose.ui.test.hasTestTag("nav_library")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("nav_library").performClick()
        rule.onNodeWithText(text(R.string.library_empty_title)).assertIsDisplayed()
        rule.onNodeWithTag("nav_library").assertIsSelected()

        rule.onNodeWithTag("nav_search").performClick()
        rule.onNodeWithText(text(R.string.search_semantic_title)).assertIsDisplayed()

        rule.onNodeWithTag("nav_verification").performClick()
        rule.onNodeWithText(text(R.string.verify_button)).assertIsNotEnabled()
        rule.onNodeWithText(text(R.string.verify_limitation_title)).performScrollTo().assertIsDisplayed()

        rule.onNodeWithTag("nav_bookmarks").performClick()
        // The saved list loads from the user database first; the empty state follows.
        rule.waitUntil(5_000) { rule.onAllNodes(androidx.compose.ui.test.hasText(text(R.string.bookmarks_empty_title))).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText(text(R.string.bookmarks_empty_title)).assertIsDisplayed()

        rule.onNodeWithTag("nav_home").performClick()
        rule.onNodeWithText(text(R.string.dataset_none_title)).assertIsDisplayed()
    }

    @Test
    fun settingsOpensFromHomeAndStoresThemeChoice() {
        rule.waitUntil(5_000) { rule.onAllNodes(androidx.compose.ui.test.hasTestTag("nav_home")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithContentDescription(text(R.string.cd_open_settings)).performClick()
        val prefs = (rule.activity.application as SanadApplication).container.preferencesRepository
        rule.onNodeWithTag("theme_dark").performClick()
        // Saving is asynchronous (DataStore writes on a background thread): wait for it.
        awaitSavedTheme(prefs, ThemeMode.DARK)
        rule.onNodeWithTag("theme_dark").assertIsSelected()
        rule.onNodeWithTag("theme_light").performClick()
        awaitSavedTheme(prefs, ThemeMode.LIGHT)
        rule.onNodeWithTag("theme_light").assertIsSelected()
        assertEquals(ThemeMode.LIGHT, runBlocking { prefs.themeMode.first() })
        // Back returns to Home
        rule.onNodeWithContentDescription(text(R.string.cd_back)).performClick()
        rule.onNodeWithTag("nav_home").assertIsDisplayed()
    }

    /**
     * DataStore saves on a background thread and then resumes on the main thread, so the
     * main looper must keep running while we wait (blocking it would stall the save).
     */
    private fun awaitSavedTheme(prefs: com.sanad.hadith.domain.repository.PreferencesRepository, expected: ThemeMode) {
        val deadline = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < deadline) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            val current = runBlocking { kotlinx.coroutines.withTimeoutOrNull(200) { prefs.themeMode.first() } }
            if (current == expected) { rule.waitForIdle(); return }
            Thread.sleep(50)
        }
        throw AssertionError("Theme was not saved as $expected within 5 s")
    }

    @Test
    fun iconButtonsHaveArabicAccessibilityLabels() {
        rule.waitUntil(5_000) { rule.onAllNodes(androidx.compose.ui.test.hasTestTag("nav_home")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithContentDescription(text(R.string.cd_open_settings)).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(R.string.logo_description)).assertIsDisplayed()
        val tabs = mapOf(
            "nav_home" to R.string.nav_home, "nav_library" to R.string.nav_library, "nav_search" to R.string.nav_search,
            "nav_verification" to R.string.nav_verification, "nav_bookmarks" to R.string.nav_bookmarks,
        )
        for ((tag, label) in tabs) {
            rule.onNodeWithTag(tag).assert(androidx.compose.ui.test.hasText(text(label)))
        }
    }
}
