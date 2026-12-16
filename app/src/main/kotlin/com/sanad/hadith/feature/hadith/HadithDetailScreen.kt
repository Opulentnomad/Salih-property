package com.sanad.hadith.feature.hadith

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sanad.hadith.ui.readingStyle
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sanad.hadith.R
import com.sanad.hadith.core.designsystem.component.InfoNotice
import com.sanad.hadith.core.designsystem.component.SanadCard
import com.sanad.hadith.core.designsystem.component.SectionHeader
import com.sanad.hadith.core.designsystem.theme.LocalSanadTypography
import com.sanad.hadith.core.designsystem.theme.SanadSpacing
import com.sanad.hadith.domain.model.HadithDetail
import com.sanad.hadith.feature.library.DetailState
import com.sanad.hadith.feature.library.HadithDetailViewModel
import com.sanad.hadith.ui.BackButton
import com.sanad.hadith.ui.EditorHost
import com.sanad.hadith.ui.ScreenFrame
import com.sanad.hadith.ui.ScreenTitle
import com.sanad.hadith.ui.TestDataBadge
import com.sanad.hadith.ui.appContainer
import java.time.Instant
import java.time.ZoneOffset
import com.sanad.hadith.core.designsystem.R as DsR

/**
 * One record exactly as stored: text, location, references, narrators and gradings ONLY
 * when the dataset provides them, and "About this record" (provenance).
 */
@Composable
fun HadithDetailScreen(key: String, onBack: () -> Unit) {
    val container = appContainer()
    val vm = viewModel(key = "hadith-$key") { HadithDetailViewModel(container.libraryRepository, container.userDataRepository, key) }
    val ready = vm.state as? DetailState.Ready
    val saved by vm.saved.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val share = ready?.let { shareTextFor(it.detail) }
    var noteOpen by rememberSaveable { mutableStateOf(false) }
    var groupsOpen by rememberSaveable { mutableStateOf(false) }
    val note by vm.note.collectAsStateWithLifecycle()
    val groups by vm.groups.collectAsStateWithLifecycle()
    val readyLabel = ready?.let { stringResource(R.string.record_meta, it.detail.summary.collectionName, it.detail.summary.number) }.orEmpty()
    val noteEditor: @Composable () -> Unit = {
        NoteEditor(note?.text.orEmpty(), onDismiss = { noteOpen = false }) { vm.setNote(it); noteOpen = false }
    }
    val groupsEditor: @Composable () -> Unit = {
        GroupsEditor(
            groups = groups,
            initial = vm.memberOf,
            onCreate = { name, done -> vm.createGroup(name, done) },
            onDismiss = { groupsOpen = false },
            onSave = { vm.setGroups(readyLabel, it); groupsOpen = false },
        )
    }
    val editor = when {
        ready == null -> null
        noteOpen -> noteEditor
        groupsOpen -> groupsEditor
        else -> null
    }
    EditorHost(editor) {
    ScreenFrame(
        title = { ScreenTitle(stringResource(R.string.hadith_title)) },
        navigationIcon = { BackButton(onBack) },
        actions = {
            if (ready != null) {
                val label = stringResource(R.string.record_meta, ready.detail.summary.collectionName, ready.detail.summary.number)
                IconToggleButton(checked = saved, onCheckedChange = { vm.toggleSaved(label) }, modifier = Modifier.testTag("save_toggle")) {
                    Icon(
                        painterResource(if (saved) DsR.drawable.ic_bookmark_filled else DsR.drawable.ic_nav_bookmarks),
                        contentDescription = stringResource(if (saved) R.string.cd_unsave else R.string.cd_save),
                        tint = if (saved) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(onClick = { share?.let { shareText(context, it) } }) {
                    Icon(painterResource(DsR.drawable.ic_share), contentDescription = stringResource(R.string.cd_share))
                }
            }
        },
    ) {
        when (val s = vm.state) {
            DetailState.Loading -> Unit
            DetailState.NotFound -> InfoNotice(DsR.drawable.ic_info, stringResource(R.string.hadith_title), stringResource(R.string.hadith_not_found))
            is DetailState.Ready -> Detail(
                s.detail, note?.text, share.orEmpty(),
                onGroups = { vm.loadMemberships(); groupsOpen = true },
                onNote = { noteOpen = true },
            )
        }
    }
    }
}

@Composable
private fun shareTextFor(d: HadithDetail) = ShareText.build(
    recordText = d.summary.text,
    location = stringResource(R.string.record_meta, d.summary.collectionName, d.summary.number),
    canonicalReference = d.canonicalReference,
    via = stringResource(R.string.share_via),
    attribution = stringResource(R.string.share_attribution, d.provenance.sourceName, d.provenance.license),
)

@Composable
private fun Detail(d: HadithDetail, note: String?, share: String, onGroups: () -> Unit, onNote: () -> Unit) {
    val ext = LocalSanadTypography.current
    val context = LocalContext.current
    TestDataBadge(d.provenance.datasetId)
    // Location
    Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xxs)) {
        Text(stringResource(R.string.record_meta, d.summary.collectionName, d.summary.number), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        if (d.chapterPath.isNotEmpty()) {
            Text(d.chapterPath.joinToString(" ‹ ") { it.nameAr }, style = ext.reference, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    // Text, exactly as stored
    SanadCard(modifier = Modifier.fillMaxWidth()) {
        SelectionContainer {
            Text(d.summary.text, style = readingStyle(), color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.testTag("hadith_text"))
        }
    }
    // Actions on the record (all local; sharing goes through the system share sheet).
    FlowRow(horizontalArrangement = Arrangement.spacedBy(SanadSpacing.xs), verticalArrangement = Arrangement.spacedBy(SanadSpacing.xxs)) {
        ActionChip(DsR.drawable.ic_copy, stringResource(R.string.action_copy), "action_copy") { copyText(context, share) }
        ActionChip(DsR.drawable.ic_share, stringResource(R.string.action_share), "action_share") { shareText(context, share) }
        ActionChip(DsR.drawable.ic_folder, stringResource(R.string.action_groups), "action_groups", onGroups)
        ActionChip(DsR.drawable.ic_note, stringResource(R.string.action_note), "action_note", onNote)
    }
    note?.let { n ->
        SanadCard(onClick = onNote, modifier = Modifier.fillMaxWidth().testTag("note_card")) {
            Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xxs)) {
                Text(stringResource(R.string.note_title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
                Text(n, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("note_text"))
            }
        }
    }
    d.isnadText?.let { LabeledText(stringResource(R.string.hadith_isnad), it) }
    d.matnText?.let { LabeledText(stringResource(R.string.hadith_matn), it) }

    // References
    SectionHeader(stringResource(R.string.hadith_references))
    Fact(stringResource(R.string.hadith_reference_canonical), d.canonicalReference)
    d.references.forEach { r ->
        val parts = listOfNotNull(
            r.volume?.let { stringResource(R.string.hadith_ref_volume, it) },
            r.page?.let { stringResource(R.string.hadith_ref_page, it) },
            r.number?.let { stringResource(R.string.hadith_ref_number, it) },
            r.edition?.let { stringResource(R.string.hadith_ref_edition, it) },
        )
        SanadCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xxs)) {
                if (parts.isNotEmpty()) Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.hadith_ref_source, r.sourceIdentifier), style = ext.reference, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    // Narrators — only when the dataset lists them
    if (d.narrators.isNotEmpty()) {
        SectionHeader(stringResource(R.string.hadith_narrators))
        Text(d.narrators.joinToString(" ← ") { it.nameAr }, style = MaterialTheme.typography.bodyMedium)
    }

    // Gradings — verbatim and attributed, or an explicit "none in this dataset"
    SectionHeader(stringResource(R.string.hadith_gradings))
    if (d.gradings.isEmpty()) {
        Text(stringResource(R.string.hadith_gradings_none), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("gradings_none"))
    } else d.gradings.forEach { g ->
        SanadCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xxs)) {
                Text(g.gradingText, style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.hadith_grading_by, g.scholarName), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.hadith_grading_ref, g.gradingReference), style = ext.reference, color = MaterialTheme.colorScheme.onSurfaceVariant)
                g.dateOrEdition?.let { Text(it, style = ext.reference, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }

    // About this record (provenance)
    SectionHeader(stringResource(R.string.hadith_about))
    val p = d.provenance
    SanadCard(modifier = Modifier.fillMaxWidth().testTag("about_record")) {
        Column(verticalArrangement = Arrangement.spacedBy(SanadSpacing.xs)) {
            Fact(stringResource(R.string.about_key), d.summary.key, latin = true)
            Fact(stringResource(R.string.about_dataset), "${p.datasetId} · ${p.datasetVersion}", latin = true)
            Fact(stringResource(R.string.about_source), p.sourceName)
            Fact(stringResource(R.string.about_source_ref), p.sourceReference, latin = true)
            Fact(stringResource(R.string.about_license), p.license)
            Fact(stringResource(R.string.about_license_evidence), p.licenseEvidence)
            Fact(stringResource(R.string.about_imported), Instant.ofEpochMilli(p.importDate).atZone(ZoneOffset.UTC).toLocalDate().toString(), latin = true)
            Fact(stringResource(R.string.about_sha), p.textSha256, latin = true)
            Text(stringResource(R.string.about_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ActionChip(icon: Int, label: String, tag: String, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = { Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize)) },
        modifier = Modifier.heightIn(min = 48.dp).testTag(tag),
    )
}

@Composable
private fun LabeledText(label: String, text: String) {
    SectionHeader(label)
    SelectionContainer { Text(text, style = readingStyle()) }
}

@Composable
private fun Fact(label: String, value: String, latin: Boolean = false) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
        SelectionContainer {
            // Latin identifiers are isolated as left-to-right runs (LRI … PDI) inside the Arabic layout.
            Text(
                if (latin) "\u2066$value\u2069" else value,
                style = if (latin) LocalSanadTypography.current.latinLabel else MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
