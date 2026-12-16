package com.sanad.hadith

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.sanad.hadith.core.designsystem.theme.SanadTheme
import com.sanad.hadith.navigation.BookmarksRoute
import com.sanad.hadith.navigation.ChapterRoute
import com.sanad.hadith.navigation.CollectionRoute
import com.sanad.hadith.navigation.DatasetsRoute
import com.sanad.hadith.navigation.HadithRoute
import com.sanad.hadith.navigation.HomeRoute
import com.sanad.hadith.navigation.LibraryRoute
import com.sanad.hadith.navigation.LicensesRoute
import com.sanad.hadith.navigation.SearchRoute
import com.sanad.hadith.navigation.SettingsRoute
import com.sanad.hadith.navigation.VerificationRoute
import com.sanad.hadith.ui.SanadApp
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Phase 6: every screen (filled with the NEUTRAL fixture) on several screen sizes and with the
 * largest system font, checked automatically for what TalkBack and touch users need:
 *  - every tappable element has a spoken name (text or description);
 *  - every tappable element is at least 48 x 48 dp;
 *  - nothing is laid out beyond the screen's width (outside horizontal scrolling rows);
 *  - no text is cut off, except where a short preview is cut on purpose (listed in [PREVIEW_TAGS]);
 *  - no word is split across two lines;
 *  - every screen has a heading.
 * This does not replace a real TalkBack walk-through on a phone (docs/MANUAL_TEST_CHECKLIST.md).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real text measurement, as in the screenshots
class ScreenSizesAndAccessibilityTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var nav: NavHostController
    private val problems = mutableListOf<String>()
    private var step = "start"

    @After fun tearDown() = FixtureApp.reset()

    @Test @Config(qualifiers = "ar-w320dp-h568dp-mdpi") fun smallPhone() = walk()
    @Test @Config(qualifiers = "ar-w393dp-h852dp-xxhdpi") fun normalPhoneLargestFont() { RuntimeEnvironment.setFontScale(2.0f); walk() }
    @Test @Config(qualifiers = "ar-w320dp-h568dp-mdpi") fun smallPhoneLargeFont() { RuntimeEnvironment.setFontScale(1.5f); walk() }
    @Test @Config(qualifiers = "ar-w852dp-h393dp-land-xxhdpi") fun phoneLandscape() = walk()
    @Test @Config(qualifiers = "ar-w800dp-h1280dp-xhdpi") fun tablet() = walk()
    @Test @Config(qualifiers = "ar-w1280dp-h800dp-land-xhdpi") fun tabletLandscape() = walk()

    private fun walk() {
        val db = FixtureApp.install()
        try {
            rule.setContent {
                nav = rememberNavController()
                SanadTheme(darkTheme = false) { SanadApp(navController = nav) }
            }
            step = "home"; rule.awaitNode(hasTestTag("nav_home")); audit("home")
            top(LibraryRoute); rule.awaitNode(hasTestTag("collection_fx-a")); audit("library")
            go(CollectionRoute("fx-a")); rule.awaitNode(hasTestTag("chapter_1")); audit("collection")
            go(ChapterRoute(1)); rule.awaitNode(hasTestTag("record_fx-a:1")); audit("chapter")
            go(HadithRoute("fx-a:1")); rule.awaitNode(hasTestTag("hadith_text")); audit("record")
            top(SearchRoute); rule.awaitNode(hasTestTag("search_field")); audit("search-empty")
            rule.onNodeWithTag("search_field").performTextInput("كتب")
            rule.onNodeWithTag("search_field").performImeAction()
            rule.awaitNode(hasTestTag("results_count")); rule.onNodeWithTag("results_count").assertIsDisplayed(); audit("search-results")
            top(VerificationRoute); rule.awaitNode(hasTestTag("verify_input")); audit("verification")
            rule.onNodeWithTag("verify_input").performScrollTo().performTextInput("قطة صغيرة تلعب في الحديقة الخضراء قرب النافذة")
            rule.onNodeWithTag("verify_button").performScrollTo().performClick()
            rule.awaitNode(hasTestTag("verify_result_no_result")); audit("verification-result")
            top(BookmarksRoute); rule.awaitNode(hasTestTag("tab_saved")); audit("saved")
            go(SettingsRoute); rule.awaitNode(hasTestTag("settings_datasets")); audit("settings")
            go(DatasetsRoute); rule.awaitNode(hasTestTag("datasets_choose")); audit("datasets")
            go(LicensesRoute); rule.awaitNode(hasTestTag("licence_apache"))
            rule.onNodeWithTag("licence_apache").performScrollTo().performClick(); audit("licences")
            top(HomeRoute)
        } catch (e: AssertionError) {
            val tree = runCatching { rule.onRoot().printToString(maxDepth = 30) }.getOrDefault("")
            throw AssertionError("stopped at $step: ${e.message}\n$tree", e)
        } finally {
            db.close()
        }
        assertTrue("Problems found:\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    private fun go(route: Any) = rule.runOnIdle { nav.navigate(route) }
    private fun top(route: Any) = rule.runOnIdle {
        nav.navigate(route) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true }
    }

    private fun audit(screen: String) {
        step = "after $screen"
        rule.waitForIdle()
        val root = rule.onRoot().fetchSemanticsNode()
        val minTouch = with(rule.density) { 48.dp.roundToPx() } - 1
        val width = root.size.width
        val all = rule.onAllNodes(SemanticsMatcher("any") { true }).fetchSemanticsNodes()
        if (all.none { it.config.contains(SemanticsProperties.Heading) }) problems += "$screen: no heading"
        for (n in all) {
            val c = n.config
            val what = "$screen: ${describe(n)}"
            if (c.contains(SemanticsActions.OnClick) && !c.contains(SemanticsProperties.Disabled)) {
                if (label(n).isBlank()) problems += "$what is tappable but has no spoken name"
                // Touch bounds include the area Compose adds around small controls (minimum touch target).
                // Off-screen nodes are checked when scrolled into view; clipped ones by their full size.
                val t = n.touchBoundsInRoot
                if (n.boundsInRoot.width > 0f && n.boundsInRoot.height > 0f) {
                    val w = maxOf(t.width, n.size.width.toFloat())
                    val h = maxOf(t.height, n.size.height.toFloat())
                    if (w < minTouch || h < minTouch) problems += "$what touch target ${w}x${h} px < 48dp"
                }
            }
            if (!insideHorizontalScroll(n)) {
                val x = n.positionInRoot.x
                if (x < -1f || x + n.size.width > width + 1f) problems += "$what is outside the screen width (x=$x, w=${n.size.width}, screen=$width)"
            }
        }
        // Clipped text: ask each text node for its layout.
        val texts = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()
        for (n in texts) {
            val tag = generateSequence(n) { it.parent }.firstNotNullOfOrNull { it.config.getOrNull(SemanticsProperties.TestTag) }
            if (tag != null && PREVIEW_TAGS.any { tag.startsWith(it) }) continue
            val out = mutableListOf<TextLayoutResult>()
            n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(out)
            val r = out.firstOrNull() ?: continue
            // Cut off = the text needed more lines than it is allowed to show.
            if (r.multiParagraph.didExceedMaxLines) problems += "$screen: text cut off: \"${r.layoutInput.text.text.take(40)}\" (tag=$tag)"
            // An Arabic word split across two lines (a line ends between two Arabic letters) is hard to read.
            // Long Latin tokens (fingerprints, URLs in licence texts) cannot fit and may break.
            val t = r.layoutInput.text.text
            for (line in 0 until r.lineCount - 1) {
                val end = r.getLineEnd(line)
                if (end in 1 until t.length && t[end - 1].isArabicLetter() && t[end].isArabicLetter()) {
                    problems += "$screen: word split across lines: \"${t.take(40)}\" (tag=$tag)"
                    break
                }
            }
        }
    }

    private fun Char.isArabicLetter() = this in '\u0620'..'\u064A' || this in '\u066E'..'\u06D3'

    private fun label(n: SemanticsNode): String {
        val c = n.config
        return listOfNotNull(
            c.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(),
            c.getOrNull(SemanticsProperties.Text)?.joinToString { it.text },
            c.getOrNull(SemanticsProperties.EditableText)?.text,
            c.getOrNull(SemanticsProperties.StateDescription),
        ).joinToString(" ")
    }

    private fun insideHorizontalScroll(n: SemanticsNode) =
        generateSequence(n.parent) { it.parent }.any { it.config.contains(SemanticsProperties.HorizontalScrollAxisRange) }

    private fun describe(n: SemanticsNode) =
        (n.config.getOrNull(SemanticsProperties.TestTag) ?: label(n).take(40).ifBlank { "node#${n.id}" })

    private val Int.dp get() = androidx.compose.ui.unit.Dp(this.toFloat())

    companion object {
        /** Short previews that are cut on purpose (the full text is one tap away). */
        val PREVIEW_TAGS = listOf("daily_record", "record_")
    }
}
