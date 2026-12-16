package com.sanad.hadith.feature.licenses

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import com.sanad.hadith.R
import com.sanad.hadith.core.designsystem.component.SanadCard
import com.sanad.hadith.core.designsystem.theme.LocalSanadTypography
import com.sanad.hadith.core.designsystem.theme.SanadSpacing
import com.sanad.hadith.ui.BackButton
import com.sanad.hadith.ui.ScreenFrame
import com.sanad.hadith.ui.ScreenTitle
import com.sanad.hadith.core.designsystem.R as DsR

/** Third-party software and fonts inside the app, each with its full licence text (app assets). */
enum class OpenSourceItem(val title: String, @StringRes val usedFor: Int, val licence: String, val asset: String) {
    IBM_PLEX("IBM Plex Sans Arabic", R.string.licence_used_font_ui, "SIL Open Font License 1.1", "ofl-ibm-plex-sans-arabic.txt"),
    NOTO_NASKH("Noto Naskh Arabic", R.string.licence_used_font_text, "SIL Open Font License 1.1", "ofl-noto-naskh-arabic.txt"),
    INTER("Inter", R.string.licence_used_font_latin, "SIL Open Font License 1.1", "ofl-inter.txt"),
    BOUNCY_CASTLE("Bouncy Castle (bcprov) 1.87", R.string.licence_used_signature, "MIT License", "bouncycastle-mit.txt"),
    APACHE(
        "AndroidX · Jetpack Compose · Material 3 · Room · DataStore · Navigation · Kotlin · kotlinx.coroutines · kotlinx.serialization · Material Symbols",
        R.string.licence_used_platform, "Apache License 2.0", "apache-2.0.txt",
    ),
}

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    ScreenFrame(title = { ScreenTitle(stringResource(R.string.licences_title)) }, navigationIcon = { BackButton(onBack) }) {
        Text(stringResource(R.string.licences_intro), style = MaterialTheme.typography.bodyMedium)
        OpenSourceItem.entries.forEach { LicenceCard(it) }
    }
}

@Composable
private fun LicenceCard(item: OpenSourceItem) {
    var open by rememberSaveable(item.name) { mutableStateOf(false) }
    val context = LocalContext.current
    val text = remember(item, open) {
        if (open) runCatching { context.assets.open("licenses/${item.asset}").bufferedReader().use { it.readText() } }.getOrNull() else null
    }
    val state = stringResource(if (open) R.string.licence_state_open else R.string.licence_state_closed)
    SanadCard(
        Modifier.fillMaxWidth().testTag("licence_${item.name.lowercase()}").semantics { stateDescription = state },
        onClick = { open = !open },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SanadSpacing.xxs)) {
                Latin(item.title, MaterialTheme.typography.titleSmall.copy(fontFamily = LocalSanadTypography.current.latinLabel.fontFamily))
                Text(stringResource(item.usedFor), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Latin(item.licence, LocalSanadTypography.current.latinLabel.copy(color = MaterialTheme.colorScheme.primary))
            }
            Icon(
                painterResource(DsR.drawable.ic_chevron_forward), contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.rotate(if (open) 90f else 0f),
            )
        }
        if (open) {
            val body = text ?: stringResource(R.string.licence_missing)
            // Licence texts are English: shown left-to-right, selectable.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                SelectionContainer {
                    Text(body, style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth().testTag("licence_text_${item.name.lowercase()}"))
                }
            }
        }
    }
}

@Composable
private fun Latin(value: String, style: androidx.compose.ui.text.TextStyle) {
    Text("\u2066$value\u2069", style = style)
}
