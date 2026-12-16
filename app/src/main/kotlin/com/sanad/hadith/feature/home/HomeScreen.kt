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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.ViewModel
import com.sanad.hadith.domain.model.RecentRecord
import com.sanad.hadith.domain.repository.UserDataRepository
import com.sanad.hadith.ui.RecordCard
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sanad.hadith.core.designsystem.component.ArchMotif
import com.sanad.hadith.core.designsystem.component.InfoNotice
import com.sanad.hadith.core.designsystem.theme.LocalSanadTypography
import com.sanad.hadith.domain.model.HadithSummary
import com.sanad.hadith.domain.repository.LibraryRepository
import com.sanad.hadith.ui.TestDataBadge
import com.sanad.hadith.ui.appContainer
import kotlinx.coroutines.launch
import java.time.LocalDate
import com.sanad.hadith.core.designsystem.component.SanadCard
import com.sanad.hadith.core.designsystem.component.SanadLogoHorizontal
import com.sanad.hadith.core.designsystem.component.SectionHeader
import com.sanad.hadith.core.designsystem.theme.SanadSpacing
import com.sanad.hadith.domain.model.DatasetStatus
import com.sanad.hadith.navigation.TopLevelDestination
import com.sanad.hadith.ui.ScreenFrame
import com.sanad.hadith.ui.datasetStatusViewModel
import com.sanad.hadith.core.designsystem.R as DsR

/** Loads the record of the day (only when a dataset is installed). */
/** The latest recently read records and the number of saved records, for Home. */
class HomeUserViewModel(user: UserDataRepository) : ViewModel() {
    val recents: StateFlow<List<RecentRecord>> = user.recents(HOME_RECENTS).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val savedCount: StateFlow<Int> = user.saved(null).map { it.size }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    companion object { const val HOME_RECENTS = 3 }
}

class DailyRecordViewModel(repo: LibraryRepository) : ViewModel() {
    var record by mutableStateOf<HadithSummary?>(null); private set
    init { viewModelScope.launch { record = repo.hadithForDay(LocalDate.now().toEpochDay()) } }
}

/**
 * Home, laid out as on the approved brand board: settings (start), centred logo, bookmarks (end),
 * a search field, the record of the day when a dataset is installed, then the main sections.
 */
@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    onOpenDestination: (TopLevelDestination) -> Unit,
    onOpenRecord: (String) -> Unit = {},
) {
    val status by datasetStatusViewModel().status.collectAsStateWithLifecycle()
    val container = appContainer()
    val repo = container.libraryRepository
    val userVm = viewModel { HomeUserViewModel(container.userDataRepository) }
    val recents by userVm.recents.collectAsStateWithLifecycle()
    val savedCount by userVm.savedCount.collectAsStateWithLifecycle()
    val installed = status is DatasetStatus.Installed
    ScreenFrame(
        title = { SanadLogoHorizontal(symbolSize = 36.dp, accessibilityLabel = stringResource(R.string.logo_description)) },
        centerTitle = true,
        navigationIcon = {
            IconButton(onClick = onOpenSettings) {
                Icon(painterResource(DsR.drawable.ic_settings), contentDescription = stringResource(R.string.cd_open_settings))
            }
        },
        actions = {
            IconButton(onClick = { onOpenDestination(TopLevelDestination.BOOKMARKS) }) {
                Icon(painterResource(DsR.drawable.ic_nav_bookmarks), contentDescription = stringResource(R.string.cd_open_bookmarks))
            }
        },
    ) {
        SearchEntry(onClick = { onOpenDestination(TopLevelDestination.SEARCH) })

        if (installed) {
            val daily = viewModel(key = "daily-${(status as DatasetStatus.Installed).datasetVersion}") { DailyRecordViewModel(repo) }.record
            if (daily != null) DailyRecordCard(daily, (status as DatasetStatus.Installed).datasetId, onClick = { onOpenRecord(daily.key) })
        }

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

        // The record of the day appears only when a validated dataset is installed (never generated).
        if (status == DatasetStatus.NotInstalled) {
            InfoNotice(
                icon = DsR.drawable.ic_info,
                title = stringResource(R.string.dataset_none_title),
                body = stringResource(R.string.dataset_none_body),
            )
        }

        SectionHeader(stringResource(if (recents.any { it.record != null }) R.string.home_continue_reading else R.string.home_recent_title), Modifier.padding(top = SanadSpacing.xs))
        val available = recents.mapNotNull { it.record }
        if (available.isEmpty()) {
            Text(stringResource(R.string.home_recent_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else available.forEach { r -> RecordCard(r, onClick = { onOpenRecord(r.key) }, maxLines = 2) }

        SectionHeader(stringResource(R.string.home_bookmarks_title), Modifier.padding(top = SanadSpacing.xs))
        Text(
            if (savedCount == 0) stringResource(R.string.home_bookmarks_empty) else stringResource(R.string.home_bookmarks_count, savedCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("home_saved_count"),
        )
    }
}

@Composable
private fun DailyRecordCard(record: HadithSummary, datasetId: String, onClick: () -> Unit) {
    SanadCard(onClick = onClick, modifier = Modifier.fillMaxWidth().testTag("daily_record")) {
        Row(horizontalArrangement = Arrangement.spacedBy(SanadSpacing.md), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
                Text(stringResource(R.string.home_daily_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.semantics { heading() })
                TestDataBadge(datasetId)
                Text(record.text, style = LocalSanadTypography.current.hadithBody.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize, lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.35f), maxLines = 4, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.record_meta, record.collectionName, record.number), style = LocalSanadTypography.current.reference, color = MaterialTheme.colorScheme.tertiary)
                Text(stringResource(R.string.home_daily_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ArchMotif(Modifier.size(width = 92.dp, height = 120.dp))
        }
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
