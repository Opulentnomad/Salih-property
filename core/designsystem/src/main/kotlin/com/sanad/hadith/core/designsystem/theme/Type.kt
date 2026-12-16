package com.sanad.hadith.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.sanad.hadith.core.designsystem.R

/** IBM Plex Sans Arabic — interface text. Bundled locally (SIL OFL 1.1). */
val PlexSansArabic = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
)

/** Noto Naskh Arabic — Hadith reading and long Arabic passages (SIL OFL 1.1). */
val NotoNaskhArabic = FontFamily(
    Font(R.font.noto_naskh_arabic_regular, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic_bold, FontWeight.Bold),
)

/** Inter — Latin text, technical labels and numbers (SIL OFL 1.1). */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)

private fun plex(weight: FontWeight, size: Int, line: Int) =
    TextStyle(fontFamily = PlexSansArabic, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

/** Type scale from docs/BRAND_GUIDELINES.md §3. Sizes are in sp so Android font scaling is respected. */
val SanadTypography = Typography(
    displaySmall = plex(FontWeight.SemiBold, 32, 44),
    headlineMedium = plex(FontWeight.SemiBold, 26, 36),
    headlineSmall = plex(FontWeight.SemiBold, 24, 34),
    titleLarge = plex(FontWeight.SemiBold, 20, 30),
    titleMedium = plex(FontWeight.Medium, 18, 28),
    titleSmall = plex(FontWeight.Medium, 16, 24),
    bodyLarge = plex(FontWeight.Normal, 16, 26),
    bodyMedium = plex(FontWeight.Normal, 14, 22),
    bodySmall = plex(FontWeight.Normal, 12, 18),
    labelLarge = plex(FontWeight.Medium, 14, 20),
    labelMedium = plex(FontWeight.Medium, 12, 18),
    labelSmall = plex(FontWeight.Medium, 11, 16),
)

/** Styles that Material 3 has no role for. */
@Immutable
data class SanadExtendedTypography(
    /** Hadith reading text. Default 22sp with generous line height for tashkeel; user-adjustable in Phase 4. */
    val hadithBody: TextStyle = TextStyle(fontFamily = NotoNaskhArabic, fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 40.sp),
    val reference: TextStyle = plex(FontWeight.Normal, 14, 22),
    val latinLabel: TextStyle = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
)

val LocalSanadTypography = staticCompositionLocalOf { SanadExtendedTypography() }
