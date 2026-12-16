package com.sanad.hadith.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sanad.hadith.R
import com.sanad.hadith.core.designsystem.component.EmptyState
import com.sanad.hadith.core.designsystem.component.SanadCard
import com.sanad.hadith.core.designsystem.component.SectionHeader
import com.sanad.hadith.core.designsystem.theme.LocalSanadTypography
import com.sanad.hadith.core.designsystem.theme.SanadSpacing
import com.sanad.hadith.domain.model.Chapter
import com.sanad.hadith.domain.model.DatasetStatus
import com.sanad.hadith.domain.model.HadithCollection
import com.sanad.hadith.ui.BackButton
import com.sanad.hadith.ui.LazyScreenFrame
import com.sanad.hadith.ui.LoadMoreFooter
import com.sanad.hadith.ui.RecordCard
import com.sanad.hadith.ui.ScreenTitle
import com.sanad.hadith.ui.TestDataBadge
import com.sanad.hadith.ui.appContainer
import com.sanad.hadith.ui.datasetStatusViewModel
import com.sanad.hadith.core.designsystem.R as DsR

/** Collections installed on the device, or an honest empty state when there are none. */
@Composable
fun LibraryScreen(onOpenCollection: (String) -> Unit) {
    val status by datasetStatusViewModel().status.collectAsStateWithLifecycle()
    val repo = appContainer().libraryRepository
    // A new list whenever a different dataset becomes active (install or rollback).
    val installed = status as? DatasetStatus.Installed
    val vm = viewModel(key = "collections-${installed?.datasetId}-${installed?.datasetVersion}") { CollectionsViewModel(repo) }
    val collections = vm.collections
    LazyScreenFrame(title = { ScreenTitle(stringResource(R.string.nav_library)) }) {
        if (status == DatasetStatus.NotInstalled || collections?.isEmpty() == true) {
            item {
                EmptyState(
                    icon = DsR.drawable.ic_nav_library,
                    title = stringResource(R.string.library_empty_title),
                    body = stringResource(R.string.library_empty_body),
                    modifier = Modifier.padding(top = SanadSpacing.xl),
                )
            }
            return@LazyScreenFrame
        }
        item { TestDataBadge((status as? DatasetStatus.Installed)?.datasetId) }
        items(collections.orEmpty(), key = { it.id }) { CollectionCard(it, onClick = { onOpenCollection(it.id) }) }
    }
}

@Composable
private fun CollectionCard(c: HadithCollection, onClick: () -> Unit) {
    SanadCard(onClick = onClick, modifier = Modifier.fillMaxWidth().testTag("collection_${c.id}")) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SanadSpacing.sm)) {
            Icon(painterResource(DsR.drawable.ic_nav_library), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SanadSpacing.xxs)) {
                Text(c.nameAr, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(stringResource(R.string.library_author, c.author), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.record_count, c.hadithCount), style = LocalSanadTypography.current.reference, color = MaterialTheme.colorScheme.tertiary)
            }
            Icon(painterResource(DsR.drawable.ic_chevron_forward), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ChapterRow(chapter: Chapter, onClick: () -> Unit) {
    SanadCard(onClick = onClick, modifier = Modifier.fillMaxWidth().testTag("chapter_${chapter.id}")) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SanadSpacing.sm)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SanadSpacing.xxs)) {
                Text(chapter.nameAr, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                val meta = buildList {
                    if (chapter.childCount > 0) add(stringResource(R.string.library_subchapters, chapter.childCount))
                    if (chapter.hadithCount > 0) add(stringResource(R.string.record_count, chapter.hadithCount))
                }.joinToString(" · ")
                if (meta.isNotEmpty()) Text(meta, style = LocalSanadTypography.current.reference, color = MaterialTheme.colorScheme.tertiary)
            }
            Icon(painterResource(DsR.drawable.ic_chevron_forward), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A collection: its top-level books/chapters, and a way to read all records in source order. */
@Composable
fun CollectionScreen(collectionId: String, onBack: () -> Unit, onOpenChapter: (Long) -> Unit, onOpenAllRecords: () -> Unit) {
    val repo = appContainer().libraryRepository
    val vm = viewModel(key = "collection-$collectionId") { CollectionViewModel(repo, collectionId) }
    val c = vm.collection
    LazyScreenFrame(title = { ScreenTitle(c?.nameAr ?: "") }, navigationIcon = { BackButton(onBack) }) {
        if (c != null) item {
            Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xxs)) {
                Text(stringResource(R.string.library_author, c.author), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                c.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                Text(stringResource(R.string.record_count, c.hadithCount), style = LocalSanadTypography.current.reference, color = MaterialTheme.colorScheme.tertiary)
            }
        }
        item {
            SanadCard(onClick = onOpenAllRecords, modifier = Modifier.fillMaxWidth().testTag("all_records")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.library_all_records), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Icon(painterResource(DsR.drawable.ic_chevron_forward), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        val chapters = vm.chapters.orEmpty()
        if (chapters.isNotEmpty()) item { SectionHeader(stringResource(R.string.library_chapters)) }
        items(chapters, key = { it.id }) { ChapterRow(it, onClick = { onOpenChapter(it.id) }) }
    }
}

/** A chapter: its sub-chapters, then the records placed directly in it, page by page. */
@Composable
fun ChapterScreen(chapterId: Long, onBack: () -> Unit, onOpenChapter: (Long) -> Unit, onOpenRecord: (String) -> Unit) {
    val repo = appContainer().libraryRepository
    val vm = viewModel(key = "chapter-$chapterId") { ChapterViewModel(repo, chapterId) }
    val chapter = vm.chapter
    LazyScreenFrame(title = { ScreenTitle(chapter?.nameAr ?: "") }, navigationIcon = { BackButton(onBack) }) {
        if (vm.children.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.library_chapters)) }
            items(vm.children, key = { "c${it.id}" }) { ChapterRow(it, onClick = { onOpenChapter(it.id) }) }
        }
        if (vm.records.items.isNotEmpty()) item { SectionHeader(stringResource(R.string.library_records_here)) }
        else if (chapter != null && !vm.records.loading && vm.children.isNotEmpty()) item {
            Text(stringResource(R.string.library_no_records_here), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(vm.records.items, key = { it.key }) { RecordCard(it, onClick = { onOpenRecord(it.key) }) }
        item { LoadMoreFooter(vm.records.loading, !vm.records.endReached && vm.records.items.isNotEmpty(), vm::loadMore) }
    }
}

/** Every record of a collection in source order, page by page. */
@Composable
fun RecordListScreen(collectionId: String, onBack: () -> Unit, onOpenRecord: (String) -> Unit) {
    val repo = appContainer().libraryRepository
    val vm = viewModel(key = "records-$collectionId") { RecordListViewModel(repo, collectionId) }
    LazyScreenFrame(title = { ScreenTitle(vm.collection?.nameAr ?: "") }, navigationIcon = { BackButton(onBack) }) {
        items(vm.records.items, key = { it.key }) { RecordCard(it, onClick = { onOpenRecord(it.key) }) }
        item { LoadMoreFooter(vm.records.loading, !vm.records.endReached && vm.records.items.isNotEmpty(), vm::loadMore) }
    }
}
