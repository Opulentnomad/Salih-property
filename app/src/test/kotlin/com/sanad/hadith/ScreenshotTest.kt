package com.sanad.hadith

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.github.takahirom.roborazzi.captureRoboImage
import com.sanad.hadith.core.designsystem.theme.SanadTheme
import com.sanad.hadith.navigation.BookmarksRoute
import com.sanad.hadith.navigation.LibraryRoute
import com.sanad.hadith.navigation.SearchRoute
import com.sanad.hadith.navigation.SettingsRoute
import com.sanad.hadith.navigation.VerificationRoute
import com.sanad.hadith.ui.SanadApp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.RobolectricTestRunner

/**
 * Renders the real screens (Arabic, RTL, phone size 393x852dp) to PNG files for review.
 * Navigation is driven programmatically so tap ripples do not appear in the images
 * (tap navigation itself is covered by AppNavigationTest).
 *
 * Run with:  ./gradlew :app:recordRoborazziDebug --tests "com.sanad.hadith.ScreenshotTest"
 * Output:    docs/screenshots/phase1/
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-w393dp-h852dp-xxhdpi")
class ScreenshotTest {
    @get:Rule
    val rule = createComposeRule()

    private fun settle() {
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(2_000)
        rule.waitForIdle()
    }

    private fun captureAll(dark: Boolean) {
        val suffix = if (dark) "dark" else "light"
        lateinit var nav: NavHostController
        rule.setContent {
            nav = rememberNavController()
            SanadTheme(darkTheme = dark) { SanadApp(navController = nav) }
        }
        settle()
        rule.onRoot().captureRoboImage("../docs/screenshots/phase1/01-home-$suffix.png")
        val screens = listOf(
            "02-library" to LibraryRoute, "03-search" to SearchRoute,
            "04-verification" to VerificationRoute, "05-bookmarks" to BookmarksRoute,
        )
        for ((name, route) in screens) {
            rule.runOnIdle {
                nav.navigate(route) {
                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
            settle()
            rule.onRoot().captureRoboImage("../docs/screenshots/phase1/$name-$suffix.png")
        }
        rule.runOnIdle { nav.navigate(SettingsRoute) }
        settle()
        rule.onRoot().captureRoboImage("../docs/screenshots/phase1/06-settings-$suffix.png")
    }

    @Test
    fun lightTheme() = captureAll(dark = false)

    @Test
    fun darkTheme() = captureAll(dark = true)
}
