package app.mangafold.ui

import android.app.Activity
import android.graphics.Rect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.map

/** Snapshot of the device fold, from Jetpack WindowManager's [FoldingFeature]. */
@Immutable
data class FoldState(
    /** Hinge bounds in window coordinates (pixels), or null on a flat/non-foldable window. */
    val bounds: Rect? = null,
    val isVertical: Boolean = false,
    val isSeparating: Boolean = false,
    val isHalfOpened: Boolean = false,
) {
    /** Hinge usable for a left/right split: a vertical fold line (book posture or flat unfolded inner display). */
    val verticalHinge: Rect? get() = if (isVertical) bounds else null
    val isBookPosture: Boolean get() = isHalfOpened && isVertical
}

val LocalFold = compositionLocalOf { FoldState() }

/** Collects [WindowInfoTracker] layout info for [activity] into a [FoldState]. */
@Composable
fun rememberFoldState(activity: Activity): State<FoldState> =
    produceState(FoldState(), activity) {
        WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity)
            .map { info ->
                val f = info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()
                if (f == null) FoldState() else FoldState(
                    bounds = f.bounds,
                    isVertical = f.orientation == FoldingFeature.Orientation.VERTICAL,
                    isSeparating = f.isSeparating,
                    isHalfOpened = f.state == FoldingFeature.State.HALF_OPENED,
                )
            }
            .collect { value = it }
    }

/** Width of the window in dp: >= 600 means the inner (unfolded) display of a foldable, or a tablet. */
@Composable
fun windowWidthDp(): Int = LocalConfiguration.current.screenWidthDp

@Composable
fun isExpandedWidth(): Boolean = windowWidthDp() >= 600

/** Physical left/right split around the hinge, in dp, or null when there is no usable vertical fold. */
data class PaneSplit(val left: Dp, val gap: Dp)

fun computeSplit(fold: FoldState, originXPx: Float, totalWidthPx: Int, density: Float, minPane: Dp = 200.dp, minGap: Dp = 24.dp): PaneSplit? {
    val h = fold.verticalHinge ?: return null
    val gapPx = maxOf(h.width().toFloat(), minGap.value * density)
    val leftPx = h.exactCenterX() - gapPx / 2f - originXPx
    val rightPx = totalWidthPx - leftPx - gapPx
    val min = minPane.value * density
    if (leftPx < min || rightPx < min) return null
    return PaneSplit((leftPx / density).dp, (gapPx / density).dp)
}

/**
 * Two panes that never cross the hinge. On a vertical fold the first pane sits on the leading side and the
 * second on the trailing side, with the hinge width (min 24dp) left empty. Otherwise a plain weighted split.
 * Layout is computed physically (hinges are physical), then mirrored for RTL locales.
 */
@Composable
fun HingeAwareTwoPane(
    first: @Composable () -> Unit,
    second: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    fold: FoldState = LocalFold.current,
    firstWeight: Float = 0.42f,
) {
    val density = LocalDensity.current.density
    val userDir = LocalLayoutDirection.current
    val rtl = userDir == LayoutDirection.Rtl
    var originX by remember { mutableFloatStateOf(0f) }
    var widthPx by remember { mutableFloatStateOf(0f) }
    val split = computeSplit(fold, originX, widthPx.toInt(), density)

    val physicalLeft: @Composable () -> Unit = if (rtl) second else first
    val physicalRight: @Composable () -> Unit = if (rtl) first else second

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier.onGloballyPositioned {
                originX = it.positionInWindow().x
                widthPx = it.size.width.toFloat()
            },
        ) {
            if (split != null) {
                Box(Modifier.width(split.left).fillMaxHeight()) { Pane(userDir, physicalLeft) }
                Spacer(Modifier.width(split.gap))
                Box(Modifier.weight(1f).fillMaxHeight()) { Pane(userDir, physicalRight) }
            } else {
                val lw = if (rtl) 1f - firstWeight else firstWeight
                Box(Modifier.weight(lw).fillMaxHeight()) { Pane(userDir, physicalLeft) }
                Spacer(Modifier.width(16.dp))
                Box(Modifier.weight(1f - lw).fillMaxHeight()) { Pane(userDir, physicalRight) }
            }
        }
    }
}

@Composable
private fun Pane(direction: LayoutDirection, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides direction) { content() }
}
