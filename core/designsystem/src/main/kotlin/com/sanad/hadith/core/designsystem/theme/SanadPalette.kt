package com.sanad.hadith.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * The ONLY place in the code base where colour values are defined.
 * (A unit test fails the build if a colour literal appears anywhere else.)
 */
object SanadPalette {
    // ---- Official approved palette — do not change ----
    val ForestGreen = Color(0xFF153D32)
    val DeepGreen = Color(0xFF245747)
    val WarmIvory = Color(0xFFEDE8DA)
    val AntiqueGold = Color(0xFFC5A66B)
    val Charcoal = Color(0xFF252B28)

    // ---- Approved accessible variant (owner decision, Phase 1) ----
    /** Darker gold for text and small meaningful icons on light backgrounds (5.07:1 on Ivory). Not a logo colour. */
    val GoldOnLight = Color(0xFF7A5C24)

    // ---- Derived neutral shades documented in docs/BRAND_GUIDELINES.md ----
    /** Dark-mode page background, slightly deeper than Charcoal so Charcoal can be the card surface. */
    val DarkBackground = Color(0xFF1E2321)
    /** Deep-green surface for dark mode (navigation bar, selected states). */
    val DarkSurfaceGreen = Color(0xFF1C3A30)
    /** Light-mode card surface, a touch lighter than Warm Ivory. */
    val LightSurface = Color(0xFFF6F2E8)
    /** Borders and dividers. */
    val Outline = Color(0xFF5C6660)
}
