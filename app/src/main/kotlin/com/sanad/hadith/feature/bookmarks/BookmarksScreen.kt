package com.sanad.hadith.feature.bookmarks

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sanad.hadith.R
import com.sanad.hadith.core.designsystem.component.EmptyState
import com.sanad.hadith.core.designsystem.component.SanadCard
import com.sanad.hadith.core.designsystem.theme.LocalSanadTypography
import com.sanad.hadith.core.designsystem.theme.SanadSpacing
import com.sanad.hadith.domain.model.BookmarkGroup
import com.sanad.hadith.domain.model.HadithSummary
import com.sanad.hadith.domain.repository.UserDataRepository
import com.sanad.hadith.ui.EditorHost
import com.sanad.hadith.ui.EditorPanel
import com.sanad.hadith.ui.LazyScreenFrame
import com.sanad.hadith.ui.RecordCard
import com.sanad.hadith.ui.ScreenTitle
import com.sanad.hadith.ui.appContainer
import com.sanad.hadith.core.designsystem.R as DsR

/**
 * The user's own data: saved records (with groups), notes and recently read records.
 * Records that are not in the installed dataset are kept and labelled, never deleted silently.
 */
@Composable
fun BookmarksScreen(onOpenRecord: (String) -> Unit) {
    val container = appContainer()
    val vm = viewModel { BookmarksViewModel(container.userDataRepository) }
    val groups by vm.groups.collectAsStateWithLifecycle()
    val filter by vm.groupFilter.collectAsStateWithLifecycle()
    val saved by vm.saved.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val recents by vm.recents.collectAsStateWithLifecycle()
    var manageOpen by rememberSaveable { mutableStateOf(false) }

    EditorHost(
        if (manageOpen) { { ManageGroupsEditor(groups, vm::createGroup, vm::renameGroup, vm::deleteGroup) { manageOpen = false } } } else null,
    ) {
    LazyScreenFrame(title = { ScreenTitle(stringResource(R.string.nav_bookmarks)) }) {
        item {
            // Each tab takes the width its name needs (scrolling if necessary), so names are never split.
            androidx.compose.material3.PrimaryScrollableTabRow(selectedTabIndex = vm.tab.ordinal, containerColor = MaterialTheme.colorScheme.background, edgePadding = 0.dp) {
                listOf(BookmarksTab.SAVED to R.string.tab_saved, BookmarksTab.NOTES to R.string.tab_notes, BookmarksTab.RECENTS to R.string.tab_recents)
                    .forEach { (t, label) ->
                        Tab(
                            selected = vm.tab == t,
                            onClick = { vm.tab = t },
                            text = { Text(stringResource(label), textAlign = androidx.compose.ui.text.style.TextAlign.Center) },
                            modifier = Modifier.testTag("tab_${t.name.lowercase()}"),
                        )
                    }
            }
        }
        when (vm.tab) {
            BookmarksTab.SAVED -> {
                item {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(SanadSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(selected = filter == null, onClick = { vm.setFilter(null) }, label = { Text(stringResource(R.string.filter_all_saved)) })
                        groups.forEach { g ->
                            FilterChip(selected = filter == g.id, onClick = { vm.setFilter(g.id) }, label = { Text(g.name) }, modifier = Modifier.testTag("group_filter_${g.id}"))
                        }
                        TextButton(onClick = { manageOpen = true }, modifier = Modifier.testTag("groups_manage")) {
                            Icon(painterResource(DsR.drawable.ic_folder), contentDescription = null)
                            Text(stringResource(R.string.groups_manage), modifier = Modifier.padding(start = SanadSpacing.xxs))
                        }
                    }
                }
                val list = saved
                if (list != null && list.isEmpty()) item {
                    if (filter == null) EmptyState(DsR.drawable.ic_nav_bookmarks, stringResource(R.string.bookmarks_empty_title), stringResource(R.string.bookmarks_empty_body), Modifier.padding(top = SanadSpacing.lg))
                    else Text(stringResource(R.string.group_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(list.orEmpty(), key = { "s_" + it.key }) { s ->
                    val r = s.record
                    if (r != null) RecordCard(r, onClick = { onOpenRecord(s.key) }, maxLines = 4)
                    else MissingRecordCard(s.key, s.label, onRemove = { vm.unsave(s.key) })
                }
            }
            BookmarksTab.NOTES -> {
                val list = notes
                if (list != null && list.isEmpty()) item {
                    EmptyState(DsR.drawable.ic_note, stringResource(R.string.notes_empty_title), stringResource(R.string.notes_empty_body), Modifier.padding(top = SanadSpacing.lg))
                }
                items(list.orEmpty(), key = { "n_" + it.note.key }) { n ->
                    NoteCard(n.note.key, n.record, n.note.text, onOpen = { onOpenRecord(n.note.key) })
                }
            }
            BookmarksTab.RECENTS -> {
                val list = recents
                if (list != null && list.isEmpty()) item {
                    EmptyState(DsR.drawable.ic_history, stringResource(R.string.recents_empty_title), stringResource(R.string.recents_empty_body), Modifier.padding(top = SanadSpacing.lg))
                }
                if (!list.isNullOrEmpty()) item {
                    TextButton(onClick = vm::clearRecents, modifier = Modifier.testTag("recents_clear")) { Text(stringResource(R.string.recents_clear)) }
                }
                items(list.orEmpty(), key = { "r_" + it.key }) { r ->
                    val rec = r.record
                    if (rec != null) RecordCard(rec, onClick = { onOpenRecord(r.key) }, maxLines = 3)
                    else MissingRecordCard(r.key, label = "", onRemove = null)
                }
            }
        }
    }
    }
}

/** A saved key whose record is not installed now: kept, labelled, removable only by the user. */
@Composable
private fun MissingRecordCard(key: String, label: String, onRemove: (() -> Unit)?) {
    SanadCard(Modifier.fillMaxWidth().testTag("missing_$key")) {
        Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xxs)) {
            Text(stringResource(R.string.missing_record_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            if (label.isNotBlank()) Text(label, style = LocalSanadTypography.current.reference, color = MaterialTheme.colorScheme.tertiary)
            Text(stringResource(R.string.missing_record_key, "\u2066$key\u2069"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.missing_record_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (onRemove != null) TextButton(onClick = onRemove) { Text(stringResource(R.string.action_remove)) }
        }
    }
}

@Composable
private fun NoteCard(key: String, record: HadithSummary?, text: String, onOpen: () -> Unit) {
    SanadCard(onClick = if (record != null) onOpen else null, modifier = Modifier.fillMaxWidth().testTag("note_$key")) {
        Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xxs)) {
            Text(
                if (record != null) stringResource(R.string.record_meta, record.collectionName, record.number)
                else stringResource(R.string.missing_record_title),
                style = LocalSanadTypography.current.reference,
                color = MaterialTheme.colorScheme.tertiary,
            )
            if (record == null) Text(stringResource(R.string.missing_record_key, "\u2066$key\u2069"), style = MaterialTheme.typography.bodySmall)
            Text(text, style = MaterialTheme.typography.bodyLarge, maxLines = 6, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ManageGroupsEditor(
    groups: List<BookmarkGroup>,
    onCreate: (String) -> Unit,
    onRename: (Long, String) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by rememberSaveable { mutableStateOf("") }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editName by rememberSaveable { mutableStateOf("") }
    var deleting by remember { mutableStateOf<BookmarkGroup?>(null) }
    EditorPanel(
        title = stringResource(R.string.groups_manage),
        onClose = onDismiss,
        confirmLabel = stringResource(R.string.action_done),
        onConfirm = onDismiss,
        confirmTag = "manage_done",
    ) {
        if (groups.isEmpty()) Text(stringResource(R.string.groups_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
        groups.forEach { g ->
            if (editingId == g.id) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it.take(UserDataRepository.MAX_GROUP_NAME_LENGTH) },
                        label = { Text(stringResource(R.string.groups_name_label)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("group_rename_field"),
                    )
                    TextButton(
                        onClick = { onRename(g.id, editName); editingId = null },
                        enabled = editName.isNotBlank(),
                        modifier = Modifier.testTag("group_rename_save"),
                    ) { Text(stringResource(R.string.action_save)) }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 48.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(g.name, style = MaterialTheme.typography.bodyLarge)
                        Text(stringResource(R.string.groups_count, g.count), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { editingId = g.id; editName = g.name }, modifier = Modifier.testTag("group_rename_${g.id}")) {
                        Icon(painterResource(DsR.drawable.ic_edit), contentDescription = stringResource(R.string.action_rename_named, g.name))
                    }
                    IconButton(onClick = { deleting = g }, modifier = Modifier.testTag("group_delete_${g.id}")) {
                        Icon(painterResource(DsR.drawable.ic_delete), contentDescription = stringResource(R.string.action_delete_named, g.name))
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it.take(UserDataRepository.MAX_GROUP_NAME_LENGTH) },
                label = { Text(stringResource(R.string.groups_new)) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("manage_new_field"),
            )
            IconButton(onClick = { onCreate(newName); newName = "" }, enabled = newName.isNotBlank(), modifier = Modifier.testTag("manage_new_add")) {
                Icon(painterResource(DsR.drawable.ic_add), contentDescription = stringResource(R.string.groups_new))
            }
        }
        Text(stringResource(R.string.groups_delete_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    deleting?.let { g ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            text = { Text(stringResource(R.string.groups_delete_confirm, g.name)) },
            confirmButton = { TextButton(onClick = { onDelete(g.id); deleting = null }, modifier = Modifier.testTag("group_delete_confirm")) { Text(stringResource(R.string.action_delete)) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}
