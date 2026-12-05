package app.mangafold.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.mangafold.R
import app.mangafold.domain.Chapter
import app.mangafold.domain.ConvertImages
import app.mangafold.domain.OutputFormat
import app.mangafold.domain.ReadingDirection
import app.mangafold.domain.VolumeMode

@Composable
fun DownloadScreen(vm: AppViewModel, expanded: Boolean) {
    val st by vm.dl.collectAsState()
    if (expanded) {
        // inner screen: controls on one side of the hinge, chapters on the other
        HingeAwareTwoPane(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            first = {
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    controlsItems(vm, st)
                }
            },
            second = { ChapterPane(vm, st, Modifier.fillMaxSize()) },
        )
    } else {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            controlsItems(vm, st)
            if (st.listing != null) {
                item { ChapterToolbar(vm, st) }
                chapterItems(vm, st)
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.controlsItems(vm: AppViewModel, st: DownloadUiState) {
    item { UrlBar(vm, st) }
    if (st.error != null) {
        item {
            if (st.browserRequired) BrowserRequiredCard(st.error)
            else Text(st.error, color = MaterialTheme.colorScheme.error)
        }
    }
    if (st.listing != null) {
        item { MetaCard(st) }
        item { OptionsPanel(vm, st) }
        item { ActionButtons(vm, st) }
    }
}

@Composable
private fun UrlBar(vm: AppViewModel, st: DownloadUiState) {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = st.url, onValueChange = vm::setUrl, modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.url_hint)) }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onGo = { vm.fetch() }),
            trailingIcon = {
                IconButton(onClick = vm::pasteFromClipboard) { Icon(Icons.Filled.ContentPaste, stringResource(R.string.paste)) }
            },
        )
        Button(onClick = vm::fetch, enabled = st.url.isNotBlank() && !st.loading, modifier = Modifier.fillMaxWidth()) {
            if (st.loading) CircularProgressIndicator(Modifier.padding(end = 8.dp).size(18.dp), strokeWidth = 2.dp)
            Text(stringResource(if (st.loading) R.string.loading else R.string.fetch_chapters))
        }
    }
}

@Composable
private fun MetaCard(st: DownloadUiState) {
    val l = st.listing ?: return
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(l.title, style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.meta_line, l.grabber, l.chapters.size, l.chapters.count { it.locked }),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (l.languageOptions.isNotEmpty()) Text(stringResource(R.string.meta_languages, l.languageOptions.joinToString()), style = MaterialTheme.typography.bodySmall)
            if (l.scanlatorOptions.isNotEmpty()) Text(stringResource(R.string.meta_groups, l.scanlatorOptions.size), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun OptionsPanel(vm: AppViewModel, st: DownloadUiState) {
    val o = st.options
    val l = st.listing
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionTitle(stringResource(R.string.opt_format))
            ChipChoice(OutputFormat.entries, o.format, { it.name }) { f -> vm.updateOptions { it.copy(format = f) } }

            SectionTitle(stringResource(R.string.opt_volumes))
            val volKinds = listOf("off", "auto", "parts", "custom")
            val kind = when (o.volumes) { VolumeMode.Off -> "off"; VolumeMode.Auto -> "auto"; VolumeMode.Parts -> "parts"; is VolumeMode.Custom -> "custom" }
            ChipChoice(volKinds, kind, {
                when (it) { "off" -> stringResource(R.string.volumes_off); "auto" -> stringResource(R.string.volumes_auto); "parts" -> stringResource(R.string.volumes_parts); else -> stringResource(R.string.volumes_custom) }
            }) { k ->
                vm.updateOptions {
                    it.copy(volumes = when (k) {
                        "auto" -> VolumeMode.Auto
                        "parts" -> VolumeMode.Parts
                        "custom" -> VolumeMode.Custom((it.volumes as? VolumeMode.Custom)?.ranges ?: l?.volumes.orEmpty())
                        else -> VolumeMode.Off
                    })
                }
            }
            (o.volumes as? VolumeMode.Custom)?.let { c ->
                OutlinedTextField(
                    value = c.ranges, onValueChange = { v -> vm.updateOptions { it.copy(volumes = VolumeMode.Custom(v)) } },
                    label = { Text(stringResource(R.string.volumes_ranges_hint)) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
            }
            SwitchRow(stringResource(R.string.opt_bundle), o.bundle, { b -> vm.updateOptions { it.copy(bundle = b) } }, stringResource(R.string.opt_bundle_desc))
            SwitchRow(stringResource(R.string.opt_skip_existing), o.skipExisting, { b -> vm.updateOptions { it.copy(skipExisting = b) } })

            if (l != null && l.languageOptions.isNotEmpty()) {
                SectionTitle(stringResource(R.string.opt_language))
                val values = buildList { add(""); addAll(l.languageOptions); if (l.languages?.all == true) add("all") }
                ChipChoice(values, o.language.orEmpty(), { if (it.isEmpty()) stringResource(R.string.any) else it }) { v ->
                    vm.updateOptions { it.copy(language = v.ifEmpty { null }) }
                }
            }
            if (l != null && l.scanlatorOptions.isNotEmpty()) {
                SectionTitle(stringResource(R.string.opt_scanlator))
                val values = buildList { add(""); addAll(l.scanlatorOptions) }
                ChipChoice(values, o.scanlator.orEmpty(), { if (it.isEmpty()) stringResource(R.string.any) else it }) { v ->
                    vm.updateOptions { it.copy(scanlator = v.ifEmpty { null }) }
                }
            }

            SectionTitle(stringResource(R.string.opt_convert))
            ChipChoice(ConvertImages.entries, o.convertImages, { it.name.lowercase() }) { c -> vm.updateOptions { it.copy(convertImages = c) } }
            SectionTitle(stringResource(R.string.opt_direction))
            ChipChoice(ReadingDirection.entries, o.readingDirection, { it.name }) { d -> vm.updateOptions { it.copy(readingDirection = d) } }
            OutlinedTextField(
                value = o.skipPages, onValueChange = { v -> vm.updateOptions { it.copy(skipPages = v) } },
                label = { Text(stringResource(R.string.opt_skip_pages)) }, supportingText = { Text(stringResource(R.string.opt_skip_pages_desc)) },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ActionButtons(vm: AppViewModel, st: DownloadUiState) {
    val count = if (st.rangeText.isBlank()) st.chapters.count { !it.locked && !it.unnumbered } else st.selected.size
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 12.dp)) {
        Button(onClick = vm::startDownload, enabled = !st.rangeError, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Download, null)
            Text(stringResource(R.string.download_n, count), Modifier.padding(start = 8.dp))
        }
        OutlinedButton(onClick = vm::saveToLibrary, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Bookmark, null)
            Text(stringResource(R.string.save_to_library), Modifier.padding(start = 8.dp))
        }
        if (st.message == "saved") Text(stringResource(R.string.saved_to_library), color = MaterialTheme.colorScheme.primary)
    }
}

// ------------------------------------------------------------------------------------------------
// chapters
// ------------------------------------------------------------------------------------------------

@Composable
private fun ChapterPane(vm: AppViewModel, st: DownloadUiState, modifier: Modifier) {
    if (st.listing == null) {
        Text(stringResource(R.string.no_listing), Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        item { ChapterToolbar(vm, st) }
        chapterItems(vm, st)
    }
}

@Composable
private fun ChapterToolbar(vm: AppViewModel, st: DownloadUiState) {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = st.rangeText, onValueChange = vm::setRange, singleLine = true, modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.range_hint)) }, isError = st.rangeError,
            supportingText = { Text(stringResource(if (st.rangeError) R.string.range_invalid else R.string.range_help)) },
        )
        OutlinedTextField(
            value = st.search, onValueChange = vm::setSearch, singleLine = true, modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Filled.Search, null) }, label = { Text(stringResource(R.string.search_chapters)) },
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = vm::selectAll) { Text(stringResource(R.string.select_all)) }
            TextButton(onClick = vm::clearSelection) { Text(stringResource(R.string.clear)) }
            Text(stringResource(R.string.n_selected, st.selected.size), Modifier.weight(1f).padding(start = 8.dp), style = MaterialTheme.typography.labelMedium)
        }
        HorizontalDivider()
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.chapterItems(vm: AppViewModel, st: DownloadUiState) {
    items(st.visibleChapters, key = { it.key }) { c -> ChapterRow(c, c.key in st.selected) { vm.toggleChapter(c) } }
}

@Composable
private fun ChapterRow(c: Chapter, checked: Boolean, onToggle: () -> Unit) {
    val enabled = !c.locked && !c.unnumbered
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onToggle).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() }, enabled = enabled)
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.chapter_label, c.numberLabel) + if (c.title.isNotBlank()) " — ${c.title}" else "",
                style = MaterialTheme.typography.bodyLarge, maxLines = 2,
            )
            val sub = listOfNotNull(c.language, c.group, c.volume.takeIf { it > 0 }?.let { "Vol. $it" }).joinToString(" · ")
            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (c.locked) Icon(Icons.Filled.Lock, stringResource(R.string.locked), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
