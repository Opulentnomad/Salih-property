package app.mangafold.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.mangafold.R
import app.mangafold.data.ExportManager
import app.mangafold.data.FileRecord
import app.mangafold.data.FollowedSeries
import app.mangafold.data.JobRecord
import app.mangafold.domain.JobStatus
import app.mangafold.reader.ReaderActivity
import java.io.File
import java.text.DateFormat
import java.util.Date

// ================================================================================================
// Library
// ================================================================================================

@Composable
fun LibraryScreen(vm: AppViewModel, expanded: Boolean) {
    val series by vm.followed.collectAsState()
    val selected by vm.selectedSeriesUrl.collectAsState()
    val files by vm.files.collectAsState()
    val current = series.firstOrNull { it.url == selected }

    Box(Modifier.fillMaxSize()) {
        if (expanded) {
            HingeAwareTwoPane(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                first = { SeriesList(series, selected, vm, Modifier.fillMaxSize()) },
                second = {
                    if (current == null) Text(stringResource(R.string.select_series), Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else SeriesDetail(current, files, vm, Modifier.fillMaxSize().verticalScroll(rememberScrollState()))
                },
            )
        } else {
            SeriesList(series, selected, vm, Modifier.fillMaxSize().padding(horizontal = 16.dp)) { s ->
                // compact: the selected row expands in place
                if (s.url == selected) SeriesDetail(s, files, vm, Modifier.fillMaxWidth())
            }
        }
        ExtendedFloatingActionButton(
            onClick = vm::syncAll,
            icon = { Icon(Icons.Filled.Sync, null) },
            text = { Text(stringResource(R.string.update_all)) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }
}

@Composable
private fun SeriesList(
    series: List<FollowedSeries>, selected: String?, vm: AppViewModel, modifier: Modifier,
    expandedContent: @Composable (FollowedSeries) -> Unit = {},
) {
    if (series.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.library_empty), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(32.dp))
        }
        return
    }
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 8.dp, bottom = 96.dp)) {
        items(series, key = { it.url }) { s ->
            Card(
                Modifier.fillMaxWidth().clickable { vm.selectedSeriesUrl.value = if (selected == s.url) null else s.url },
                colors = CardDefaults.cardColors(
                    containerColor = if (s.url == selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                ),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(s.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(s.url, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    expandedContent(s)
                }
            }
        }
    }
}

@Composable
private fun SeriesDetail(s: FollowedSeries, files: List<FileRecord>, vm: AppViewModel, modifier: Modifier) {
    val ctx = LocalContext.current
    val mine = files.filter { it.seriesTitle.equals(ExportManager.sanitize(s.title), ignoreCase = true) }
    Column(modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(s.title, style = MaterialTheme.typography.headlineSmall)
        val fmt = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        Text(
            stringResource(R.string.last_sync, s.lastSyncAt?.let { fmt.format(Date(it)) } ?: stringResource(R.string.never)),
            style = MaterialTheme.typography.bodyMedium,
        )
        s.language?.let { Text(stringResource(R.string.opt_language) + ": " + it) }
        s.format?.let { Text(stringResource(R.string.opt_format) + ": " + it.uppercase()) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.openSeriesInDownload(s.url) }) { Text(stringResource(R.string.open_in_download)) }
            OutlinedButton(onClick = { vm.removeSeries(s.url) }) {
                Icon(Icons.Filled.Delete, null); Text(stringResource(R.string.remove), Modifier.padding(start = 6.dp))
            }
        }
        if (mine.isNotEmpty()) {
            SectionTitle(stringResource(R.string.downloaded_files, mine.size))
            mine.take(30).forEach { FileRow(it, vm) }
        }
    }
}

// ================================================================================================
// Activity
// ================================================================================================

@Composable
fun ActivityScreen(vm: AppViewModel, expanded: Boolean) {
    if (expanded) {
        HingeAwareTwoPane(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            first = { ActivityList(vm, showLog = false, Modifier.fillMaxSize()) },
            second = { LogPane(vm, Modifier.fillMaxSize().padding(vertical = 8.dp)) },
        )
    } else {
        ActivityList(vm, showLog = true, Modifier.fillMaxSize().padding(horizontal = 16.dp))
    }
}

@Composable
private fun ActivityList(vm: AppViewModel, showLog: Boolean, modifier: Modifier) {
    val progress by vm.progress.collectAsState()
    val jobs by vm.jobs.collectAsState()
    val files by vm.files.collectAsState()
    val warning by vm.browserWarning.collectAsState()
    var logOpen by remember { mutableStateOf(false) }
    val active = progress?.status in setOf(JobStatus.QUEUED, JobStatus.RUNNING, JobStatus.EXPORTING)

    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp)) {
        warning?.let { w -> item { BrowserRequiredCard(w, onDismiss = vm::dismissBrowserWarning) } }
        if (active) progress?.let { p ->
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(p.title, style = MaterialTheme.typography.titleMedium)
                        if (p.currentLabel.isNotBlank()) Text(p.currentLabel, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (p.fraction >= 0f) LinearProgressIndicator(progress = { p.fraction }, Modifier.fillMaxWidth())
                        else LinearProgressIndicator(Modifier.fillMaxWidth())
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (p.status == JobStatus.EXPORTING) stringResource(R.string.exporting) else if (p.totalChapters > 0) "${p.doneChapters}/${p.totalChapters}" else stringResource(R.string.working),
                                Modifier.weight(1f),
                            )
                            Button(onClick = vm::cancel) { Icon(Icons.Filled.Cancel, null); Text(stringResource(R.string.cancel), Modifier.padding(start = 6.dp)) }
                        }
                    }
                }
            }
        }
        if (showLog) item {
            TextButton(onClick = { logOpen = !logOpen }) { Text(stringResource(if (logOpen) R.string.hide_log else R.string.show_log)) }
            if (logOpen) LogPane(vm, Modifier.fillMaxWidth().padding(bottom = 8.dp), height = 260)
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle(stringResource(R.string.history), Modifier.weight(1f))
                if (jobs.isNotEmpty()) TextButton(onClick = vm::clearHistory) { Text(stringResource(R.string.clear)) }
            }
        }
        if (jobs.isEmpty()) item { Text(stringResource(R.string.history_empty), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(jobs, key = { it.id }) { j -> JobCard(j, files.filter { it.jobId == j.id }, vm) }
    }
}

@Composable
private fun JobCard(j: JobRecord, files: List<FileRecord>, vm: AppViewModel) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(j.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val color = when (j.status) {
                JobStatus.DONE.name -> MaterialTheme.colorScheme.primary
                JobStatus.RUNNING.name, JobStatus.EXPORTING.name, JobStatus.QUEUED.name -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.error
            }
            Text(statusLabel(j.status) + if (j.message.isNotBlank()) " — ${j.message}" else "", color = color, style = MaterialTheme.typography.bodyMedium)
            Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(j.startedAt)), style = MaterialTheme.typography.labelSmall)
            files.take(40).forEach { FileRow(it, vm) }
            if (files.size > 40) Text("+${files.size - 40}", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun statusLabel(status: String): String = stringResource(
    when (status) {
        JobStatus.DONE.name -> R.string.status_done
        JobStatus.FAILED.name -> R.string.status_failed
        JobStatus.CANCELLED.name -> R.string.status_cancelled
        JobStatus.NEEDS_BROWSER.name -> R.string.status_needs_browser
        JobStatus.EXPORTING.name -> R.string.exporting
        else -> R.string.status_running
    },
)

/** "Read Now" (cbz / pdf, built-in reader) and "Open externally" for one finished file. */
@Composable
fun FileRow(f: FileRecord, vm: AppViewModel) {
    val ctx = LocalContext.current
    val readable = f.localPath != null && f.format in setOf("cbz", "pdf") && File(f.localPath).isFile
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(f.fileName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(android.text.format.Formatter.formatShortFileSize(ctx, f.sizeBytes) + " · " + f.format.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (readable) TextButton(onClick = { ReaderActivity.open(ctx, f.localPath!!) }) {
            Icon(Icons.Filled.AutoStories, null); Text(stringResource(R.string.read_now), Modifier.padding(start = 4.dp))
        }
        if (f.format != "raw") TextButton(onClick = { vm.openExternally(f) }) {
            Icon(Icons.Filled.OpenInNew, null); Text(stringResource(R.string.open_externally), Modifier.padding(start = 4.dp))
        }
    }
}

/** Live engine console: monospace, auto-scrolls to the newest line. */
@Composable
private fun LogPane(vm: AppViewModel, modifier: Modifier, height: Int? = null) {
    val log by vm.log.collectAsState()
    val state = rememberLazyListState()
    LaunchedEffect(log.size) { if (log.isNotEmpty()) state.scrollToItem(log.size - 1) }
    Card(if (height != null) modifier.height(height.dp) else modifier, colors = CardDefaults.cardColors(containerColor = Color0)) {
        if (log.isEmpty()) {
            Text(stringResource(R.string.log_empty), Modifier.padding(16.dp), color = androidx.compose.ui.graphics.Color(0xFF9E9E9E), fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(10.dp), state = state) {
                items(log.size) { i ->
                    val line = log[i]
                    val c = when {
                        line.startsWith("- error") || line.startsWith("Error") || line.startsWith("export failed") -> androidx.compose.ui.graphics.Color(0xFFFF8A80)
                        line.startsWith("- skipping") -> androidx.compose.ui.graphics.Color(0xFFFFD180)
                        line.contains("saved file") -> androidx.compose.ui.graphics.Color(0xFFA5D6A7)
                        else -> androidx.compose.ui.graphics.Color(0xFFE0E0E0)
                    }
                    Text(line, color = c, fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 16.sp)
                }
            }
        }
    }
}

private val Color0 = androidx.compose.ui.graphics.Color(0xFF101010)
