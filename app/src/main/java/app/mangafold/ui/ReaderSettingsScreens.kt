package app.mangafold.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.mangafold.R
import app.mangafold.data.ReaderMode
import app.mangafold.data.ThemeMode
import app.mangafold.domain.ConvertImages
import app.mangafold.domain.OutputFormat
import app.mangafold.domain.ReadingDirection
import app.mangafold.reader.ReaderActivity
import java.io.File

// ================================================================================================
// Reader tab: continue reading + in-app library of CBZ / PDF files
// ================================================================================================

@Composable
fun ReaderHomeScreen(vm: AppViewModel) {
    val ctx = LocalContext.current
    val files by vm.files.collectAsState()
    val progress by vm.readingProgress.collectAsState()
    val readable = files.filter { it.localPath != null && it.format in setOf("cbz", "pdf") && File(it.localPath).isFile }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) ReaderActivity.open(ctx, uri)
    }
    val wide = isExpandedWidth()

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = if (wide) 32.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp),
    ) {
        item {
            Text(stringResource(R.string.tab_reader), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.reader_blurb), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Button(
                onClick = { picker.launch(arrayOf("application/pdf", "application/vnd.comicbook+zip", "application/zip", "application/x-cbz", "application/octet-stream")) },
                modifier = Modifier.fillMaxWidth(),
            ) { Icon(Icons.Filled.FolderOpen, null); Text(stringResource(R.string.open_file), Modifier.padding(start = 8.dp)) }
        }
        val last = readable.mapNotNull { f -> progress[f.localPath]?.let { f to it } }.maxByOrNull { it.second.updatedAt }
        if (last != null) item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.continue_reading), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(last.first.fileName, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.page_of, last.second.page + 1, last.second.pageCount), style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { ReaderActivity.open(ctx, last.first.localPath!!) }) { Text(stringResource(R.string.resume)) }
                }
            }
        }
        if (readable.isEmpty()) item {
            Text(stringResource(R.string.reader_empty_library), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
        }
        items(readable, key = { it.id }) { f ->
            val p = progress[f.localPath]
            Card(Modifier.fillMaxWidth(), onClick = { ReaderActivity.open(ctx, f.localPath!!) }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoStories, null, Modifier.padding(end = 12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(f.fileName, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(f.seriesTitle + " · " + f.format.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (p != null && p.pageCount > 0) {
                            LinearProgressIndicator(progress = { ((p.page + 1).toFloat() / p.pageCount).coerceIn(0f, 1f) }, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

// ================================================================================================
// Settings
// ================================================================================================

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val ctx = LocalContext.current
    val s by vm.settings.collectAsState()
    val wide = isExpandedWidth()

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            vm.updateSettings { it.copy(exportTreeUri = uri.toString()) }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = if (wide) 48.dp else 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.tab_settings), style = MaterialTheme.typography.headlineSmall)

        SectionTitle(stringResource(R.string.set_output))
        Text(
            s.exportTreeUri?.let { Uri.parse(it).lastPathSegment ?: it } ?: stringResource(R.string.set_output_default),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { folderPicker.launch(null) }) { Text(stringResource(R.string.choose_folder)) }
            if (s.exportTreeUri != null) OutlinedButton(onClick = { vm.updateSettings { it.copy(exportTreeUri = null) } }) { Text(stringResource(R.string.use_downloads)) }
        }
        SwitchRow(stringResource(R.string.keep_in_app), s.keepInAppCopy, { b -> vm.updateSettings { it.copy(keepInAppCopy = b) } }, stringResource(R.string.keep_in_app_desc))

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        SectionTitle(stringResource(R.string.set_defaults))
        Text(stringResource(R.string.opt_format))
        ChipChoice(OutputFormat.entries, s.options.format, { it.name }) { f -> vm.updateSettings { it.copy(options = it.options.copy(format = f)) } }
        Text(stringResource(R.string.opt_convert))
        ChipChoice(ConvertImages.entries, s.options.convertImages, { it.name.lowercase() }) { c -> vm.updateSettings { it.copy(options = it.options.copy(convertImages = c)) } }
        Text(stringResource(R.string.opt_direction))
        ChipChoice(ReadingDirection.entries, s.options.readingDirection, { it.name }) { d -> vm.updateSettings { it.copy(options = it.options.copy(readingDirection = d)) } }
        SwitchRow(stringResource(R.string.opt_skip_existing), s.options.skipExisting, { b -> vm.updateSettings { it.copy(options = it.options.copy(skipExisting = b)) } })
        Text(stringResource(R.string.conc_chapters, s.options.concurrencyChapters))
        Slider(
            value = s.options.concurrencyChapters.toFloat(), valueRange = 1f..5f, steps = 3,
            onValueChange = { v -> vm.updateSettings { it.copy(options = it.options.copy(concurrencyChapters = v.toInt())) } },
        )
        Text(stringResource(R.string.conc_pages, s.options.concurrencyPages))
        Slider(
            value = s.options.concurrencyPages.toFloat(), valueRange = 1f..10f, steps = 8,
            onValueChange = { v -> vm.updateSettings { it.copy(options = it.options.copy(concurrencyPages = v.toInt())) } },
        )

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        SectionTitle(stringResource(R.string.set_reader))
        ChipChoice(ReaderMode.entries, s.readerMode, {
            stringResource(when (it) { ReaderMode.AUTO -> R.string.mode_auto; ReaderMode.DOUBLE -> R.string.mode_double; ReaderMode.SINGLE -> R.string.mode_single; ReaderMode.WEBTOON -> R.string.mode_webtoon })
        }) { m -> vm.updateSettings { it.copy(readerMode = m) } }
        SwitchRow(stringResource(R.string.reader_rtl), s.readerRtl, { b -> vm.updateSettings { it.copy(readerRtl = b) } }, stringResource(R.string.reader_rtl_desc))
        SwitchRow(stringResource(R.string.reader_cover_alone), s.coverAlone, { b -> vm.updateSettings { it.copy(coverAlone = b) } }, stringResource(R.string.reader_cover_alone_desc))

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        SectionTitle(stringResource(R.string.set_appearance))
        ChipChoice(ThemeMode.entries, s.theme, {
            stringResource(when (it) { ThemeMode.SYSTEM -> R.string.theme_system; ThemeMode.LIGHT -> R.string.theme_light; ThemeMode.DARK -> R.string.theme_dark })
        }) { t -> vm.updateSettings { it.copy(theme = t) } }
        SwitchRow(stringResource(R.string.oled_dark), s.oledDark, { b -> vm.updateSettings { it.copy(oledDark = b) } }, stringResource(R.string.oled_dark_desc))
        SwitchRow(stringResource(R.string.dynamic_color), s.dynamicColor, { b -> vm.updateSettings { it.copy(dynamicColor = b) } })
        Text(stringResource(R.string.language))
        ChipChoice(listOf("system", "ar", "en"), s.language, {
            stringResource(when (it) { "ar" -> R.string.lang_arabic; "en" -> R.string.lang_english; else -> R.string.lang_system })
        }) { l ->
            vm.updateSettings { it.copy(language = l) }
            // written synchronously: attachBaseContext reads it on the recreate() that follows
            ctx.getSharedPreferences("boot", android.content.Context.MODE_PRIVATE).edit().putString("lang", l).commit()
            (ctx as? android.app.Activity)?.let { a -> a.window.decorView.post { a.recreate() } }
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        SectionTitle(stringResource(R.string.about))
        Text(
            stringResource(if (vm.engineAvailable) R.string.engine_ok else R.string.engine_missing),
            color = if (vm.engineAvailable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        )
        Text(stringResource(R.string.about_text), style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/elboletaire/manga-downloader"))) }) {
            Text(stringResource(R.string.upstream_link))
        }
        Text(stringResource(R.string.license_text), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
