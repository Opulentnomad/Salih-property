package qafila.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import org.jetbrains.skia.EncodedImageFormat
import java.io.File

/** Renders the app icon procedurally (brass eight-pointed star, dusk sky, camel and rider). */
fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "composeApp/icons").apply { mkdirs() }
    for (size in listOf(512, 256)) {
        ImageComposeScene(size, size, Density(1f)) {
            Canvas(Modifier.fillMaxSize()) {
                val w = this.size.width
                val c = Offset(w / 2, w / 2)
                drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF2B2550), Color(0xFFB8643A), Color(0xFFE2A85E))), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.2f))
                drawPath(starPath(c + Offset(0f, -w * 0.06f), w * 0.36f, w * 0.17f, 8), Color(0xFFD9A441))
                drawPath(starPath(c + Offset(0f, -w * 0.06f), w * 0.36f, w * 0.17f, 8), Color(0xFF6B4A1E), style = Stroke(w * 0.012f))
                drawCircle(Color(0xFFFFE3A0), w * 0.08f, c + Offset(0f, -w * 0.06f))
                // dune
                val dune = androidx.compose.ui.graphics.Path().apply {
                    moveTo(0f, w * 0.8f); quadraticTo(w * 0.35f, w * 0.66f, w * 0.7f, w * 0.78f); quadraticTo(w * 0.85f, w * 0.83f, w, w * 0.76f)
                    lineTo(w, w); lineTo(0f, w); close()
                }
                drawPath(dune, Color(0xFF6E3F1F))
                Art.camel(this, Offset(w * 0.47f, w * 0.83f), w * 0.11f, Color(0xFF1E140C), lead = true, walk = 0.15f)
            }
        }.use { scene ->
            val img = scene.render()
            File(out, "icon_$size.png").writeBytes(img.encodeToData(EncodedImageFormat.PNG)!!.bytes)
            println("wrote icon_$size.png")
        }
    }
    kotlin.system.exitProcess(0)
}
