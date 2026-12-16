package com.sanad.hadith.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.sanad.hadith.core.designsystem.theme.Contrast
import com.sanad.hadith.core.designsystem.theme.SanadDarkColorScheme
import com.sanad.hadith.core.designsystem.theme.SanadLightColorScheme
import com.sanad.hadith.core.designsystem.theme.SanadPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteTest {
    private fun hex(c: Color) = "#%06X".format(c.toArgb() and 0xFFFFFF)

    @Test
    fun officialPaletteIsExactlyTheApprovedValues() {
        assertEquals("#153D32", hex(SanadPalette.ForestGreen))
        assertEquals("#245747", hex(SanadPalette.DeepGreen))
        assertEquals("#EDE8DA", hex(SanadPalette.WarmIvory))
        assertEquals("#C5A66B", hex(SanadPalette.AntiqueGold))
        assertEquals("#252B28", hex(SanadPalette.Charcoal))
        assertEquals("#7A5C24", hex(SanadPalette.GoldOnLight))
    }

    @Test
    fun lightThemeUsesIvoryBackgroundAndCharcoalText() {
        assertEquals(SanadPalette.WarmIvory, SanadLightColorScheme.background)
        assertEquals(SanadPalette.Charcoal, SanadLightColorScheme.onBackground)
        assertEquals(SanadPalette.ForestGreen, SanadLightColorScheme.primary)
    }

    @Test
    fun darkThemeUsesIvoryText() {
        assertEquals(SanadPalette.WarmIvory, SanadDarkColorScheme.onBackground)
    }

    private fun assertAA(name: String, fg: Color, bg: Color, min: Double = 4.5) {
        val r = Contrast.ratio(fg, bg)
        assertTrue("$name contrast %.2f < $min".format(r), r >= min)
    }

    @Test
    fun textColourPairsMeetWcagAA() {
        for ((label, s) in listOf("light" to SanadLightColorScheme, "dark" to SanadDarkColorScheme)) {
            assertAA("$label onBackground", s.onBackground, s.background)
            assertAA("$label onSurface/container", s.onSurface, s.surfaceContainerLow)
            assertAA("$label onSurfaceVariant", s.onSurfaceVariant, s.surfaceContainerLow)
            assertAA("$label onPrimary", s.onPrimary, s.primary)
            assertAA("$label onSecondaryContainer", s.onSecondaryContainer, s.secondaryContainer)
            assertAA("$label tertiary on surface", s.tertiary, s.surfaceContainerLow)
            assertAA("$label primary on background", s.primary, s.background)
        }
    }

    @Test
    fun goldOnIvoryIsNotUsedForText() {
        // Documented: Antique Gold on Ivory is 1.90:1 — decorative only. The accessible variant passes AA.
        assertTrue(Contrast.ratio(SanadPalette.AntiqueGold, SanadPalette.WarmIvory) < 3.0)
        assertTrue(Contrast.ratio(SanadPalette.GoldOnLight, SanadPalette.WarmIvory) >= 4.5)
    }
}
