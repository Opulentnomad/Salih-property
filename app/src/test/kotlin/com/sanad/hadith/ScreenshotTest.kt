package com.sanad.hadith

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.github.takahirom.roborazzi.captureRoboImage
import com.sanad.hadith.core.designsystem.theme.SanadTheme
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
 * Output:    docs/screenshots/phase2/
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-w393dp-h852dp-xxhdpi")
class ScreenshotTest {
    @get:Rule
    val rule = createComposeRule()

    private val dir = "../docs/screenshots/phase2"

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
            SanadTheme(darkTheme = dark) { SanadApp(navController = nav) }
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
        } finally {
            db.close()
            FixtureApp.reset()
        }
    }

    @Test fun emptyLight() = emptyApp(dark = false)
    @Test fun emptyDark() = emptyApp(dark = true)
    @Test fun fixtureLight() = fixtureApp(dark = false)
    @Test fun fixtureDark() = fixtureApp(dark = true)
}
