package app.mangafold.reader

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize

/** Pinch-zoom + pan state of one reader surface. Scale 1 = fit; pan only applies while zoomed. */
@Stable
class ZoomState(private val maxScale: Float = 5f) {
    var scale by mutableFloatStateOf(1f); private set
    var offsetX by mutableFloatStateOf(0f); private set
    var offsetY by mutableFloatStateOf(0f); private set
    val isZoomed: Boolean get() = scale > 1.01f

    fun transform(zoom: Float, panX: Float, panY: Float, size: IntSize) {
        scale = (scale * zoom).coerceIn(1f, maxScale)
        if (scale <= 1.01f) { scale = 1f; offsetX = 0f; offsetY = 0f; return }
        val maxX = size.width * (scale - 1f) / 2f
        val maxY = size.height * (scale - 1f) / 2f
        offsetX = (offsetX + panX).coerceIn(-maxX, maxX)
        offsetY = (offsetY + panY).coerceIn(-maxY, maxY)
    }

    fun toggle() {
        if (isZoomed) { scale = 1f; offsetX = 0f; offsetY = 0f } else scale = 2.5f
    }

    fun reset() { scale = 1f; offsetX = 0f; offsetY = 0f }
}

/**
 * Pinch-to-zoom (two fingers always; one finger pans only while zoomed, so the pager can still swipe at 1x),
 * double-tap to zoom, single tap callback for the HUD.
 */
fun Modifier.zoomable(state: ZoomState, onTap: () -> Unit): Modifier = this
    .pointerInput(state) {
        detectTapGestures(onTap = { onTap() }, onDoubleTap = { state.toggle() })
    }
    .pointerInput(state) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            do {
                val event = awaitPointerEvent()
                if (event.changes.size > 1 || state.isZoomed) {
                    val zoom = event.calculateZoom()
                    val pan = event.calculatePan()
                    state.transform(zoom, pan.x, pan.y, size)
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                }
            } while (event.changes.any { it.pressed })
        }
    }
    .graphicsLayer {
        scaleX = state.scale
        scaleY = state.scale
        translationX = state.offsetX
        translationY = state.offsetY
    }
