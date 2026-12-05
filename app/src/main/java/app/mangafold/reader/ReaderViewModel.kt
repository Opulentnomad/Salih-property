package app.mangafold.reader

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.mangafold.MangaFoldApp
import app.mangafold.data.AppSettings
import app.mangafold.data.ReaderMode
import app.mangafold.data.ReadingProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface ReaderState {
    data object Loading : ReaderState
    data class Error(val message: String) : ReaderState
    data class Ready(val title: String, val pageCount: Int, val isPdf: Boolean, val startPage: Int) : ReaderState
}

@OptIn(FlowPreview::class)
class ReaderViewModel(app: Application) : AndroidViewModel(app) {
    private val g = app as MangaFoldApp
    private var source: PageSource? = null
    private var fileKey: String = ""

    private val _state = MutableStateFlow<ReaderState>(ReaderState.Loading)
    val state: StateFlow<ReaderState> = _state.asStateFlow()

    /** Page the reader is on (first page of the visible spread / item). Survives mode switches. */
    val page = MutableStateFlow(0)

    val settings: StateFlow<AppSettings> = g.settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val cache = object : LruCache<String, Bitmap>(((Runtime.getRuntime().maxMemory() / 6).coerceAtMost(256L * 1024 * 1024)).toInt()) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    init {
        // persist progress per file, debounced so fast scrubbing doesn't hammer the DB
        viewModelScope.launch {
            page.debounce(400).distinctUntilChanged().collect { p ->
                val s = _state.value as? ReaderState.Ready ?: return@collect
                if (fileKey.isNotEmpty()) g.db.progress().upsert(ReadingProgress(fileKey, p, s.pageCount, System.currentTimeMillis()))
            }
        }
    }

    /** Opens a file from the in-app library (path) or any document Uri (copied to cache first). */
    fun open(path: String?, uri: Uri?, displayName: String?) {
        if (_state.value !is ReaderState.Loading || source != null) return
        viewModelScope.launch {
            try {
                val (file, key) = withContext(Dispatchers.IO) { resolve(path, uri, displayName) }
                val name = file.name.lowercase()
                val src: PageSource = withContext(Dispatchers.IO) {
                    when {
                        name.endsWith(".pdf") -> PdfPageSource(file)
                        name.endsWith(".cbz") || name.endsWith(".zip") -> CbzPageSource(file)
                        else -> throw IllegalArgumentException(g.getString(app.mangafold.R.string.reader_unsupported))
                    }
                }
                if (src.pageCount == 0) { src.close(); throw IllegalArgumentException(g.getString(app.mangafold.R.string.reader_empty)) }
                source = src
                fileKey = key
                val saved = g.db.progress().get(key)?.page?.coerceIn(0, src.pageCount - 1) ?: 0
                page.value = saved
                _state.value = ReaderState.Ready(file.nameWithoutExtension, src.pageCount, name.endsWith(".pdf"), saved)
            } catch (e: Exception) {
                _state.value = ReaderState.Error(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    private fun resolve(path: String?, uri: Uri?, displayName: String?): Pair<File, String> {
        if (path != null) return File(path) to path
        requireNotNull(uri) { "no file" }
        val name = (displayName ?: uri.lastPathSegment ?: "document").substringAfterLast('/')
        val dir = File(g.cacheDir, "reader").apply { mkdirs() }
        val target = File(dir, "${uri.toString().hashCode().toUInt()}_$name")
        if (!target.isFile) {
            g.contentResolver.openInputStream(uri)!!.use { input -> target.outputStream().use { input.copyTo(it) } }
        }
        return target to uri.toString()
    }

    fun cached(index: Int, width: Int): Bitmap? = cache.get("$index@$width")

    suspend fun loadPage(index: Int, maxWidth: Int, maxHeight: Int): Bitmap? {
        val key = "$index@$maxWidth"
        cache.get(key)?.let { return it }
        val bmp = withContext(Dispatchers.IO) { source?.load(index, maxWidth, maxHeight) } ?: return null
        cache.put(key, bmp)
        return bmp
    }

    suspend fun aspect(index: Int): Float = withContext(Dispatchers.IO) { source?.aspect(index) } ?: 0.7f

    fun setMode(m: ReaderMode) = viewModelScope.launch { g.settings.update { it.copy(readerMode = m) } }
    fun setRtl(rtl: Boolean) = viewModelScope.launch { g.settings.update { it.copy(readerRtl = rtl) } }

    override fun onCleared() {
        // flush the last position synchronously-ish: the debounce may not have fired yet
        val s = _state.value as? ReaderState.Ready
        if (s != null && fileKey.isNotEmpty()) {
            val p = ReadingProgress(fileKey, page.value, s.pageCount, System.currentTimeMillis())
            g.appScope.launch { g.db.progress().upsert(p) }
        }
        source?.close()
        cache.evictAll()
    }
}
