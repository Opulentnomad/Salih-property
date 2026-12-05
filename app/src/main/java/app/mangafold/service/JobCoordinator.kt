package app.mangafold.service

import android.content.Context
import app.mangafold.R
import app.mangafold.data.AppDatabase
import app.mangafold.data.ExportManager
import app.mangafold.data.FileRecord
import app.mangafold.data.JobRecord
import app.mangafold.data.SettingsStore
import app.mangafold.domain.BrowserRequirementDetector
import app.mangafold.domain.DownloadOptions
import app.mangafold.domain.EngineEvent
import app.mangafold.domain.JobProgress
import app.mangafold.domain.JobRequest
import app.mangafold.domain.JobStatus
import app.mangafold.domain.JobType
import app.mangafold.domain.SeriesEntry
import app.mangafold.domain.SeriesFile
import app.mangafold.domain.SeriesYaml
import app.mangafold.engine.EngineException
import app.mangafold.engine.EngineOutput
import app.mangafold.engine.GoEngineRunner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.File
import java.util.ArrayDeque

/**
 * Owns the job queue and runs one engine job at a time. The foreground service hosts [processQueue];
 * the UI only observes the exposed StateFlows.
 */
class JobCoordinator(
    private val context: Context,
    private val runner: GoEngineRunner,
    private val exporter: ExportManager,
    private val db: AppDatabase,
    private val settings: SettingsStore,
) {
    private val queue = ArrayDeque<JobRequest>()
    private val lock = Any()
    private var currentJob: Job? = null
    @Volatile private var cancelRequested = false

    private val _progress = MutableStateFlow<JobProgress?>(null)
    val progress: StateFlow<JobProgress?> = _progress.asStateFlow()

    private val _log = MutableStateFlow<List<String>>(emptyList())
    /** Last [MAX_LOG] engine lines, for the Activity tab's monospace console. */
    val log: StateFlow<List<String>> = _log.asStateFlow()

    private val _queued = MutableStateFlow(0)
    val queued: StateFlow<Int> = _queued.asStateFlow()

    /** Set when the last job hit a site that needs desktop Chromium (UI shows the explanation card). */
    private val _browserRequired = MutableStateFlow<String?>(null)
    val browserRequired: StateFlow<String?> = _browserRequired.asStateFlow()

    fun dismissBrowserWarning() { _browserRequired.value = null }

    fun enqueue(req: JobRequest) {
        synchronized(lock) { queue.add(req); _queued.value = queue.size }
    }

    fun cancelCurrent() {
        cancelRequested = true
        currentJob?.cancel(CancellationException("cancelled by user"))
    }

    fun hasQueued(): Boolean = synchronized(lock) { queue.isNotEmpty() }

    fun hasWork(): Boolean = synchronized(lock) { queue.isNotEmpty() } || _progress.value?.status in ACTIVE

    /** Drains the queue; called from the service's scope. */
    suspend fun processQueue(scope: CoroutineScope) {
        while (true) {
            val next = synchronized(lock) { queue.poll().also { _queued.value = queue.size } } ?: break
            cancelRequested = false
            val job = scope.launch { runJob(next) }
            currentJob = job
            job.join()
            currentJob = null
        }
    }

    // ------------------------------------------------------------------------------------------

    private suspend fun runJob(req: JobRequest) {
        val started = System.currentTimeMillis()
        val staging = File(context.cacheDir, "staging/${req.id}").apply { deleteRecursively(); mkdirs() }
        _log.value = emptyList()
        var state = JobProgress(req.id, req.title, req.type, JobStatus.RUNNING, totalChapters = req.expectedChapters)
        publish(state)
        db.jobs().upsert(JobRecord(req.id, req.title, req.url, req.type.name, JobStatus.RUNNING.name, started, totalChapters = state.totalChapters))

        var exitCode = -1
        var lastError = ""
        var browserLine: String? = null
        var failures = 0
        var cancelled = false

        try {
            val flow = when (req.type) {
                JobType.DOWNLOAD -> runner.download(req.url!!, req.chapters ?: "all", req.options, staging)
                JobType.LIBRARY_SYNC -> {
                    val followed = db.series().all()
                    val yaml = SeriesYaml.write(
                        SeriesFile(
                            req.options,
                            followed.map { SeriesEntry(it.url, it.language, it.format?.let { f -> app.mangafold.domain.OutputFormat.fromCli(f) }) },
                        ),
                        staging.absolutePath,
                    )
                    runner.seriesYaml.writeText(yaml)
                    runner.librarySync(runner.seriesYaml, staging)
                }
            }
            flow.collect { out ->
                when (out) {
                    is EngineOutput.Line -> {
                        appendLog(out.text)
                        if (browserLine == null && BrowserRequirementDetector.isBrowserRequired(out.text)) browserLine = out.text
                        state = when (val e = out.event) {
                            is EngineEvent.Downloading -> state.copy(currentLabel = e.label)
                            is EngineEvent.Fetching -> state.copy(currentLabel = e.label)
                            is EngineEvent.Archiving -> state.copy(currentLabel = e.label)
                            is EngineEvent.FileSaved -> state.copy(doneChapters = state.doneChapters + 1)
                            is EngineEvent.Skipped -> state.copy(doneChapters = state.doneChapters + 1)
                            is EngineEvent.Failed -> { failures++; lastError = e.message; state }
                            is EngineEvent.LibraryPlan -> state.copy(totalChapters = state.totalChapters + e.toDownload)
                            is EngineEvent.LibraryDone -> state // FileSaved already counts files
                            else -> state
                        }
                        // a counter that overshoots (volumes/bundles/unknown totals) must not read as >100%
                        if (state.totalChapters in 1 until state.doneChapters) state = state.copy(totalChapters = state.doneChapters)
                        publish(state)
                    }
                    is EngineOutput.Exit -> exitCode = out.code
                }
            }
        } catch (e: CancellationException) {
            cancelled = true
        } catch (e: EngineException) {
            lastError = e.message.orEmpty()
            if (e.browserRequired) browserLine = lastError
            appendLog(lastError)
        } catch (e: Exception) {
            lastError = e.message ?: e.javaClass.simpleName
            appendLog(lastError)
        }

        // Export whatever was produced, even after a failure or cancel, so partial work is not lost.
        val s = settings.current()
        state = state.copy(status = JobStatus.EXPORTING, message = context.getString(R.string.exporting))
        publish(state)
        db.jobs().upsert(JobRecord(req.id, req.title, req.url, req.type.name, JobStatus.EXPORTING.name, started, null, state.totalChapters, state.doneChapters))

        var exported = 0
        var exportError: String? = null
        try {
            val items = kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                exporter.export(staging, req.title, s.exportTreeUri, s.keepInAppCopy) { appendLog("export: $it") }
            }
            for (it in items) {
                db.files().insert(FileRecord(jobId = req.id, seriesTitle = it.seriesTitle, fileName = it.fileName, format = it.format,
                    localPath = it.localPath, externalUri = it.externalUri, sizeBytes = it.sizeBytes, createdAt = System.currentTimeMillis()))
            }
            exported = items.size
            if (req.type == JobType.LIBRARY_SYNC && exitCode >= 0) db.series().touchAll(System.currentTimeMillis())
        } catch (e: Exception) {
            exportError = e.message ?: "export failed"
            appendLog("export failed: $exportError")
        } finally {
            staging.deleteRecursively()
        }

        val needsBrowser = browserLine != null && (exitCode != 0 || exported == 0)
        val finalStatus = when {
            cancelled || cancelRequested -> JobStatus.CANCELLED
            needsBrowser -> JobStatus.NEEDS_BROWSER
            exportError != null || lastError.isNotEmpty() && exitCode != 0 -> JobStatus.FAILED
            exitCode != 0 && exported == 0 -> JobStatus.FAILED
            else -> JobStatus.DONE
        }
        val message = when (finalStatus) {
            JobStatus.DONE -> context.resources.getQuantityString(R.plurals.files_saved, exported, exported) +
                if (failures > 0) " · " + context.getString(R.string.n_errors, failures) else ""
            JobStatus.CANCELLED -> context.getString(R.string.cancelled)
            JobStatus.NEEDS_BROWSER -> context.getString(R.string.browser_required_short)
            else -> exportError ?: lastError.ifEmpty { "exit code $exitCode" }
        }
        if (finalStatus == JobStatus.NEEDS_BROWSER) _browserRequired.value = browserLine
        state = state.copy(status = finalStatus, message = message)
        publish(state)
        db.jobs().upsert(JobRecord(req.id, req.title, req.url, req.type.name, finalStatus.name, started, System.currentTimeMillis(), state.totalChapters, state.doneChapters, message))
    }

    private fun publish(p: JobProgress) { _progress.value = p }

    private fun appendLog(line: String) {
        _log.update { (it + line).takeLast(MAX_LOG) }
    }

    companion object {
        const val MAX_LOG = 600
        private val ACTIVE = setOf(JobStatus.QUEUED, JobStatus.RUNNING, JobStatus.EXPORTING)
    }
}

/** Convenience used by view-models to build a request id. */
fun newJobId(): String = java.util.UUID.randomUUID().toString().take(12)

