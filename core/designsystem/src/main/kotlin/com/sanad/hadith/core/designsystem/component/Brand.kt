package com.sanad.hadith.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sanad.hadith.core.designsystem.R
import com.sanad.hadith.core.designsystem.theme.LocalSanadDarkTheme

/**
 * The SANAD symbol (generated from branding/sanad-symbol-master.svg).
 * Light backgrounds: Forest Green book; dark backgrounds: Ivory book. Nodes are always Antique Gold.
 */
@Composable
fun SanadSymbol(modifier: Modifier = Modifier, size: Dp = 48.dp, contentDescription: String? = null) {
    val res = if (LocalSanadDarkTheme.current) R.drawable.sanad_symbol_on_dark else R.drawable.sanad_symbol
    Image(
        painter = painterResource(res),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
    )
}

/** Arabic wordmark "سند" (outlined from IBM Plex Sans Arabic Bold), tinted with the theme's primary colour. */
@Composable
fun SanadWordmark(modifier: Modifier = Modifier, height: Dp = 28.dp) {
    Image(
        painter = painterResource(R.drawable.sanad_wordmark_ar),
        contentDescription = null,
        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary),
        modifier = modifier.height(height),
    )
}

/**
 * Primary horizontal logo: symbol + Arabic wordmark. No tagline, ever.
 * The lockup is artwork, not text: the symbol is always on the LEFT of the word (as on the
 * approved brand board), whatever the layout direction.
 */
@Composable
fun SanadLogoHorizontal(modifier: Modifier = Modifier, symbolSize: Dp = 40.dp, accessibilityLabel: String) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier.semantics(mergeDescendants = true) { contentDescription = accessibilityLabel },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SanadSymbol(size = symbolSize)
            SanadWordmark(height = symbolSize * 0.55f)
        }
    }
}
