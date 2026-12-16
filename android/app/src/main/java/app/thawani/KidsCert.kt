package app.thawani

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File

private fun centered(c: Canvas, text: String, y: Float, size: Float, color: Int, bold: Boolean = true, width: Int = 1080) {
    val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; textSize = size; typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT }
    val l = StaticLayout.Builder.obtain(text, 0, text.length, p, width).setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setTextDirection(TextDirectionHeuristics.RTL).setLineSpacing(0f, 1.15f).build()
    c.save(); c.translate((1240 - width) / 2f, y); l.draw(c); c.restore()
}

/** شهادة إتمام تُرسَل كصورة. */
fun makeCertificate(name: String, date: String): Bitmap {
    val w = 1240; val h = 880
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    c.drawColor(0xFFFFF5E1.toInt())
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 16f; color = 0xFF7B61D6.toInt() }
    c.drawRoundRect(30f, 30f, w - 30f, h - 30f, 48f, 48f, p)
    p.strokeWidth = 4f; p.color = 0xFFFFC53D.toInt()
    c.drawRoundRect(60f, 60f, w - 60f, h - 60f, 36f, 36f, p)
    centered(c, "🐱", 70f, 110f, 0xFF000000.toInt())
    centered(c, "شَهادَةُ ثَواني", 200f, 96f, 0xFF7B61D6.toInt())
    centered(c, "مَعَ التَّهنِئَة", 330f, 46f, 0xFF6B5E80.toInt(), false)
    centered(c, name, 400f, 112f, 0xFF2B2140.toInt())
    centered(c, "أَتَمَّ جَميعَ دُروسِ السَّلامَة التِّسعَة،\nوتَعَلَّمَ كَيفَ يَطلُبُ المُساعَدَةَ ويَتَصَرَّفُ بِهُدوء.", 560f, 46f, 0xFF2B2140.toInt(), false)
    centered(c, "🏅  ⭐⭐⭐  🏅", 680f, 64f, 0xFF000000.toInt())
    centered(c, "$date  ·  مِشمِش ‹ثواني›", 765f, 32f, 0xFF6B5E80.toInt(), false)
    return bmp
}

fun Context.shareCertificate(bmp: Bitmap, fallbackText: String) {
    try {
        val f = File(cacheDir, "thawani-cert.png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(this, "$packageName.files", f)
        val i = Intent(Intent.ACTION_SEND).apply { type = "image/png"; putExtra(Intent.EXTRA_STREAM, uri); putExtra(Intent.EXTRA_TEXT, fallbackText); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        startActivity(Intent.createChooser(i, "مشاركة الشهادة").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) { shareText(fallbackText) }
}
