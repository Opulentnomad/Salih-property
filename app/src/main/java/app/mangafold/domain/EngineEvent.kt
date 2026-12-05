package app.mangafold.domain

/** Structured view of one line of engine output (non-TTY "plain" mode). */
sealed interface EngineEvent {
    data class Fetching(val label: String) : EngineEvent
    data class Downloading(val label: String) : EngineEvent
    data class Archiving(val label: String) : EngineEvent
    data class FileSaved(val path: String) : EngineEvent
    data class Skipped(val label: String, val reason: String) : EngineEvent
    data class Failed(val message: String) : EngineEvent
    /** Library: "N of M chapters to download" */
    data class LibraryPlan(val toDownload: Int, val listed: Int) : EngineEvent
    /** Library: "d/t chapters done" */
    data class LibraryDone(val done: Int, val remaining: Int) : EngineEvent
    data class LibrarySummary(val total: Int, val failed: Int) : EngineEvent
    data class Info(val text: String) : EngineEvent
}

/** Turns engine lines into [EngineEvent]s. Formats come from upstream's cmd/progress.go and cmd/library.go. */
object ProgressParser {
    private val fetching = Regex("""^fetching pages of (.+?)\.\.\.$""")
    private val downloading = Regex("""^downloading (.+?)\.\.\.$""")
    private val archiving = Regex("""^archiving (.+?)\.\.\.$""")
    private val saved = Regex("""^-?\s*saved file\s+(.+)$""")
    private val skipping = Regex("""^-\s*skipping (.+?): (.+)$""")
    private val errorLine = Regex("""^-\s*error .+|^error\b.*|^Error\b.*""")
    private val plan = Regex("""(\d+) of (\d+) chapters to download""")
    private val done = Regex("""(\d+)/(\d+) chapters done""")
    private val summary = Regex("""^Library: (\d+) series(?:, (\d+) failed)?""")

    fun parse(rawLine: String): EngineEvent? {
        val line = AnsiStripper.strip(rawLine).trim()
        if (line.isEmpty()) return null
        fetching.matchEntire(line)?.let { return EngineEvent.Fetching(it.groupValues[1]) }
        downloading.matchEntire(line)?.let { return EngineEvent.Downloading(it.groupValues[1]) }
        archiving.matchEntire(line)?.let { return EngineEvent.Archiving(it.groupValues[1]) }
        saved.matchEntire(line)?.let { return EngineEvent.FileSaved(it.groupValues[1].trim()) }
        skipping.matchEntire(line)?.let { return EngineEvent.Skipped(it.groupValues[1], it.groupValues[2]) }
        summary.find(line)?.let { return EngineEvent.LibrarySummary(it.groupValues[1].toInt(), it.groupValues[2].toIntOrNull() ?: 0) }
        plan.find(line)?.let { return EngineEvent.LibraryPlan(it.groupValues[1].toInt(), it.groupValues[2].toInt()) }
        done.find(line)?.let { return EngineEvent.LibraryDone(it.groupValues[1].toInt(), it.groupValues[2].toInt()) }
        if (errorLine.matches(line)) return EngineEvent.Failed(line.removePrefix("- ").trim())
        return EngineEvent.Info(line)
    }
}
