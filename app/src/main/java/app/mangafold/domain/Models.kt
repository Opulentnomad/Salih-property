package app.mangafold.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Output container selectable in the UI; [cliValue] is what `--format` expects. */
enum class OutputFormat(val cliValue: String, val extension: String?) {
    CBZ("cbz", "cbz"),
    CBR("cbr", "cbr"),
    EPUB("epub", "epub"),
    PDF("pdf", "pdf"),
    RAW("raw", null);

    companion object {
        fun fromCli(value: String?): OutputFormat =
            entries.firstOrNull { it.cliValue.equals(value, ignoreCase = true) } ?: CBZ
    }
}

enum class ReadingDirection(val cliValue: String) { RTL("rtl"), LTR("ltr") }

enum class ConvertImages(val cliValue: String) { AVIF("avif"), WEBP("webp"), NONE("none") }

/** `--volumes`: off, `auto`, `parts`, or explicit ranges such as `1-7/8-16`. */
sealed interface VolumeMode {
    data object Off : VolumeMode
    data object Auto : VolumeMode
    data object Parts : VolumeMode
    data class Custom(val ranges: String) : VolumeMode

    fun toCli(): String? = when (this) {
        Off -> null
        Auto -> "auto"
        Parts -> "parts"
        is Custom -> ranges.trim().ifEmpty { null }
    }
}

/** One entry of `list --json`. Field names follow upstream's `listedChapter`. */
@Serializable
data class Chapter(
    val id: String? = null,
    val number: Double = 0.0,
    val title: String = "",
    val language: String? = null,
    val group: String? = null,
    val groups: List<String> = emptyList(),
    val volume: Int = 0,
    val locked: Boolean = false,
    val unnumbered: Boolean = false,
) {
    /** Stable key for UI selection; ids are absent on some sites. */
    val key: String get() = id ?: "n$number/${language.orEmpty()}/${group.orEmpty()}"

    val numberLabel: String
        get() = if (number == Math.floor(number) && !number.isInfinite()) number.toLong().toString() else number.toString()
}

@Serializable
data class FilterValues(
    val values: List<String> = emptyList(),
    val all: Boolean = false,
    val current: String? = null,
)

@Serializable
data class SeriesListing(
    val title: String = "",
    val grabber: String = "",
    val chapters: List<Chapter> = emptyList(),
    val languages: FilterValues? = null,
    val scanlators: FilterValues? = null,
    val volumes: String = "",
) {
    val languageOptions: List<String> get() = languages?.values.orEmpty()
    val scanlatorOptions: List<String> get() = scanlators?.values.orEmpty()
}

/** Everything one download/library run needs; mirrors the upstream flags. */
data class DownloadOptions(
    val format: OutputFormat = OutputFormat.CBZ,
    val volumes: VolumeMode = VolumeMode.Off,
    val bundle: Boolean = false,
    val language: String? = null,
    val scanlator: String? = null,
    val skipExisting: Boolean = true,
    val convertImages: ConvertImages = ConvertImages.AVIF,
    val skipPages: String = "",
    val readingDirection: ReadingDirection = ReadingDirection.RTL,
    val concurrencyChapters: Int = 3,
    val concurrencyPages: Int = 10,
)

enum class JobType { DOWNLOAD, LIBRARY_SYNC }

enum class JobStatus { QUEUED, RUNNING, EXPORTING, DONE, FAILED, CANCELLED, NEEDS_BROWSER }

/** A request handed to the foreground service. */
data class JobRequest(
    val id: String,
    val type: JobType,
    val title: String,
    val url: String?,
    /** Range expression passed to the engine: `all`, `1,3,5-10`, ... (downloads only). */
    val chapters: String?,
    val options: DownloadOptions,
    /** Number of chapters the range selects; 0 when unknown (library sync, volumes, bundles). */
    val expectedChapters: Int = 0,
)

/** Live state of the running job, for UI + notification. */
data class JobProgress(
    val jobId: String,
    val title: String,
    val type: JobType,
    val status: JobStatus = JobStatus.QUEUED,
    val totalChapters: Int = 0,
    val doneChapters: Int = 0,
    val currentLabel: String = "",
    val message: String = "",
) {
    /** 0..1, or -1 when the total is unknown (indeterminate). */
    val fraction: Float get() = if (totalChapters <= 0) -1f else (doneChapters.toFloat() / totalChapters).coerceIn(0f, 1f)
}

@Serializable
data class FollowedSeriesDto(
    val url: String,
    @SerialName("title") val title: String = "",
)
