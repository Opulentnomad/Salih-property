package com.sanad.hadith

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.sanad.hadith.core.designsystem.theme.SanadTheme
import com.sanad.hadith.feature.licenses.OpenSourceItem
import com.sanad.hadith.navigation.SettingsRoute
import com.sanad.hadith.ui.SanadApp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Every bundled font and library is credited in the app, with its full licence text. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ar-w393dp-h852dp-xxhdpi")
class LicencesTest {
    @get:Rule val rule = createComposeRule()

    @Test fun everyLicenceTextIsShippedAndComplete() {
        for (item in OpenSourceItem.entries) {
            val f = File("src/main/assets/licenses/${item.asset}")
            assertTrue("missing ${f.name}", f.isFile && f.length() > 500)
        }
        val bc = File("src/main/assets/licenses/bouncycastle-mit.txt").readText()
        assertTrue(bc.contains("The Legion of the Bouncy Castle Inc.") && bc.contains("Permission is hereby granted"))
        assertTrue(File("src/main/assets/licenses/apache-2.0.txt").readText().contains("Apache License"))
        // Each font file in the app is covered by its own OFL text.
        val fonts = File("../core/designsystem/src/main/res/font").listFiles().orEmpty().map { it.name }
        val families = mapOf("ibm_plex_sans_arabic" to OpenSourceItem.IBM_PLEX, "noto_naskh_arabic" to OpenSourceItem.NOTO_NASKH, "inter" to OpenSourceItem.INTER)
        for (font in fonts) assertTrue("font $font has no licence entry", families.keys.any { font.startsWith(it) })
        for ((_, item) in families) assertTrue(File("src/main/assets/licenses/${item.asset}").readText().contains("SIL Open Font License, Version 1.1"))
    }

    @Test fun settingsOpensTheLicencesAndShowsTheFullText() {
        lateinit var nav: NavHostController
        rule.setContent {
            nav = rememberNavController()
            SanadTheme(darkTheme = false) { SanadApp(navController = nav) }
        }
        rule.awaitNode(hasTestTag("nav_home"))
        rule.runOnIdle { nav.navigate(SettingsRoute) }
        rule.awaitNode(hasTestTag("settings_licences"))
        rule.onNodeWithTag("settings_licences").performScrollTo().performClick()
        rule.awaitNode(hasTestTag("licence_bouncy_castle"))
        rule.onNodeWithTag("licence_bouncy_castle").performScrollTo().performClick()
        rule.awaitNode(hasTestTag("licence_text_bouncy_castle"))
        val shown = rule.onNodeWithTag("licence_text_bouncy_castle", useUnmergedTree = true).fetchSemanticsNode()
            .config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.Text) { null }?.joinToString { t -> t.text }.orEmpty()
        assertTrue(shown, shown.contains("The Legion of the Bouncy Castle Inc."))
    }
}
