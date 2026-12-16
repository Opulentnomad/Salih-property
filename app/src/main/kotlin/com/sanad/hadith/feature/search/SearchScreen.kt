package com.sanad.hadith.feature.search

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.FlowRow
import com.sanad.hadith.domain.model.SearchHistoryEntry
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sanad.hadith.R
import com.sanad.hadith.core.designsystem.component.InfoNotice
import com.sanad.hadith.core.designsystem.theme.LocalSanadTypography
import com.sanad.hadith.core.designsystem.theme.SanadSpacing
import com.sanad.hadith.domain.model.DatasetStatus
import com.sanad.hadith.domain.model.MatchKind
import com.sanad.hadith.domain.model.SearchMode
import com.sanad.hadith.ui.LazyScreenFrame
import com.sanad.hadith.ui.LoadMoreFooter
import com.sanad.hadith.ui.RecordCard
import com.sanad.hadith.ui.ScreenTitle
import com.sanad.hadith.ui.TestDataBadge
import com.sanad.hadith.ui.appContainer
import com.sanad.hadith.ui.datasetStatusViewModel
import com.sanad.hadith.ui.highlighted
import com.sanad.hadith.core.designsystem.R as DsR

/**
 * Lexical search over the installed dataset, fully offline: exact phrase, or all words ranked in
 * labelled groups (exact phrase → all words → approximate), optionally limited to a collection or a
 * chapter. Matches are highlighted and every result says how it matched.
 * Semantic search stays disabled until a reviewed local embedding dataset exists.
 */
@Composable
fun SearchScreen(onOpenRecord: (String) -> Unit) {
    val status by datasetStatusViewModel().status.collectAsStateWithLifecycle()
    val container = appContainer()
    val vm = viewModel {
        SearchViewModel(container.searchRepository, container.libraryRepository, container.userDataRepository, container.preferencesRepository)
    }
    val history by vm.history.collectAsStateWithLifecycle()
    val installed = status is DatasetStatus.Installed
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    var scrollToResults by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    // Position of the results header: field, test badge, mode, filters (history is hidden while a query is typed).
    val resultsIndex = 4
    // On short screens (small phones, landscape) the results start below the visible area:
    // after pressing Search, bring their header into view if it is not visible yet.
    androidx.compose.runtime.LaunchedEffect(scrollToResults, vm.searched) {
        if (scrollToResults && vm.searched) {
            val visible = listState.layoutInfo.visibleItemsInfo
            val header = visible.firstOrNull { it.index == resultsIndex }
            val fullyVisible = header != null && header.offset + header.size <= listState.layoutInfo.viewportEndOffset
            if (!fullyVisible) listState.animateScrollToItem(resultsIndex)
            // Reset only afterwards: changing this key earlier would cancel the scroll.
            scrollToResults = false
        }
    }

    LazyScreenFrame(title = { ScreenTitle(stringResource(R.string.nav_search)) }, state = listState) {
        item {
            OutlinedTextField(
                value = vm.query,
                onValueChange = vm::onQueryChange,
                enabled = installed,
                label = { Text(stringResource(R.string.search_field_label)) },
                leadingIcon = { Icon(painterResource(DsR.drawable.ic_nav_search), contentDescription = null) },
                trailingIcon = {
                    if (vm.query.isNotEmpty()) IconButton(onClick = { vm.onQueryChange("") }) {
                        Icon(painterResource(DsR.drawable.ic_close), contentDescription = stringResource(R.string.cd_clear))
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { vm.submit(); keyboard?.hide(); focus.clearFocus(); scrollToResults = true }),
                shape = MaterialTheme.shapes.extraLarge,
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("search_field"),
            )
        }
        if (!installed) {
            if (status == DatasetStatus.NotInstalled) item {
                InfoNotice(DsR.drawable.ic_info, stringResource(R.string.search_unavailable_title), stringResource(R.string.search_unavailable_body))
            }
            item { SemanticNotice() }
            return@LazyScreenFrame
        }
        item { TestDataBadge((status as DatasetStatus.Installed).datasetId) }
        item { ModeSelector(vm.mode, vm::onModeChange) }
        item { Filters(vm) }
        if (vm.query.isBlank() && history.isNotEmpty()) item { History(history, vm::useHistory, vm::clearHistory) }

        if (vm.query.isNotBlank() && vm.searched) {
            if (vm.total == 0) item {
                InfoNotice(DsR.drawable.ic_info, stringResource(R.string.search_no_results_title), stringResource(R.string.search_no_results_body), modifier = Modifier.testTag("no_results"))
            } else item {
                Text(stringResource(R.string.search_results_count, vm.total), style = LocalSanadTypography.current.reference, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.testTag("results_count"))
            }
        }
        items(vm.hits, key = { it.hadith.key }) { hit ->
            RecordCard(
                hit.hadith,
                onClick = { vm.remember(); onOpenRecord(hit.hadith.key) },
                text = highlighted(hit.snippet, hit.highlights),
                maxLines = 10,
                label = stringResource(
                    when (hit.matchKind) {
                        MatchKind.EXACT_PHRASE -> R.string.search_kind_exact
                        MatchKind.ALL_WORDS -> R.string.search_kind_all_words
                        MatchKind.APPROXIMATE -> R.string.search_kind_approximate
                    },
                ),
            )
        }
        if (vm.hits.isNotEmpty()) item { LoadMoreFooter(vm.loading, vm.nextOffset != null, vm::loadMore) }
        item { InfoNotice(DsR.drawable.ic_info, stringResource(R.string.search_how_title), stringResource(R.string.search_how_body)) }
        item { SemanticNotice() }
    }
}

@Composable
private fun History(entries: List<SearchHistoryEntry>, onUse: (SearchHistoryEntry) -> Unit, onClear: () -> Unit) {
    Column(Modifier.testTag("search_history"), verticalArrangement = Arrangement.spacedBy(SanadSpacing.xxs)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Icon(painterResource(DsR.drawable.ic_history), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                stringResource(R.string.history_title),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f).padding(start = SanadSpacing.xs),
            )
            TextButton(onClick = onClear, modifier = Modifier.testTag("history_clear")) { Text(stringResource(R.string.history_clear)) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
            entries.forEach { e ->
                SuggestionChip(onClick = { onUse(e) }, label = { Text(e.text, maxLines = 1) }, modifier = Modifier.testTag("history_${e.text}"))
            }
        }
    }
}

@Composable
private fun SemanticNotice() =
    InfoNotice(DsR.drawable.ic_info, stringResource(R.string.search_semantic_title), stringResource(R.string.search_semantic_body))

@Composable
private fun ModeSelector(mode: SearchMode, onChange: (SearchMode) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xxs)) {
        val modes = listOf(
            SearchMode.ALL_WORDS to R.string.search_mode_all_words,
            SearchMode.EXACT_PHRASE to R.string.search_mode_phrase,
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            modes.forEachIndexed { i, (m, label) ->
                SegmentedButton(
                    selected = mode == m,
                    onClick = { onChange(m) },
                    shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                    modifier = Modifier.testTag("mode_${m.name.lowercase()}"),
                ) { Text(stringResource(label)) }
            }
        }
        Text(
            stringResource(if (mode == SearchMode.EXACT_PHRASE) R.string.search_mode_help_phrase else R.string.search_mode_help_all_words),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Filters(vm: SearchViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xxs)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
            FilterChip(
                selected = vm.collectionId == null,
                onClick = { vm.onCollectionChange(null) },
                label = { Text(stringResource(R.string.search_filter_all_collections)) },
            )
            vm.collections.forEach { c ->
                FilterChip(
                    selected = vm.collectionId == c.id,
                    onClick = { vm.onCollectionChange(c.id) },
                    label = { Text(c.nameAr) },
                    modifier = Modifier.testTag("filter_${c.id}"),
                )
            }
        }
        if (vm.collectionId != null && vm.chapterOutline.isNotEmpty()) {
            var open by remember { mutableStateOf(false) }
            Box {
                FilterChip(
                    selected = vm.chapter != null,
                    onClick = { open = true },
                    label = { Text(vm.chapter?.nameAr ?: stringResource(R.string.search_filter_all_chapters)) },
                    leadingIcon = { Icon(painterResource(DsR.drawable.ic_filter), contentDescription = null) },
                    modifier = Modifier.testTag("chapter_filter"),
                )
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.search_filter_all_chapters)) }, onClick = { vm.onChapterChange(null); open = false })
                    vm.chapterOutline.forEach { c ->
                        DropdownMenuItem(
                            text = { Text(c.nameAr, modifier = Modifier.padding(start = (12 * (c.level - 1)).dp)) },
                            onClick = { vm.onChapterChange(c); open = false },
                            modifier = Modifier.testTag("chapter_option_${c.id}"),
                        )
                    }
                }
            }
        }
    }
}
