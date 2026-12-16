package com.sanad.hadith.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import com.sanad.hadith.domain.model.FontScale
import com.sanad.hadith.domain.model.LineSpacing
import com.sanad.hadith.domain.repository.UserDataRepository
import com.sanad.hadith.ui.readingStyle
import java.time.LocalDate
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sanad.hadith.BuildConfig
import com.sanad.hadith.R
import com.sanad.hadith.core.designsystem.component.SanadCard
import com.sanad.hadith.core.designsystem.component.SectionHeader
import com.sanad.hadith.core.designsystem.theme.SanadSpacing
import com.sanad.hadith.domain.model.DatasetStatus
import com.sanad.hadith.domain.model.ThemeMode
import com.sanad.hadith.ui.ScreenFrame
import com.sanad.hadith.ui.ScreenTitle
import com.sanad.hadith.ui.appContainer
import com.sanad.hadith.ui.datasetStatusViewModel
import com.sanad.hadith.core.designsystem.R as DsR

@Composable
fun SettingsScreen(onBack: () -> Unit, onOpenDatasets: () -> Unit = {}, onOpenLicenses: () -> Unit = {}) {
    val container = appContainer()
    val viewModel: SettingsViewModel = viewModel {
        SettingsViewModel(container.preferencesRepository, container.userDataRepository, container.backupRepository)
    }
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val reading by viewModel.reading.collectAsStateWithLifecycle()
    val historyEnabled by viewModel.historyEnabled.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val fileName = stringResource(R.string.backup_file_name, LocalDate.now().toString())
    val createDoc = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { viewModel.exportTo(context.contentResolver, it) }
    }
    val openDoc = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> viewModel.pendingRestore = uri }
    val tooLarge = stringResource(R.string.restore_too_large)
    val unreadable = stringResource(R.string.restore_unreadable)
    val status by datasetStatusViewModel().status.collectAsStateWithLifecycle()

    ScreenFrame(
        title = { ScreenTitle(stringResource(R.string.settings)) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(painterResource(DsR.drawable.ic_arrow_back), contentDescription = stringResource(R.string.cd_back))
            }
        },
    ) {
        SectionHeader(stringResource(R.string.settings_appearance))
        SanadCard(Modifier.fillMaxWidth()) {
            Column(Modifier.selectableGroup()) {
                ThemeOption(ThemeMode.SYSTEM, DsR.drawable.ic_theme_system, R.string.theme_system, themeMode, viewModel::setThemeMode)
                ThemeOption(ThemeMode.LIGHT, DsR.drawable.ic_theme_light, R.string.theme_light, themeMode, viewModel::setThemeMode)
                ThemeOption(ThemeMode.DARK, DsR.drawable.ic_theme_dark, R.string.theme_dark, themeMode, viewModel::setThemeMode)
            }
        }

        SectionHeader(stringResource(R.string.settings_reading))
        SanadCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.sm)) {
                LabelRow(DsR.drawable.ic_text_size, stringResource(R.string.settings_font_size))
                Choice(
                    FontScale.entries, reading.fontScale, viewModel::setFontScale, "font",
                    mapOf(FontScale.SMALL to R.string.font_small, FontScale.NORMAL to R.string.font_normal, FontScale.LARGE to R.string.font_large,
                        FontScale.LARGER to R.string.font_larger, FontScale.LARGEST to R.string.font_largest),
                )
                LabelRow(DsR.drawable.ic_line_spacing, stringResource(R.string.settings_line_spacing))
                Choice(
                    LineSpacing.entries, reading.lineSpacing, viewModel::setLineSpacing, "spacing",
                    mapOf(LineSpacing.COMPACT to R.string.spacing_compact, LineSpacing.NORMAL to R.string.spacing_normal, LineSpacing.RELAXED to R.string.spacing_relaxed),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(stringResource(R.string.reading_preview), style = readingStyle(), modifier = Modifier.testTag("reading_preview"))
            }
        }

        SectionHeader(stringResource(R.string.settings_history))
        SanadCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                        .toggleable(historyEnabled, role = Role.Switch, onValueChange = viewModel::setHistoryEnabled)
                        .testTag("history_toggle"),
                ) {
                    Text(stringResource(R.string.settings_history_toggle), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(checked = historyEnabled, onCheckedChange = null)
                }
                Text(
                    stringResource(R.string.settings_history_body, UserDataRepository.HISTORY_KEPT),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // Flows onto a second line when both buttons do not fit (small screens, large fonts).
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(SanadSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(SanadSpacing.xs),
                ) {
                    OutlinedButton(onClick = viewModel::clearHistory, modifier = Modifier.testTag("settings_history_clear")) { Text(stringResource(R.string.history_clear)) }
                    OutlinedButton(onClick = viewModel::clearRecents, modifier = Modifier.testTag("settings_recents_clear")) { Text(stringResource(R.string.recents_clear)) }
                }
            }
        }

        SectionHeader(stringResource(R.string.settings_backup))
        SanadCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.sm)) {
                Text(stringResource(R.string.settings_backup_body), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { createDoc.launch(fileName) }, enabled = !viewModel.busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("backup_create")) {
                    Icon(painterResource(DsR.drawable.ic_backup), contentDescription = null)
                    Text(stringResource(R.string.backup_create), modifier = Modifier.padding(start = SanadSpacing.xs))
                }
                OutlinedButton(
                    onClick = { openDoc.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                    enabled = !viewModel.busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("backup_restore"),
                ) {
                    Icon(painterResource(DsR.drawable.ic_restore), contentDescription = null)
                    Text(stringResource(R.string.backup_restore), modifier = Modifier.padding(start = SanadSpacing.xs))
                }
                viewModel.message?.let { m ->
                    val text = when (m) {
                        BackupMessage.Saved -> stringResource(R.string.backup_done)
                        BackupMessage.SaveFailed -> stringResource(R.string.backup_failed)
                        is BackupMessage.Restored -> stringResource(R.string.restore_done, m.summary.bookmarks, m.summary.groups, m.summary.notes)
                        is BackupMessage.RestoreFailed -> stringResource(R.string.restore_failed, m.reason ?: unreadable)
                        BackupMessage.HistoryCleared -> stringResource(R.string.history_cleared)
                        BackupMessage.RecentsCleared -> stringResource(R.string.recents_cleared)
                    }
                    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.testTag("settings_message"))
                }
            }
        }
        viewModel.pendingRestore?.let { uri ->
            AlertDialog(
                onDismissRequest = { viewModel.pendingRestore = null },
                title = { Text(stringResource(R.string.restore_confirm_title)) },
                text = { Text(stringResource(R.string.restore_confirm_body)) },
                confirmButton = {
                    TextButton(onClick = { viewModel.restoreFrom(context.contentResolver, uri, tooLarge, unreadable) }, modifier = Modifier.testTag("restore_confirm")) {
                        Text(stringResource(R.string.backup_restore))
                    }
                },
                dismissButton = { TextButton(onClick = { viewModel.pendingRestore = null }) { Text(stringResource(R.string.action_cancel)) } },
            )
        }

        SectionHeader(stringResource(R.string.settings_data))
        SanadCard(Modifier.fillMaxWidth().testTag("settings_datasets"), onClick = onOpenDatasets) {
            val text = when (val s = status) {
                is DatasetStatus.Installed -> "${s.sourceName} — ${s.datasetVersion}"
                else -> stringResource(R.string.dataset_none_title)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(text, style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.datasets_open), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Icon(painterResource(DsR.drawable.ic_chevron_forward), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        SectionHeader(stringResource(R.string.settings_privacy))
        SanadCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.settings_privacy_body), style = MaterialTheme.typography.bodyMedium)
        }

        SectionHeader(stringResource(R.string.settings_about))
        SanadCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.settings_version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodyMedium)
        }
        SanadCard(Modifier.fillMaxWidth().testTag("settings_licences"), onClick = onOpenLicenses) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_licenses_title), style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(R.string.settings_licenses_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(painterResource(DsR.drawable.ic_chevron_forward), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun LabelRow(icon: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
        Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.titleSmall)
    }
}

/** A row of options; the chosen one is marked by a check and by colour (never colour alone). */
@Composable
private fun <E : Enum<E>> Choice(options: List<E>, current: E, onSelect: (E) -> Unit, tag: String, labels: Map<E, Int>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
        options.forEach { o ->
            FilterChip(
                selected = o == current,
                onClick = { onSelect(o) },
                label = { Text(stringResource(labels.getValue(o))) },
                modifier = Modifier.testTag("${tag}_${o.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun ThemeOption(
    mode: ThemeMode,
    icon: Int,
    label: Int,
    current: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .selectable(selected = current == mode, onClick = { onSelect(mode) }, role = Role.RadioButton)
            .testTag("theme_${mode.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SanadSpacing.sm),
    ) {
        RadioButton(selected = current == mode, onClick = null)
        Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
    }
}
