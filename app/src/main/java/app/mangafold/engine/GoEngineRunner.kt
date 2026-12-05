package app.mangafold.engine

import android.content.Context
import android.net.ConnectivityManager
import app.mangafold.domain.AnsiStripper
import app.mangafold.domain.BrowserRequirementDetector
import app.mangafold.domain.DownloadOptions
import app.mangafold.domain.EngineEvent
import app.mangafold.domain.ListingParser
import app.mangafold.domain.ProgressParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** What a process emitted while running. */
sealed interface EngineOutput {
    data class Line(val text: String, val event: EngineEvent?) : EngineOutput
    data class Exit(val code: Int) : EngineOutput
}

class EngineException(
    message: String,
    val browserRequired: Boolean = false,
    val exitCode: Int = -1,
) : Exception(message)

/**
 * Runs the embedded Go engine (elboletaire/manga-downloader) as a child process.
 * The binary ships as `libmangadownloader.so` so Android extracts it executable into nativeLibraryDir.
 */
class GoEngineRunner(
    private val context: Context,
    var cookieBridge: CookieBridge = CookieBridge.None,
) {

    val binary: File get() = File(context.applicationInfo.nativeLibraryDir, BINARY_NAME)

    fun isAvailable(): Boolean = binary.isFile && binary.canExecute()

    /** Config root handed to the engine as HOME / XDG_CONFIG_HOME; `series.yaml` lives under it. */
    val homeDir: File get() = File(context.filesDir, "engine-home").also { it.mkdirs() }
    val seriesYaml: File
        get() = File(homeDir, ".config/manga-downloader").also { it.mkdirs() }.let { File(it, "series.yaml") }

    // ---- 1. discovery -------------------------------------------------------------------------

    /** `list --json <url>`: series title, chapters, volumes, languages and scanlation groups. */
    suspend fun list(url: String, language: String? = null, scanlator: String? = null): app.mangafold.domain.SeriesListing =
        withContext(Dispatchers.IO) {
            val args = buildList {
                add("list"); add("--json")
                language?.takeIf { it.isNotBlank() }?.let { add("--language=$it") }
                scanlator?.takeIf { it.isNotBlank() }?.let { add("--scanlator=$it") }
                add(url)
            }
            val proc = start(args, cookieUrl = url)
            try {
                coroutineScope {
                    val err = async { proc.errorStream.bufferedReader().readText() }
                    val out = async { proc.inputStream.bufferedReader().readText() }
                    val code = runInterruptible { proc.waitFor() }
                    val stdout = out.await()
                    val stderr = AnsiStripper.strip(err.await()).trim()
                    if (code != 0) {
                        val msg = stderr.ifBlank { "engine exited with code $code" }
                        throw EngineException(msg, BrowserRequirementDetector.isBrowserRequired(msg), code)
                    }
                    ListingParser.parse(stdout)
                }
            } finally {
                proc.destroy()
            }
        }

    // ---- 2/3. download / library, with live progress -------------------------------------------

    /** Downloads [chapters] of [url] into [stagingDir] (`--series-folder` keeps one folder per series). */
    fun download(url: String, chapters: String, options: DownloadOptions, stagingDir: File): Flow<EngineOutput> =
        run(buildDownloadArgs(url, chapters, options, stagingDir), url)

    /** `manga-downloader library <series.yaml> -o <staging>` — updates every followed series. */
    fun librarySync(yamlFile: File, stagingDir: File): Flow<EngineOutput> =
        run(listOf("library", "-o", stagingDir.absolutePath, yamlFile.absolutePath))

    private fun run(args: List<String>, cookieUrl: String? = null): Flow<EngineOutput> = flow {
        val proc = start(args, mergeStderr = true, cookieUrl = cookieUrl)
        try {
            val reader = proc.inputStream.bufferedReader()
            while (true) {
                currentCoroutineContext().ensureActive()
                val raw = runInterruptible { reader.readLine() } ?: break
                val clean = AnsiStripper.strip(raw)
                if (clean.isBlank()) continue
                emit(EngineOutput.Line(clean, ProgressParser.parse(clean)))
            }
            emit(EngineOutput.Exit(runInterruptible { proc.waitFor() }))
        } finally {
            if (proc.isAlive) {
                proc.destroy() // SIGTERM: upstream's interrupt handler cleans up and exits 143
                withContext(kotlinx.coroutines.NonCancellable) {
                    repeat(20) { if (proc.isAlive) delay(100) }
                    if (proc.isAlive) proc.destroyForcibly()
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun <T> runInterruptible(block: () -> T): T =
        kotlinx.coroutines.runInterruptible(Dispatchers.IO, block = block)

    private suspend fun start(args: List<String>, mergeStderr: Boolean = false, cookieUrl: String? = null): Process {
        val cookies = cookieUrl?.let { cookieBridge.cookieHeaderFor(it) }
        if (!isAvailable()) {
            throw EngineException("The Go engine (libmangadownloader.so) is missing from this build: ${binary.absolutePath}")
        }
        val pb = ProcessBuilder(listOf(binary.absolutePath) + args)
        pb.redirectErrorStream(mergeStderr)
        pb.directory(context.cacheDir)
        pb.environment().apply {
            put("HOME", homeDir.absolutePath)
            put("XDG_CONFIG_HOME", File(homeDir, ".config").also { it.mkdirs() }.absolutePath)
            put("TMPDIR", context.cacheDir.absolutePath)
            put("TERM", "dumb")
            put("NO_COLOR", "1")
            put("MANGAFOLD_DNS", dnsServers())
            cookies?.let { put("MANGAFOLD_COOKIES", it) }
        }
        return try {
            pb.start()
        } catch (e: IOException) {
            throw EngineException("Could not start the engine: ${e.message}")
        }
    }

    /** DNS servers of the active network, consumed by the Go overlay (Android has no resolv.conf). */
    private fun dnsServers(): String = try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork
        cm.getLinkProperties(net)?.dnsServers?.joinToString(",") { it.hostAddress.orEmpty() }.orEmpty()
    } catch (_: Exception) {
        ""
    }

    companion object {
        const val BINARY_NAME = "libmangadownloader.so"

        /** Builds the CLI arguments for a download. `--flag=value` is used so values like `-1` are not parsed as flags. */
        fun buildDownloadArgs(url: String, chapters: String, o: DownloadOptions, staging: File): List<String> = buildList {
            add("--format=${o.format.cliValue}")
            add("--series-folder")
            add("--output-dir=${staging.absolutePath}")
            add("--reading-direction=${o.readingDirection.cliValue}")
            add("--convert-images=${o.convertImages.cliValue}")
            add("--concurrency=${o.concurrencyChapters.coerceIn(1, 5)}")
            add("--concurrency-pages=${o.concurrencyPages.coerceIn(1, 10)}")
            if (o.bundle) add("--bundle")
            if (o.skipExisting) add("--skip-existing")
            o.volumes.toCli()?.let { add("--volumes=$it") }
            o.language?.takeIf { it.isNotBlank() }?.let { add("--language=$it") }
            o.scanlator?.takeIf { it.isNotBlank() }?.let { add("--scanlator=$it") }
            o.skipPages.takeIf { it.isNotBlank() }?.let { add("--skip-pages=$it") }
            add(url)
            add(chapters.ifBlank { "all" })
        }
    }
}
