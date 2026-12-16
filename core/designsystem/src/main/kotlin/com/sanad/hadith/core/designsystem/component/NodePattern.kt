package com.sanad.hadith.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sanad.hadith.core.designsystem.theme.SanadPalette

/**
 * Subtle supporting pattern of connected transmission nodes.
 * Use ONLY for splash, empty states and decorative card edges — never behind Hadith text.
 */
@Composable
fun NodePattern(modifier: Modifier = Modifier, color: Color = SanadPalette.AntiqueGold, alpha: Float = 0.10f) {
    Canvas(modifier = modifier) {
        val step = 44.dp.toPx()
        val r = 2.4.dp.toPx()
        val stroke = 0.8.dp.toPx()
        val c = color.copy(alpha = alpha)
        val cols = (size.width / step).toInt() + 2
        val rows = (size.height / step).toInt() + 2
        for (row in 0 until rows) {
            for (col in 0 until cols) {
                // Offset every other row to form a staggered lattice.
                val x = col * step + if (row % 2 == 1) step / 2 else 0f
                val y = row * step * 0.8f
                val here = Offset(x, y)
                // Sparse, deterministic connections so the pattern stays calm.
                if ((row + col) % 3 != 0) {
                    drawLine(c, here, Offset(x + step / 2, y + step * 0.8f), strokeWidth = stroke)
                }
                if ((row * 7 + col) % 4 == 0) {
                    drawLine(c, here, Offset(x + step, y), strokeWidth = stroke)
                }
                drawCircle(c, radius = r, center = here)
            }
        }
    }
}
