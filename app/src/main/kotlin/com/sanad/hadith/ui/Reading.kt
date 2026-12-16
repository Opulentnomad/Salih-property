package com.sanad.hadith.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.TextStyle
import com.sanad.hadith.core.designsystem.theme.LocalSanadTypography
import com.sanad.hadith.domain.model.ReadingSettings

/** The user's reading settings (text size, line spacing), provided at the app root. */
val LocalReadingSettings = compositionLocalOf { ReadingSettings() }

/** Style for record text: the reading typeface with the user's size and line spacing applied. */
@Composable
fun readingStyle(compact: Boolean = false): TextStyle {
    val r = LocalReadingSettings.current
    val base = LocalSanadTypography.current.hadithBody
    val sized = if (compact) {
        base.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize * 1.1f, lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.4f)
    } else base
    return sized.copy(
        fontSize = sized.fontSize * r.fontScale.factor,
        lineHeight = sized.lineHeight * (r.fontScale.factor * r.lineSpacing.factor),
    )
}
