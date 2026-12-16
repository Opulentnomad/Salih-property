package com.sanad.hadith

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.sanad.hadith.tools.builder.fixtures.NeutralFixture
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.github.takahirom.roborazzi.captureRoboImage
import com.sanad.hadith.core.designsystem.theme.SanadTheme
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.app.ActivityOptionsCompat
import com.sanad.hadith.tools.builder.Packaging
import com.sanad.hadith.navigation.DatasetsRoute
import com.sanad.hadith.navigation.LicensesRoute
import com.sanad.hadith.navigation.BookmarksRoute
import com.sanad.hadith.navigation.ChapterRoute
import com.sanad.hadith.navigation.CollectionRoute
import com.sanad.hadith.navigation.HadithRoute
import com.sanad.hadith.navigation.LibraryRoute
import com.sanad.hadith.navigation.SearchRoute
import com.sanad.hadith.navigation.SettingsRoute
import com.sanad.hadith.navigation.VerificationRoute
import com.sanad.hadith.ui.SanadApp
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.function.Supplier
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the real screens (Arabic, RTL, phone size 393x852dp) to PNG files for review.
 * Navigation is driven programmatically so tap ripples do not appear in the images
 * (tap navigation itself is covered by AppNavigationTest and LibraryAndSearchUiTest).
 *
 *  - "empty" images: the app as shipped today (no dataset installed).
 *  - "fixture" images: the same screens filled with the NEUTRAL TEST FIXTURE (not religious
 *    content), clearly badged as test data, to show how browsing and search look.
 *
 * Run with:  ./gradlew :app:recordRoborazziDebug --tests "com.sanad.hadith.ScreenshotTest"
 * Output:    docs/screenshots/phase6/
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-w393dp-h852dp-xxhdpi")
class ScreenshotTest {
    @get:Rule
    val rule = createComposeRule()
    @get:Rule val tmp = TemporaryFolder()

    private val app get() = ApplicationProvider.getApplicationContext<SanadApplication>()
    private val picks = ArrayDeque<Uri>()
    private val registryOwner = object : ActivityResultRegistryOwner {
        override val activityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
                dispatchResult(requestCode, picks.removeFirstOrNull())
            }
        }
    }

    private val dir = "../docs/screenshots/phase6"

    private fun settle() {
        repeat(3) {
            rule.waitForIdle()
            rule.mainClock.advanceTimeBy(1_000)
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            Thread.sleep(50)
        }
        rule.waitForIdle()
    }

    private fun start(dark: Boolean): NavHostController {
        lateinit var nav: NavHostController
        rule.setContent {
            nav = rememberNavController()
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides registryOwner) {
                SanadTheme(darkTheme = dark) { SanadApp(navController = nav) }
            }
        }
        return nav
    }

    private fun NavHostController.top(route: Any) = rule.runOnIdle {
        navigate(route) {
            popUpTo(graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    private fun shot(name: String) = rule.onRoot().captureRoboImage("$dir/$name.png")

    private fun emptyApp(dark: Boolean) {
        val s = if (dark) "dark" else "light"
        val nav = start(dark)
        settle(); shot("01-home-empty-$s")
        nav.top(LibraryRoute); settle(); shot("02-library-empty-$s")
        nav.top(SearchRoute); settle(); shot("03-search-empty-$s")
        nav.top(VerificationRoute); settle(); shot("04-verification-$s")
        nav.top(BookmarksRoute); settle(); shot("05-bookmarks-$s")
        rule.runOnIdle { nav.navigate(SettingsRoute) }; settle(); shot("06-settings-$s")
        rule.runOnIdle { nav.navigate(DatasetsRoute) }; rule.awaitNode(hasTestTag("datasets_no_keys")); settle(); shot("07-datasets-shipped-no-keys-$s")
        rule.runOnIdle { nav.navigate(SettingsRoute) }; rule.awaitNode(hasTestTag("settings_licences"))
        rule.onNodeWithTag("settings_licences").performScrollTo(); settle(); shot("08-settings-about-$s")
        rule.runOnIdle { nav.navigate(LicensesRoute) }; rule.awaitNode(hasTestTag("licence_bouncy_castle"))
        rule.onNodeWithTag("licence_bouncy_castle").performScrollTo().performClick(); rule.awaitNode(hasTestTag("licence_text_bouncy_castle")); settle(); shot("09-licences-$s")
    }

    /**
     * Phase 5: the data screen with a key created FOR THE TEST ONLY and NEUTRAL fixture packages.
     * The shipped app trusts no key (image 07).
     */
    private fun datasets(dark: Boolean) {
        val s = if (dark) "dark" else "light"
        val (sk, pk) = NeutralFixture.testKeys(tmp.newFolder("keys"))
        val (strangerSk, _) = NeutralFixture.testKeys(tmp.newFolder("stranger"))
        val work = tmp.newFolder("work")
        app.container = AppContainer(app, trustedKeys = listOf(Packaging.readPublicKey(pk)), allowFixtureDatasets = true)
        try {
            val nav = start(dark)
            rule.awaitNode(hasTestTag("nav_home"))
            rule.runOnIdle { nav.navigate(DatasetsRoute) }; rule.awaitNode(hasTestTag("datasets_none")); settle(); shot("51-datasets-empty-test-key-$s")
            choose(NeutralFixture.signedPackage(work, sk, "1.0.0")); rule.awaitNode(hasTestTag("datasets_staged"))
            rule.onNodeWithTag("datasets_activate").performScrollTo(); settle(); shot("52-datasets-checks-passed-fixture-$s")
            rule.onNodeWithTag("datasets_activate").performClick(); rule.awaitNode(hasTestTag("report_card"))
            rule.onNodeWithTag("datasets_active_card").performScrollTo(); settle(); shot("53-datasets-active-fixture-$s")
            rule.onNodeWithTag("report_card").performScrollTo(); settle(); shot("54-datasets-report-fixture-$s")
            choose(NeutralFixture.signedPackage(work, sk, "2.0.0")); rule.awaitNode(hasTestTag("datasets_staged"))
            rule.onNodeWithTag("datasets_activate").performScrollTo().performClick(); rule.awaitNode(hasTestTag("datasets_previous_card"))
            rule.onNodeWithTag("datasets_rollback").performScrollTo(); settle(); shot("55-datasets-previous-fixture-$s")
            rule.onNodeWithTag("datasets_rollback").performClick(); rule.awaitNode(hasTestTag("datasets_rollback_confirm")); settle(); shot("56-datasets-rollback-confirm-fixture-$s")
            rule.onNodeWithTag("datasets_rollback_confirm").performClick(); rule.awaitNode(hasTestTag("datasets_message"))
            choose(NeutralFixture.signedPackage(work, strangerSk, "3.0.0")); rule.awaitNode(hasTestTag("datasets_rejected_signature"))
            rule.onNodeWithTag("datasets_rejected_signature").performScrollTo(); settle(); shot("57-datasets-rejected-fixture-$s")
        } finally {
            FixtureApp.reset()
        }
    }

    private fun choose(file: File) {
        val uri = Uri.parse("content://sanad.test/${file.name}")
        org.robolectric.Shadows.shadowOf(app.contentResolver).registerInputStreamSupplier(uri, Supplier { file.inputStream() })
        picks.addLast(uri)
        rule.onNodeWithTag("datasets_choose").performScrollTo().performClick()
    }

    private fun fixtureApp(dark: Boolean) {
        val s = if (dark) "dark" else "light"
        val db = FixtureApp.install()
        try {
            val nav = start(dark)
            rule.awaitNode(hasTestTag("daily_record")); settle(); shot("11-home-fixture-$s")
            nav.top(LibraryRoute); rule.awaitNode(hasTestTag("collection_fx-a")); settle(); shot("12-library-fixture-$s")
            rule.runOnIdle { nav.navigate(CollectionRoute("fx-a")) }; rule.awaitNode(hasTestTag("chapter_1")); settle(); shot("13-collection-fixture-$s")
            rule.runOnIdle { nav.navigate(ChapterRoute(1)) }; rule.awaitNode(hasTestTag("record_fx-a:1")); settle(); shot("14-chapter-fixture-$s")
            rule.runOnIdle { nav.navigate(HadithRoute("fx-a:1")) }; rule.awaitNode(hasTestTag("hadith_text")); settle(); shot("15-record-fixture-$s")
            nav.top(SearchRoute); rule.awaitNode(hasTestTag("mode_exact_phrase"))
            rule.onNodeWithTag("mode_exact_phrase").performClick()
            rule.onNodeWithTag("search_field").performTextInput("الكتاب الجديد")
            rule.awaitNode(hasTestTag("results_count")); settle(); shot("16-search-results-fixture-$s")
            rule.onNodeWithTag("mode_all_words").performClick()
            rule.onNodeWithTag("search_field").performTextClearance()
            rule.onNodeWithTag("search_field").performTextInput("كتب")
            rule.awaitNode(hasTestTag("record_fx-b:2")); settle(); shot("17-search-ranked-fixture-$s")
            nav.top(VerificationRoute); rule.awaitNode(hasTestTag("verify_input"))
            verify(NeutralFixture.texts[0]); rule.awaitNode(hasTestTag("verify_result_strong_textual_match"))
            settle(); shot("21-verify-strong-fixture-$s")
            rule.onNodeWithTag("evidence_fx-a:1").performScrollTo(); settle(); shot("22-verify-strong-evidence-fixture-$s")
            rule.onNodeWithTag("verify_transparency").performScrollTo(); settle(); shot("23-verify-transparency-fixture-$s")
            verify("تفتح المكتبة العامة أبوابها في الصباح"); rule.awaitNode(hasTestTag("verify_result_partial_textual_match"))
            rule.onNodeWithTag("evidence_fx-a:2").performScrollTo(); settle(); shot("24-verify-partial-fixture-$s")
            verify("قطة صغيرة تلعب في الحديقة الخضراء قرب النافذة"); rule.awaitNode(hasTestTag("verify_result_no_result"))
            rule.onNodeWithTag("verify_result_no_result").performScrollTo(); settle(); shot("25-verify-none-fixture-$s")
            userFeatures(nav, s)
        } finally {
            db.close()
            FixtureApp.reset()
        }
    }

    /** Phase 4: saved records, groups, notes, recents, search history, reading settings, backup. */
    private fun userFeatures(nav: NavHostController, s: String) {
        val c = ApplicationProvider.getApplicationContext<SanadApplication>().container
        runBlocking {
            val user = c.userDataRepository
            user.save("fx-a:1", "مجموعة اختبار (أ) · رقم 1")
            val group = user.createGroup("للمراجعة")
            user.setGroups("fx-a:1", "مجموعة اختبار (أ) · رقم 1", setOf(group))
            user.setNote("fx-a:1", "ملاحظة تجريبية محايدة: أراجع هذا السجل لاحقًا.")
            user.save("fx-b:2", "مجموعة اختبار (ب) · رقم 2")
            // A saved key that is not in the installed dataset: kept and labelled, never deleted.
            user.save("gone:42", "مجموعة غير مثبتة · رقم 42")
            user.addSearch("كتب", com.sanad.hadith.domain.model.SearchMode.ALL_WORDS)
            user.addSearch("الكتاب الجديد", com.sanad.hadith.domain.model.SearchMode.EXACT_PHRASE)
        }
        rule.runOnIdle { nav.navigate(HadithRoute("fx-a:1")) }; rule.awaitNode(hasTestTag("note_card")); settle(); shot("31-record-saved-note-fixture-$s")
        rule.onNodeWithTag("action_note").performClick(); rule.awaitNode(hasTestTag("note_field")); settle(); shot("32-note-editor-fixture-$s")
        rule.onNodeWithTag("note_save").performClick(); rule.awaitNode(hasTestTag("action_groups"))
        rule.onNodeWithTag("action_groups").performClick(); rule.awaitNode(hasTestTag("group_option_1")); settle(); shot("33-groups-editor-fixture-$s")
        rule.onNodeWithTag("groups_save").performClick(); rule.awaitNode(hasTestTag("action_groups"))
        nav.top(BookmarksRoute); rule.awaitNode(hasTestTag("missing_gone:42")); settle(); shot("34-saved-fixture-$s")
        rule.onNodeWithTag("tab_notes").performClick(); rule.awaitNode(hasTestTag("note_fx-a:1")); settle(); shot("35-notes-fixture-$s")
        rule.onNodeWithTag("tab_recents").performClick(); rule.awaitNode(hasTestTag("recents_clear")); settle(); shot("36-recents-fixture-$s")
        rule.onNodeWithTag("tab_saved").performClick(); rule.awaitNode(hasTestTag("groups_manage"))
        rule.onNodeWithTag("groups_manage").performClick(); rule.awaitNode(hasTestTag("group_rename_1")); settle(); shot("37-manage-groups-fixture-$s")
        rule.onNodeWithTag("manage_done").performClick()
        nav.top(SearchRoute); rule.awaitNode(hasTestTag("search_field"))
        rule.onNodeWithTag("search_field").performTextClearance(); rule.awaitNode(hasTestTag("search_history")); settle(); shot("38-search-history-fixture-$s")
        rule.runOnIdle { nav.navigate(SettingsRoute) }; rule.awaitNode(hasTestTag("font_largest"))
        rule.onNodeWithTag("font_largest").performScrollTo().performClick()
        rule.onNodeWithTag("spacing_relaxed").performScrollTo().performClick()
        rule.onNodeWithTag("reading_preview").performScrollTo(); settle(); shot("39-settings-reading-fixture-$s")
        rule.onNodeWithTag("backup_restore").performScrollTo(); settle(); shot("40-settings-history-backup-fixture-$s")
        rule.runOnIdle { nav.navigate(HadithRoute("fx-a:2")) }; rule.awaitNode(hasTestTag("hadith_text")); settle(); shot("41-record-largest-text-fixture-$s")
        runBlocking {
            c.preferencesRepository.setFontScale(com.sanad.hadith.domain.model.FontScale.NORMAL)
            c.preferencesRepository.setLineSpacing(com.sanad.hadith.domain.model.LineSpacing.NORMAL)
        }
    }

    private fun verify(text: String) {
        rule.onNodeWithTag("verify_input").performScrollTo()
        rule.onNodeWithTag("verify_input").performTextClearance()
        rule.onNodeWithTag("verify_input").performTextInput(text)
        rule.onNodeWithTag("verify_button").performClick()
    }

    @Test fun emptyLight() = emptyApp(dark = false)
    @Test fun emptyDark() = emptyApp(dark = true)
    @Test fun fixtureLight() = fixtureApp(dark = false)
    @Test fun fixtureDark() = fixtureApp(dark = true)
    @Test fun datasetsLight() = datasets(dark = false)
    @Test fun datasetsDark() = datasets(dark = true)
}
