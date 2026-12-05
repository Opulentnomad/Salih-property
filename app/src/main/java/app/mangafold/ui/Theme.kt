package app.mangafold.ui

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import app.mangafold.MangaFoldApp
import app.mangafold.data.AppSettings
import app.mangafold.data.ThemeMode
import java.util.Locale

private val FallbackLight = lightColorScheme(
    primary = Color(0xFF8E2DE2), onPrimary = Color.White,
    secondary = Color(0xFF6A4C93), tertiary = Color(0xFFE84393),
)
private val FallbackDark = darkColorScheme(
    primary = Color(0xFFD0A9FF), onPrimary = Color(0xFF3A0070),
    secondary = Color(0xFFCDB8EE), tertiary = Color(0xFFFFB0D0),
)

@Composable
fun MangaFoldTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val settings by (ctx.applicationContext as MangaFoldApp).settings.settings.collectAsState(initial = AppSettings())
    val dark = when (settings.theme) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val dynamic = settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var scheme = when {
        dynamic && dark -> dynamicDarkColorScheme(ctx)
        dynamic -> dynamicLightColorScheme(ctx)
        dark -> FallbackDark
        else -> FallbackLight
    }
    if (dark && settings.oledDark) {
        // true black for OLED panels; containers lifted slightly so cards stay distinguishable
        scheme = scheme.copy(
            background = Color.Black, surface = Color.Black,
            surfaceContainerLowest = Color.Black, surfaceContainerLow = Color(0xFF0B0B0B),
            surfaceContainer = Color(0xFF111111), surfaceContainerHigh = Color(0xFF181818), surfaceContainerHighest = Color(0xFF202020),
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}


/** Applies the in-app language choice ("ar" / "en"; anything else follows the system). */
fun localized(base: Context): Context {
    val lang = base.getSharedPreferences("boot", Context.MODE_PRIVATE).getString("lang", "system")
    if (lang != "ar" && lang != "en") return base
    val locale = Locale(lang)
    Locale.setDefault(locale)
    val cfg = Configuration(base.resources.configuration)
    cfg.setLocale(locale)
    cfg.setLayoutDirection(locale)
    return base.createConfigurationContext(cfg)
}
