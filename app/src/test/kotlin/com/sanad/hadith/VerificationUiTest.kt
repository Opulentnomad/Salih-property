package com.sanad.hadith

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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

/** Verification and ranked-search screens on the NEUTRAL fixture dataset (not Hadith). */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ar-w393dp-h852dp-xxhdpi")
class VerificationUiTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var db: ContentDatabase
    private fun str(id: Int, vararg args: Any) = ApplicationProvider.getApplicationContext<SanadApplication>().getString(id, *args)

    @Before fun setUp() {
        db = FixtureApp.install()
        rule.setContent { SanadTheme(darkTheme = false) { SanadApp() } }
        rule.awaitNode(hasTestTag("nav_verification"))
        rule.onNodeWithTag("nav_verification").performClick()
        rule.awaitNode(hasTestTag("verify_input"))
    }

    @After fun tearDown() { db.close(); FixtureApp.reset() }

    private fun verify(text: String) {
        rule.onNodeWithTag("verify_input").performTextClearance()
        rule.onNodeWithTag("verify_input").performTextInput(text)
        rule.onNodeWithTag("verify_button").performClick()
    }

    @Test fun strongMatchShowsEvidenceTransparencyAndNoInventedGrading() {
        verify(NeutralFixture.texts[0])
        rule.awaitNode(hasTestTag("verify_result_strong_textual_match"))
        rule.awaitNode(hasTestTag("evidence_fx-a:1"))
        rule.onNodeWithTag("evidence_gradings_none").performScrollTo()
        rule.onNodeWithTag("verify_transparency").performScrollTo()
    }

    @Test fun partialMatchHighlightsThePassage() {
        verify("تفتح المكتبة العامة أبوابها في الصباح")
        rule.awaitNode(hasTestTag("verify_result_partial_textual_match"))
        rule.onNodeWithTag("passage_fx-a:2").assertTextEquals("تفتحُ المكتبةُ العامةُ أبوابَها في الصباح")
    }

    @Test fun noResultUsesTheSpecifiedWording() {
        verify("قطة صغيرة تلعب في الحديقة الخضراء قرب النافذة")
        rule.awaitNode(hasTestTag("verify_result_no_result"))
        rule.onNodeWithTag("verify_none_title").assertTextEquals(str(R.string.verify_none_title))
        rule.onNodeWithTag("verify_none_body").assertTextEquals(str(R.string.verify_none_body))
    }

    @Test fun searchLabelsExactAndApproximateResults() {
        rule.onNodeWithTag("nav_search").performClick()
        rule.awaitNode(hasTestTag("search_field"))
        rule.onNodeWithTag("search_field").performTextInput("كتب")
        rule.awaitNode(hasTestTag("record_fx-b:2"))
        rule.awaitNode(hasText(str(R.string.search_kind_exact)))
        rule.awaitNode(hasText(str(R.string.search_kind_approximate)))
    }
}
