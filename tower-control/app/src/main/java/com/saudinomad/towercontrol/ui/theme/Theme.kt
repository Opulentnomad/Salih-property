package com.saudinomad.towercontrol.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Night-radar palette. Gold matches the app icon. */
object Tc {
    val Navy = Color(0xFF0A1128)
    val NavyDeep = Color(0xFF060B1C)
    val Panel = Color(0xFF111C3D)
    val PanelHigh = Color(0xFF172750)
    val Line = Color(0xFF243A72)
    val Teal = Color(0xFF2EC4B6)
    val TealDim = Color(0xFF1B7F78)
    val Green = Color(0xFF3DDC97)
    val Amber = Color(0xFFFFB627)
    val Red = Color(0xFFFF5A5F)
    val Gold = Color(0xFFF4B942)
    val GoldDark = Color(0xFFC8861A)
    val Text = Color(0xFFE8F1FF)
    val Muted = Color(0xFF8FA3C7)
    val Asphalt = Color(0xFF2A3352)
    val Aircraft = Color(0xFFEAF6FF)

    val Mono = FontFamily.Monospace
}

private val scheme = darkColorScheme(
    primary = Tc.Gold,
    onPrimary = Tc.Navy,
    secondary = Tc.Teal,
    onSecondary = Tc.Navy,
    background = Tc.Navy,
    onBackground = Tc.Text,
    surface = Tc.Panel,
    onSurface = Tc.Text,
    surfaceVariant = Tc.PanelHigh,
    onSurfaceVariant = Tc.Muted,
    error = Tc.Red,
    outline = Tc.Line,
)

private val typography = Typography(
    displaySmall = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Tc.Gold),
    headlineSmall = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun TowerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography) {
        // Screens draw on plain dark boxes (no Surface), so set the default text colour here.
        CompositionLocalProvider(LocalContentColor provides Tc.Text, content = content)
    }
}
