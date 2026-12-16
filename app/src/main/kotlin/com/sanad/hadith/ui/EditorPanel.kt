package com.sanad.hadith.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.sanad.hadith.R
import com.sanad.hadith.core.designsystem.theme.SanadSpacing
import com.sanad.hadith.core.designsystem.R as DsR

/**
 * Shows [content] and, while [editor] is not null, an editor panel on top of it.
 *
 * Editors with text fields are drawn in the screen's own window (not a separate dialog window):
 * the screen underneath keeps its scroll position and is hidden from TalkBack while the editor is open.
 */
@Composable
fun EditorHost(editor: (@Composable () -> Unit)?, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Box(if (editor != null) Modifier.fillMaxSize().clearAndSetSemantics {} else Modifier.fillMaxSize()) { content() }
        editor?.invoke()
    }
}

/** A full-screen editor: close button, title, a confirm button, then the editor's fields. Back closes it. */
@Composable
fun EditorPanel(
    title: String,
    onClose: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    confirmEnabled: Boolean = true,
    confirmTag: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(onBack = onClose)
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().imePadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = SanadSpacing.xxs, vertical = SanadSpacing.xxs), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(painterResource(DsR.drawable.ic_close), contentDescription = stringResource(R.string.action_cancel))
                }
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                TextButton(
                    onClick = onConfirm,
                    enabled = confirmEnabled,
                    modifier = if (confirmTag != null) Modifier.testTag(confirmTag) else Modifier,
                ) { Text(confirmLabel) }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier.widthIn(max = SanadSpacing.maxContentWidth).fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = SanadSpacing.readingMargin, vertical = SanadSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(SanadSpacing.sm),
                    content = content,
                )
            }
        }
    }
}
