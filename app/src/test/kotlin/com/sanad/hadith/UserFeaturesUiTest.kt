package com.sanad.hadith

import android.content.ClipboardManager
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.sanad.hadith.core.database.content.ContentDatabase
import com.sanad.hadith.core.designsystem.theme.SanadTheme
import com.sanad.hadith.domain.model.FontScale
import com.sanad.hadith.domain.model.LineSpacing
import com.sanad.hadith.feature.hadith.ShareText
import com.sanad.hadith.navigation.HadithRoute
import com.sanad.hadith.navigation.SettingsRoute
import com.sanad.hadith.tools.builder.fixtures.NeutralFixture
import com.sanad.hadith.ui.SanadApp
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Phase 4 user features on the NEUTRAL fixture dataset. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ar-w393dp-h852dp-xxhdpi")
class UserFeaturesUiTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var db: ContentDatabase
    private lateinit var nav: NavHostController
    private val app get() = ApplicationProvider.getApplicationContext<SanadApplication>()
    private fun str(id: Int, vararg args: Any) = app.getString(id, *args)

    @Before fun setUp() {
        db = FixtureApp.install()
        rule.setContent {
            nav = rememberNavController()
            SanadTheme(darkTheme = false) { SanadApp(navController = nav) }
        }
        rule.awaitNode(hasTestTag("nav_bookmarks"))
    }

    @After fun tearDown() { db.close(); FixtureApp.reset() }

    private fun openRecord(key: String) {
        rule.runOnIdle { nav.navigate(HadithRoute(key)) }
        rule.awaitNode(hasTestTag("hadith_text"))
    }

    @Test fun saveGroupNoteAndFindThemInSaved() {
        openRecord("fx-a:1")
        rule.onNodeWithTag("save_toggle").performClick()
        rule.waitForIdle()
        // Group: create one from the record and assign it.
        rule.onNodeWithTag("action_groups").performClick()
        rule.awaitNode(hasTestTag("group_new_field"))
        rule.onNodeWithTag("group_new_field").performTextInput("قراءة لاحقة")
        rule.onNodeWithTag("group_new_add").performClick()
        rule.awaitNode(hasTestTag("group_option_1"))
        rule.onNodeWithTag("groups_save").performClick()
        // Note
        rule.onNodeWithTag("action_note").performClick()
        rule.awaitNode(hasTestTag("note_field"))
        rule.onNodeWithTag("note_field").performTextInput("ملاحظة اختبار محايدة")
        rule.onNodeWithTag("note_save").performClick()
        rule.awaitNode(hasTestTag("note_text"))
        rule.onNodeWithTag("note_text", useUnmergedTree = true).assertTextEquals("ملاحظة اختبار محايدة")

        val user = app.container.userDataRepository
        runBlocking {
            assertTrue(user.isSaved("fx-a:1").first())
            assertEquals(setOf(1L), user.groupsOf("fx-a:1"))
        }

        rule.runOnIdle { nav.popBackStack() }
        rule.onNodeWithTag("nav_bookmarks").performClick()
        rule.awaitNode(hasTestTag("record_fx-a:1"))
        rule.onNodeWithTag("group_filter_1").performClick()
        rule.awaitNode(hasTestTag("record_fx-a:1"))
        rule.onNodeWithTag("tab_notes").performClick()
        rule.awaitNode(hasTestTag("note_fx-a:1"))
        rule.onNodeWithTag("tab_recents").performClick()
        rule.awaitNode(hasTestTag("record_fx-a:1"))
    }

    @Test fun groupsCanBeRenamedAndDeletedWithoutLosingRecords() {
        val user = app.container.userDataRepository
        runBlocking {
            user.save("fx-a:2", "label")
            val id = user.createGroup("مجموعة أولى")
            user.setGroups("fx-a:2", "label", setOf(id))
        }
        rule.onNodeWithTag("nav_bookmarks").performClick()
        rule.awaitNode(hasTestTag("groups_manage"))
        rule.onNodeWithTag("groups_manage").performClick()
        rule.awaitNode(hasTestTag("group_rename_1"))
        rule.onNodeWithTag("group_rename_1").performClick()
        rule.onNodeWithTag("group_rename_field").performTextClearance()
        rule.onNodeWithTag("group_rename_field").performTextInput("مجموعة معدلة")
        rule.onNodeWithTag("group_rename_save").performClick()
        rule.awaitNode(hasText("مجموعة معدلة"))
        rule.onNodeWithTag("group_delete_1").performClick()
        rule.awaitNode(hasTestTag("group_delete_confirm"))
        rule.onNodeWithTag("group_delete_confirm").performClick()
        rule.waitForIdle()
        runBlocking {
            assertTrue(user.groups().first().isEmpty())
            assertTrue(user.isSaved("fx-a:2").first())
        }
        rule.onNodeWithTag("manage_done").performClick()
        rule.awaitNode(hasTestTag("record_fx-a:2"))
    }

    @Test fun missingRecordIsKeptAndLabelled() {
        runBlocking { app.container.userDataRepository.save("gone:42", "مجموعة غير مثبتة · رقم 42") }
        rule.onNodeWithTag("nav_bookmarks").performClick()
        rule.awaitNode(hasTestTag("missing_gone:42"))
        rule.awaitNode(hasText(str(R.string.missing_record_title)))
        runBlocking { assertTrue(app.container.userDataRepository.isSaved("gone:42").first()) }
    }

    @Test fun copyPutsTextReferenceAndViaSanadOnClipboard() {
        openRecord("fx-a:1")
        rule.onNodeWithTag("action_copy").performClick()
        rule.waitForIdle()
        val clip = app.getSystemService(ClipboardManager::class.java).primaryClip!!.getItemAt(0).text.toString()
        assertTrue(clip.startsWith(NeutralFixture.texts[0]))
        assertTrue(clip.contains(str(R.string.record_meta, "مجموعة اختبار (أ) — بيانات محايدة", "1")))
        assertTrue(clip.contains("Fixture A, test record 1"))
        assertTrue(clip.endsWith(str(R.string.share_via)))
    }

    @Test fun searchHistoryIsRecordedOnlyWhenEnabled() {
        rule.onNodeWithTag("nav_search").performClick()
        rule.awaitNode(hasTestTag("search_field"))
        rule.onNodeWithTag("search_field").performTextInput("كتب")
        rule.onNodeWithTag("search_field").performImeAction()
        rule.awaitNode(hasTestTag("record_fx-b:2"))
        rule.onNodeWithTag("search_field").performTextClearance()
        rule.awaitNode(hasTestTag("history_كتب"))

        runBlocking { app.container.preferencesRepository.setSearchHistoryEnabled(false) }
        rule.onNodeWithTag("search_field").performTextInput("ورق")
        rule.onNodeWithTag("search_field").performImeAction()
        rule.awaitNode(hasTestTag("results_count"))
        runBlocking {
            assertEquals(listOf("كتب"), app.container.userDataRepository.searchHistory().first().map { it.text })
            app.container.preferencesRepository.setSearchHistoryEnabled(true)
        }
        rule.onNodeWithTag("search_field").performTextClearance()
        rule.onNodeWithTag("history_clear").performClick()
        // Clearing is written on a background thread: wait (bounded) until it is stored.
        rule.waitUntil(5_000) { runBlocking { app.container.userDataRepository.searchHistory().first().isEmpty() } }
    }

    @Test fun readingSettingsAreSaved() {
        rule.runOnIdle { nav.navigate(SettingsRoute) }
        rule.awaitNode(hasTestTag("font_largest"))
        rule.onNodeWithTag("font_largest").performScrollTo().performClick()
        rule.onNodeWithTag("spacing_relaxed").performScrollTo().performClick()
        // DataStore writes on its own thread: wait (bounded) until both choices are persisted.
        val expected = FontScale.LARGEST to LineSpacing.RELAXED
        var saved: Pair<FontScale, LineSpacing>? = null
        val deadline = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            saved = runBlocking { app.container.preferencesRepository.readingSettings.first().let { it.fontScale to it.lineSpacing } }
            if (saved == expected) break
            Thread.sleep(50)
        }
        assertEquals(expected, saved)
        runBlocking {
            app.container.preferencesRepository.setFontScale(FontScale.NORMAL)
            app.container.preferencesRepository.setLineSpacing(LineSpacing.NORMAL)
        }
    }

    @Test fun shareTextKeepsRecordTextUnchanged() {
        val t = ShareText.build("  نص محايد.  ", "مجموعة · رقم 1", "Ref 1", "عبر تطبيق سند")
        assertEquals("نص محايد.\n\n— مجموعة · رقم 1\nRef 1\nعبر تطبيق سند", t)
        // The dataset's source and licence travel with the text when given.
        val a = ShareText.build("نص محايد.", "مجموعة · رقم 1", "Ref 1", "عبر تطبيق سند", "المصدر: س · الترخيص: ت")
        assertEquals("نص محايد.\n\n— مجموعة · رقم 1\nRef 1\nالمصدر: س · الترخيص: ت\nعبر تطبيق سند", a)
    }
}
