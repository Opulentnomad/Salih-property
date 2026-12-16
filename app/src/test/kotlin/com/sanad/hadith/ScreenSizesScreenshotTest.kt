package com.sanad.hadith

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.github.takahirom.roborazzi.captureRoboImage
import com.sanad.hadith.core.designsystem.theme.SanadTheme
import com.sanad.hadith.navigation.BookmarksRoute
import com.sanad.hadith.navigation.HadithRoute
import com.sanad.hadith.navigation.SearchRoute
import com.sanad.hadith.ui.SanadApp
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Phase 6 review images on other screen sizes and with large system fonts (NEUTRAL fixture data).
 * Output: docs/screenshots/phase6/sizes/
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenSizesScreenshotTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var nav: NavHostController

    @After fun tearDown() = FixtureApp.reset()

    @Test @Config(qualifiers = "ar-w320dp-h640dp-xhdpi") fun smallPhoneFont150() { RuntimeEnvironment.setFontScale(1.5f); scenes("small-phone-font-150") }
    @Test @Config(qualifiers = "ar-w393dp-h852dp-xxhdpi") fun phoneFont200() { RuntimeEnvironment.setFontScale(2.0f); scenes("phone-font-200") }
    @Test @Config(qualifiers = "ar-w852dp-h393dp-land-xxhdpi") fun phoneLandscape() = scenes("phone-landscape")
    @Test @Config(qualifiers = "ar-w800dp-h1280dp-mdpi") fun tablet() = scenes("tablet")

    private fun scenes(name: String) {
        val db = FixtureApp.install()
        try {
            rule.setContent {
                nav = rememberNavController()
                SanadTheme(darkTheme = false) { SanadApp(navController = nav) }
            }
            rule.awaitNode(hasTestTag("nav_home")); settle(); shot("$name-1-home")
            rule.runOnIdle { nav.navigate(HadithRoute("fx-a:1")) }; rule.awaitNode(hasTestTag("hadith_text")); settle(); shot("$name-2-record")
            top(SearchRoute); rule.awaitNode(hasTestTag("search_field"))
            rule.onNodeWithTag("search_field").performTextInput("كتب")
            rule.onNodeWithTag("search_field").performImeAction()
            rule.awaitNode(hasTestTag("results_count")); settle(); shot("$name-3-search-results")
            top(BookmarksRoute); rule.awaitNode(hasTestTag("tab_saved")); settle(); shot("$name-4-saved")
        } finally {
            db.close()
        }
    }

    private fun top(route: Any) = rule.runOnIdle {
        nav.navigate(route) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true }
    }

    private fun settle() {
        repeat(3) {
            rule.waitForIdle()
            rule.mainClock.advanceTimeBy(1_000)
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        }
        rule.waitForIdle()
    }

    private fun shot(name: String) = rule.onRoot().captureRoboImage("../docs/screenshots/phase6/sizes/$name.png")
}
