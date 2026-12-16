package com.sanad.hadith.feature.settings

import androidx.compose.foundation.layout.Arrangement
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
fun SettingsScreen(onBack: () -> Unit) {
    val container = appContainer()
    val viewModel: SettingsViewModel = viewModel { SettingsViewModel(container.preferencesRepository) }
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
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

        SectionHeader(stringResource(R.string.settings_data))
        SanadCard(Modifier.fillMaxWidth()) {
            val text = when (val s = status) {
                is DatasetStatus.Installed -> "${s.sourceName} — ${s.datasetVersion}"
                else -> stringResource(R.string.dataset_none_title)
            }
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }

        SectionHeader(stringResource(R.string.settings_privacy))
        SanadCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.settings_privacy_body), style = MaterialTheme.typography.bodyMedium)
        }

        SectionHeader(stringResource(R.string.settings_about))
        SanadCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.settings_version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodyMedium)
            HorizontalDivider(Modifier.padding(vertical = SanadSpacing.sm), color = MaterialTheme.colorScheme.outlineVariant)
            Text(stringResource(R.string.settings_licenses_title), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(R.string.settings_licenses_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
