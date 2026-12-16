package com.sanad.hadith.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.sanad.hadith.domain.model.ThemeMode

/** True when the dark SANAD palette is active (used e.g. to pick the logo variant). */
val LocalSanadDarkTheme = staticCompositionLocalOf { false }

@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * The SANAD theme. Dynamic (wallpaper-based) colour is intentionally NOT used:
 * the approved brand palette must look the same on every device.
 */
@Composable
fun SanadTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalSanadDarkTheme provides darkTheme,
        LocalSanadTypography provides SanadExtendedTypography(),
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) SanadDarkColorScheme else SanadLightColorScheme,
            typography = SanadTypography,
            shapes = SanadShapes,
            content = content,
        )
    }
}
