package app.mangafold.reader

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import app.mangafold.domain.NaturalOrder
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.zip.ZipFile

/** A readable document: [pageCount] pages, decoded on demand at a target size. */
interface PageSource : AutoCloseable {
    val pageCount: Int
    /** width / height of the page, cheap to get (used to size webtoon placeholders). */
    suspend fun aspect(index: Int): Float
    suspend fun load(index: Int, maxWidth: Int, maxHeight: Int): Bitmap?
}

/** `.cbz` through [ZipFile]; entries are images ordered naturally (page2 < page10). */
class CbzPageSource(file: File) : PageSource {
    private val zip = ZipFile(file)
    private val entries: List<String> = zip.entries().asSequence()
        .filter { !it.isDirectory }
        .map { it.name }
        .filter { n -> !n.startsWith("__MACOSX") && !n.substringAfterLast('/').startsWith(".") && n.substringAfterLast('.', "").lowercase() in IMAGES }
        .sortedWith(NaturalOrder)
        .toList()

    private val lock = Mutex()
    override val pageCount: Int get() = entries.size

    private fun bytes(i: Int): ByteArray = zip.getInputStream(zip.getEntry(entries[i])).use { it.readBytes() }

    override suspend fun aspect(index: Int): Float = lock.withLock {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val b = bytes(index)
        BitmapFactory.decodeByteArray(b, 0, b.size, o)
        if (o.outWidth > 0 && o.outHeight > 0) o.outWidth.toFloat() / o.outHeight else DEFAULT_ASPECT
    }

    override suspend fun load(index: Int, maxWidth: Int, maxHeight: Int): Bitmap? = lock.withLock {
        if (index !in entries.indices) return@withLock null
        val data = bytes(index)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxWidth && bounds.outHeight / (sample * 2) >= maxHeight) sample *= 2
        BitmapFactory.decodeByteArray(data, 0, data.size, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    override fun close() = zip.close()

    companion object {
        val IMAGES = setOf("jpg", "jpeg", "png", "webp", "gif", "avif", "bmp")
        const val DEFAULT_ASPECT = 0.7f
    }
}

/** `.pdf` through Android's [PdfRenderer] (single page open at a time, so every call is serialised). */
class PdfPageSource(file: File) : PageSource {
    private val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer = PdfRenderer(fd)
    private val lock = Mutex()
    override val pageCount: Int get() = renderer.pageCount

    override suspend fun aspect(index: Int): Float = lock.withLock {
        renderer.openPage(index).use { it.width.toFloat() / it.height }
    }

    override suspend fun load(index: Int, maxWidth: Int, maxHeight: Int): Bitmap? = lock.withLock {
        if (index !in 0 until renderer.pageCount) return@withLock null
        renderer.openPage(index).use { page ->
            val scale = minOf(maxWidth.toFloat() / page.width, maxHeight.toFloat() / page.height).coerceAtLeast(0.1f)
            val w = (page.width * scale).toInt().coerceAtLeast(1)
            val h = (page.height * scale).toInt().coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bmp
        }
    }

    override fun close() {
        renderer.close()
        fd.close()
    }
}

private inline fun <T : AutoCloseable?, R> T.use(block: (T) -> R): R {
    try { return block(this) } finally { this?.close() }
}
