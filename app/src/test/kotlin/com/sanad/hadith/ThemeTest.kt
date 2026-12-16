package com.sanad.hadith

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import com.sanad.hadith.core.designsystem.theme.SanadPalette
import com.sanad.hadith.core.designsystem.theme.SanadTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ThemeTest {
    @get:Rule
    val rule = createComposeRule()

    private fun backgroundFor(dark: Boolean): Pair<Color, Color> {
        var bg = Color.Unspecified
        var fg = Color.Unspecified
        rule.setContent {
            SanadTheme(darkTheme = dark) {
                bg = MaterialTheme.colorScheme.background
                fg = MaterialTheme.colorScheme.onBackground
            }
        }
        rule.waitForIdle()
        return bg to fg
    }

    @Test
    fun lightThemeIsWarmIvoryWithCharcoalText() {
        assertEquals(SanadPalette.WarmIvory to SanadPalette.Charcoal, backgroundFor(dark = false))
    }

    @Test
    fun darkThemeIsDarkWithIvoryText() {
        assertEquals(SanadPalette.DarkBackground to SanadPalette.WarmIvory, backgroundFor(dark = true))
    }
}
