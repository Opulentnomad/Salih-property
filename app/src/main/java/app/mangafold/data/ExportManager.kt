package app.mangafold.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** A file produced by a job after export. */
data class ExportedItem(
    val seriesTitle: String,
    val fileName: String,
    val format: String,
    val localPath: String?,
    val externalUri: String?,
    val sizeBytes: Long,
)

/**
 * Moves finished output from the POSIX staging dir to
 *  1. the in-app library (`filesDir/library`, used by the built-in reader and FileProvider), and
 *  2. the user's SAF folder, or `Downloads/MangaDownloader/<Series>` through MediaStore.
 */
class ExportManager(private val context: Context) {

    val libraryRoot: File get() = File(context.filesDir, "library").also { it.mkdirs() }

    suspend fun export(
        staging: File,
        fallbackSeries: String,
        treeUri: String?,
        keepInApp: Boolean,
        onProgress: (String) -> Unit = {},
    ): List<ExportedItem> = withContext(Dispatchers.IO) {
        if (!staging.isDirectory) return@withContext emptyList()
        val files = staging.walkTopDown().filter { it.isFile }.toList()
        val items = mutableListOf<ExportedItem>()
        val rawFolders = linkedMapOf<String, ExportedItem>()
        val tree = treeUri?.let { DocumentFile.fromTreeUri(context, Uri.parse(it)) }?.takeIf { it.canWrite() }

        for (src in files) {
            val rel = src.relativeTo(staging).path.replace(File.separatorChar, '/')
            val segments = rel.split('/')
            val series = if (segments.size > 1) segments.first() else sanitize(fallbackSeries)
            val dirs = if (segments.size > 1) segments.dropLast(1) else listOf(series)
            val name = segments.last()
            onProgress(name)

            val ext = name.substringAfterLast('.', "").lowercase()
            // raw format = a folder of images; the index entry is the folder's files, format "raw"
            val isImage = ext in IMAGE_EXT
            val format = if (isImage) "raw" else ext

            var local: File? = null
            if (keepInApp) {
                local = File(libraryRoot, dirs.joinToString("/") + "/" + name)
                local.parentFile?.mkdirs()
                src.copyTo(local, overwrite = true)
            }
            val external = runCatching {
                if (tree != null) copyToTree(src, tree, dirs, name) else copyToDownloads(src, dirs, name)
            }.onFailure { onProgress("export to folder failed for $name: ${it.message}") }.getOrNull()

            if (local == null && external == null) throw java.io.IOException("Could not export $name")
            if (isImage) {
                // raw format: one index entry per chapter folder, not one per image
                val key = dirs.joinToString("/")
                val prev = rawFolders[key]
                rawFolders[key] = ExportedItem(
                    series, dirs.last(), "raw",
                    local?.parentFile?.absolutePath, null, (prev?.sizeBytes ?: 0L) + src.length(),
                )
            } else {
                items += ExportedItem(series, name, format, local?.absolutePath, external?.toString(), src.length())
            }
        }
        items += rawFolders.values
        staging.deleteRecursively()
        items
    }

    private fun copyToTree(src: File, root: DocumentFile, dirs: List<String>, name: String): Uri {
        var dir = root
        for (seg in dirs) {
            dir = dir.findFile(seg)?.takeIf { it.isDirectory } ?: dir.createDirectory(seg)
                ?: throw java.io.IOException("Cannot create folder $seg")
        }
        dir.findFile(name)?.let { return it.uri } // already exported (skip-existing semantics)
        val doc = dir.createFile(mimeFor(name), name) ?: throw java.io.IOException("Cannot create $name")
        context.contentResolver.openOutputStream(doc.uri, "w")!!.use { out -> src.inputStream().use { it.copyTo(out) } }
        return doc.uri
    }

    private fun copyToDownloads(src: File, dirs: List<String>, name: String): Uri {
        val relPath = Environment.DIRECTORY_DOWNLOADS + "/MangaDownloader/" + dirs.joinToString("/") + "/"
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        resolver.query(
            collection, arrayOf(MediaStore.MediaColumns._ID),
            "${MediaStore.MediaColumns.RELATIVE_PATH}=? AND ${MediaStore.MediaColumns.DISPLAY_NAME}=?",
            arrayOf(relPath, name), null,
        )?.use { c ->
            if (c.moveToFirst()) return Uri.withAppendedPath(collection, c.getLong(0).toString())
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeFor(name))
            put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values) ?: throw java.io.IOException("MediaStore insert failed for $name")
        try {
            resolver.openOutputStream(uri, "w")!!.use { out -> src.inputStream().use { it.copyTo(out) } }
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        return uri
    }

    companion object {
        private val IMAGE_EXT = setOf("jpg", "jpeg", "png", "webp", "gif", "avif")

        fun sanitize(s: String): String =
            s.replace(Regex("""[\\/:*?"<>|\u0000-\u001F]"""), "_").trim().trim('.').ifEmpty { "Manga" }

        fun mimeFor(name: String): String = when (val ext = name.substringAfterLast('.', "").lowercase()) {
            "cbz" -> "application/vnd.comicbook+zip"
            "cbr" -> "application/vnd.comicbook-rar"
            "epub" -> "application/epub+zip"
            "pdf" -> "application/pdf"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        }
    }
}
