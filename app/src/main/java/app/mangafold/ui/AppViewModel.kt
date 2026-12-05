package app.mangafold.ui

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.mangafold.MangaFoldApp
import app.mangafold.data.AppSettings
import app.mangafold.data.ExportManager
import app.mangafold.data.FileRecord
import app.mangafold.data.FollowedSeries
import app.mangafold.data.JobRecord
import app.mangafold.domain.Chapter
import app.mangafold.domain.ChapterRanges
import app.mangafold.domain.DownloadOptions
import app.mangafold.domain.JobRequest
import app.mangafold.domain.JobType
import app.mangafold.domain.SeriesListing
import app.mangafold.domain.UrlExtractor
import app.mangafold.engine.EngineException
import app.mangafold.service.DownloadService
import app.mangafold.service.newJobId
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class Tab { DOWNLOAD, LIBRARY, ACTIVITY, READER, SETTINGS }

data class DownloadUiState(
    val url: String = "",
    val loading: Boolean = false,
    val listing: SeriesListing? = null,
    val error: String? = null,
    val browserRequired: Boolean = false,
    val selected: Set<String> = emptySet(),
    val rangeText: String = "",
    val rangeError: Boolean = false,
    val search: String = "",
    val options: DownloadOptions = DownloadOptions(),
    val message: String? = null,
) {
    val chapters: List<Chapter> get() = listing?.chapters.orEmpty()
    val visibleChapters: List<Chapter>
        get() = if (search.isBlank()) chapters else chapters.filter {
            it.title.contains(search, true) || it.numberLabel.contains(search.trim()) || it.group.orEmpty().contains(search, true)
        }
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val g = app as MangaFoldApp

    val tab = MutableStateFlow(Tab.DOWNLOAD)

    val settings: StateFlow<AppSettings> = g.settings.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _dl = MutableStateFlow(DownloadUiState())
    val dl: StateFlow<DownloadUiState> = _dl.asStateFlow()

    val followed: StateFlow<List<FollowedSeries>> =
        g.db.series().observe().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val jobs: StateFlow<List<JobRecord>> =
        g.db.jobs().observe().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val files: StateFlow<List<FileRecord>> =
        g.db.files().observeAll().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val readingProgress: StateFlow<Map<String, app.mangafold.data.ReadingProgress>> =
        g.db.progress().observeAll().map { l -> l.associateBy { it.fileKey } }.stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())
    val engineAvailable: Boolean get() = g.runner.isAvailable()
    val progress = g.coordinator.progress
    val log = g.coordinator.log
    val browserWarning = g.coordinator.browserRequired

    val selectedSeriesUrl = MutableStateFlow<String?>(null)

    private var listJob: Job? = null
    private var optionsLoaded = false

    init {
        viewModelScope.launch {
            val s = g.settings.current()
            _dl.update { it.copy(options = s.options) }
            optionsLoaded = true
        }
    }

    // ---------------------------------------------------------------- Download tab

    fun setUrl(u: String) = _dl.update { it.copy(url = u) }

    fun pasteFromClipboard() {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = cm.primaryClip?.getItemAt(0)?.coerceToText(getApplication())?.toString()
        UrlExtractor.firstUrl(text)?.let { setUrl(it) }
    }

    /** Entry point of the Android share target (ACTION_SEND text/plain). */
    fun onSharedText(text: String?) {
        val url = UrlExtractor.firstUrl(text) ?: return
        tab.value = Tab.DOWNLOAD
        setUrl(url)
        fetch()
    }

    fun fetch() {
        val url = UrlExtractor.firstUrl(_dl.value.url) ?: _dl.value.url.trim()
        if (url.isBlank()) return
        listJob?.cancel()
        _dl.update { it.copy(url = url, loading = true, error = null, browserRequired = false, message = null) }
        listJob = viewModelScope.launch {
            val o = _dl.value.options
            try {
                val listing = g.runner.list(url, o.language, o.scanlator)
                _dl.update {
                    it.copy(loading = false, listing = listing, selected = emptySet(), rangeText = "", rangeError = false, search = "")
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: EngineException) {
                _dl.update { it.copy(loading = false, error = e.message, browserRequired = e.browserRequired, listing = null) }
            } catch (e: Exception) {
                _dl.update { it.copy(loading = false, error = e.message ?: e.javaClass.simpleName, listing = null) }
            }
        }
    }

    fun updateOptions(block: (DownloadOptions) -> DownloadOptions) {
        val before = _dl.value.options
        _dl.update { it.copy(options = block(it.options)) }
        val after = _dl.value.options
        viewModelScope.launch { g.settings.update { s -> s.copy(options = after) } }
        // language / scanlator filter the listing itself: reload it
        if (_dl.value.listing != null && (before.language != after.language || before.scanlator != after.scanlator)) fetch()
    }

    fun setSearch(q: String) = _dl.update { it.copy(search = q) }

    fun toggleChapter(c: Chapter) {
        if (c.locked || c.unnumbered) return
        _dl.update { st ->
            val sel = if (c.key in st.selected) st.selected - c.key else st.selected + c.key
            st.withSelection(sel)
        }
    }

    fun selectAll() = _dl.update { st ->
        st.withSelection(st.visibleChapters.filter { !it.locked && !it.unnumbered }.map { it.key }.toSet() + st.selected)
    }

    fun clearSelection() = _dl.update { it.withSelection(emptySet()) }

    fun setRange(text: String) = _dl.update { st ->
        if (ChapterRanges.isValid(text)) {
            val keys = if (text.isBlank()) emptySet() else ChapterRanges.select(st.chapters, text).map { it.key }.toSet()
            st.copy(rangeText = text, rangeError = false, selected = keys)
        } else st.copy(rangeText = text, rangeError = true)
    }

    private fun DownloadUiState.withSelection(sel: Set<String>): DownloadUiState {
        val chosen = chapters.filter { it.key in sel }
        return copy(selected = sel, rangeText = ChapterRanges.format(chosen, chapters), rangeError = false)
    }

    fun startDownload() {
        val st = _dl.value
        val listing = st.listing ?: return
        val expr = st.rangeText.trim().ifEmpty { "all" }
        if (st.rangeError) return
        val count = ChapterRanges.select(st.chapters, expr).size
        val o = st.options
        enqueue(
            JobRequest(
                newJobId(), JobType.DOWNLOAD, listing.title.ifBlank { st.url }, st.url, expr, o,
                expectedChapters = if (o.bundle || o.volumes.toCli() != null) 0 else count,
            ),
        )
        _dl.update { it.copy(message = null) }
        tab.value = Tab.ACTIVITY
    }

    fun saveToLibrary() {
        val st = _dl.value
        val listing = st.listing ?: return
        viewModelScope.launch {
            g.db.series().upsert(
                FollowedSeries(st.url, listing.title.ifBlank { st.url }, st.options.language, st.options.format.cliValue, System.currentTimeMillis()),
            )
            _dl.update { it.copy(message = "saved") }
        }
    }

    fun consumeMessage() = _dl.update { it.copy(message = null) }

    // ---------------------------------------------------------------- Library tab

    fun syncAll() {
        if (followed.value.isEmpty()) return
        viewModelScope.launch {
            val o = g.settings.current().options
            enqueue(JobRequest(newJobId(), JobType.LIBRARY_SYNC, "series.yaml", null, null, o))
            tab.value = Tab.ACTIVITY
        }
    }

    fun removeSeries(url: String) = viewModelScope.launch {
        g.db.series().delete(url)
        if (selectedSeriesUrl.value == url) selectedSeriesUrl.value = null
    }

    fun openSeriesInDownload(url: String) {
        setUrl(url); tab.value = Tab.DOWNLOAD; fetch()
    }

    fun exportYamlText(): String = runCatching { g.runner.seriesYaml.readText() }.getOrDefault("")

    // ---------------------------------------------------------------- Activity tab

    private fun enqueue(req: JobRequest) {
        g.coordinator.enqueue(req)
        DownloadService.start(getApplication())
    }

    fun cancel() {
        val ctx = getApplication<Application>()
        ctx.startService(Intent(ctx, DownloadService::class.java).setAction(DownloadService.ACTION_CANCEL))
    }

    fun clearHistory() = viewModelScope.launch { g.db.jobs().clear() }

    fun dismissBrowserWarning() = g.coordinator.dismissBrowserWarning()

    fun openExternally(f: FileRecord) {
        val ctx = getApplication<Application>()
        val mime = ExportManager.mimeFor(f.fileName)
        val uri: Uri? = f.localPath?.let { p ->
            val file = File(p)
            if (file.isFile) FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file) else null
        } ?: f.externalUri?.let { Uri.parse(it) }
        if (uri == null) return
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(Intent.createChooser(view, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // ---------------------------------------------------------------- Settings

    fun updateSettings(block: (AppSettings) -> AppSettings) = viewModelScope.launch { g.settings.update(block) }
}
