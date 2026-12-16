package com.sanad.hadith.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.sanad.hadith.core.designsystem.R
import com.sanad.hadith.core.designsystem.theme.SanadPalette

/** Pointed (mihrab-style) arch from the brand board. Decorative only. */
object ArchShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(archPath(size))

    fun archPath(size: Size): Path = Path().apply {
        val w = size.width
        val h = size.height
        val shoulder = h * 0.42f
        moveTo(0f, h)
        lineTo(0f, shoulder)
        cubicTo(0f, shoulder * 0.45f, w * 0.30f, h * 0.10f, w / 2, 0f)
        cubicTo(w * 0.70f, h * 0.10f, w, shoulder * 0.45f, w, shoulder)
        lineTo(w, h)
        close()
    }
}

/**
 * Deep-green arch with the node lattice and the SANAD symbol, as on the brand board.
 * Purely decorative (no content description); never placed behind Hadith text.
 */
@Composable
fun ArchMotif(modifier: Modifier = Modifier) {
    Box(modifier.clip(ArchShape), contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.matchParentSize()) {
            drawPath(ArchShape.archPath(size), SanadPalette.DeepGreen)
        }
        NodePattern(Modifier.matchParentSize(), alpha = 0.22f)
        Canvas(Modifier.matchParentSize()) {
            drawPath(ArchShape.archPath(size), SanadPalette.AntiqueGold, style = Stroke(width = 2.dp.toPx()))
        }
        Image(
            painter = painterResource(R.drawable.sanad_symbol_on_dark),
            contentDescription = null,
            modifier = Modifier.padding(bottom = 10.dp).size(52.dp),
        )
    }
}
