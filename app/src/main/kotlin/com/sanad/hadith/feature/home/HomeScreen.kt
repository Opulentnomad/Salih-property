package com.sanad.hadith.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sanad.hadith.R
import com.sanad.hadith.core.designsystem.component.InfoNotice
import com.sanad.hadith.core.designsystem.component.SanadCard
import com.sanad.hadith.core.designsystem.component.SanadLogoHorizontal
import com.sanad.hadith.core.designsystem.component.SectionHeader
import com.sanad.hadith.core.designsystem.theme.SanadSpacing
import com.sanad.hadith.domain.model.DatasetStatus
import com.sanad.hadith.navigation.TopLevelDestination
import com.sanad.hadith.ui.ScreenFrame
import com.sanad.hadith.ui.datasetStatusViewModel
import com.sanad.hadith.core.designsystem.R as DsR

@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    onOpenDestination: (TopLevelDestination) -> Unit,
) {
    val status by datasetStatusViewModel().status.collectAsStateWithLifecycle()
    ScreenFrame(
        title = { SanadLogoHorizontal(symbolSize = 36.dp, accessibilityLabel = stringResource(R.string.logo_description)) },
        actions = {
            IconButton(onClick = onOpenSettings) {
                Icon(painterResource(DsR.drawable.ic_settings), contentDescription = stringResource(R.string.cd_open_settings))
            }
        },
    ) {
        SearchEntry(onClick = { onOpenDestination(TopLevelDestination.SEARCH) })

        Row(horizontalArrangement = Arrangement.spacedBy(SanadSpacing.sm)) {
            EntryCard(
                icon = DsR.drawable.ic_nav_library,
                title = stringResource(R.string.home_library_title),
                body = stringResource(R.string.home_library_body),
                onClick = { onOpenDestination(TopLevelDestination.LIBRARY) },
                modifier = Modifier.weight(1f),
            )
            EntryCard(
                icon = DsR.drawable.ic_nav_verification,
                title = stringResource(R.string.home_verification_title),
                body = stringResource(R.string.home_verification_body),
                onClick = { onOpenDestination(TopLevelDestination.VERIFICATION) },
                modifier = Modifier.weight(1f),
            )
        }

        // Daily Hadith is shown only when a validated dataset is installed (never generated).
        if (status == DatasetStatus.NotInstalled) {
            InfoNotice(
                icon = DsR.drawable.ic_info,
                title = stringResource(R.string.dataset_none_title),
                body = stringResource(R.string.dataset_none_body),
            )
        }

        SectionHeader(stringResource(R.string.home_recent_title), Modifier.padding(top = SanadSpacing.xs))
        Text(stringResource(R.string.home_recent_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        SectionHeader(stringResource(R.string.home_bookmarks_title), Modifier.padding(top = SanadSpacing.xs))
        Text(stringResource(R.string.home_bookmarks_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SearchEntry(onClick: () -> Unit) {
    val label = stringResource(R.string.home_search_prompt)
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).semantics { role = Role.Button },
    ) {
        Row(
            Modifier.padding(horizontal = SanadSpacing.md, vertical = SanadSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SanadSpacing.sm),
        ) {
            Icon(painterResource(DsR.drawable.ic_nav_search), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EntryCard(icon: Int, title: String, body: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    SanadCard(onClick = onClick, modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
            Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, minLines = 2)
        }
    }
}
