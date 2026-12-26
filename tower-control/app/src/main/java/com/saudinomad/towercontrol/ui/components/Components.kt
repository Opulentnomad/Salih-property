package com.saudinomad.towercontrol.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.saudinomad.towercontrol.R
import com.saudinomad.towercontrol.ui.theme.Tc
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class ButtonKind { Primary, Secondary, Quiet }

@Composable
fun TcButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    enabled: Boolean = true,
    leading: (@Composable RowScope.() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(16.dp)
    val bg = when {
        !enabled -> Tc.Panel
        kind == ButtonKind.Primary -> Tc.Gold
        kind == ButtonKind.Secondary -> Tc.PanelHigh
        else -> Color.Transparent
    }
    val fg = when {
        !enabled -> Tc.Muted
        kind == ButtonKind.Primary -> Tc.Navy
        else -> Tc.Text
    }
    val border = if (kind == ButtonKind.Primary) null else BorderStroke(1.dp, if (enabled) Tc.Line else Tc.Panel)
    Row(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(bg, shape)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (leading != null) {
            leading()
            Box(Modifier.size(10.dp))
        }
        Text(text, color = fg, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .clip(shape)
            .background(Tc.Panel.copy(alpha = 0.92f), shape)
            .border(1.dp, Tc.Line, shape)
            .padding(16.dp),
        content = content,
    )
}

/** Screen with a back button and a title; the content scrolls. */
@Composable
fun ScreenFrame(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** The content uses [CardGrid], so let it spread out on unfolded screens. */
    wide: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxSize().background(Tc.Navy)) {
        RadarBackdrop(Modifier.fillMaxSize(), alpha = 0.45f)
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BackButton(onBack)
                Text(title, style = MaterialTheme.typography.headlineSmall, color = Tc.Text, modifier = Modifier.padding(horizontal = 8.dp))
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    Modifier.widthIn(max = if (wide) 1000.dp else 640.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
fun BackButton(onBack: () -> Unit) {
    val desc = stringResource(R.string.cd_back)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onBack)
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            val dir = if (rtl) -1f else 1f
            val cx = w / 2
            val p = Path().apply {
                moveTo(cx + dir * w * 0.2f, h * 0.12f)
                lineTo(cx - dir * w * 0.25f, h * 0.5f)
                lineTo(cx + dir * w * 0.2f, h * 0.88f)
            }
            drawPath(p, Tc.Text, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

fun starPath(cx: Float, cy: Float, outer: Float, inner: Float): Path {
    val p = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outer else inner
        val a = Math.toRadians(-90.0 + i * 36.0)
        val x = cx + (r * cos(a)).toFloat()
        val y = cy + (r * sin(a)).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    return p
}

@Composable
fun StarIcon(filled: Boolean, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    val desc = stringResource(if (filled) R.string.cd_star_earned else R.string.cd_star_missing)
    Canvas(modifier.size(size).semantics { contentDescription = desc }) {
        val s = min(this.size.width, this.size.height)
        val p = starPath(this.size.width / 2, this.size.height / 2 + s * 0.04f, s * 0.48f, s * 0.2f)
        if (filled) {
            drawPath(p, Tc.Gold)
        } else {
            drawPath(p, Tc.Line, style = Stroke(width = s * 0.08f))
        }
    }
}

@Composable
fun StarsRow(bits: Int, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 0 until 3) StarIcon(filled = bits and (1 shl i) != 0, size = size)
    }
}

@Composable
fun LockIcon(size: Dp = 20.dp, color: Color = Tc.Muted) {
    val desc = stringResource(R.string.cd_locked)
    Canvas(Modifier.size(size).semantics { contentDescription = desc }) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(color, topLeft = Offset(w * 0.18f, h * 0.45f), size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.48f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.08f))
        drawArc(color, 180f, 180f, false, topLeft = Offset(w * 0.3f, h * 0.12f),
            size = androidx.compose.ui.geometry.Size(w * 0.4f, h * 0.6f), style = Stroke(width = w * 0.1f))
    }
}

/** Slowly sweeping radar used behind menus. Purely decorative. */
@Composable
fun RadarBackdrop(modifier: Modifier = Modifier, alpha: Float = 1f, center: Offset? = null) {
    val transition = rememberInfiniteTransition(label = "sweep")
    val angle by transition.animateFloat(
        0f, 360f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "angle",
    )
    Canvas(modifier) {
        val c = center ?: Offset(size.width / 2, size.height * 0.42f)

        val maxR = size.maxDimension
        var r = 70.dp.toPx()
        while (r < maxR) {
            drawCircle(Tc.Teal.copy(alpha = 0.10f * alpha), r, c, style = Stroke(1.dp.toPx()))
            r += 70.dp.toPx()
        }
        drawSweep(c, maxR, angle, 0.22f * alpha)
    }
}

/** Radar sweep: a bright leading edge with a trail of fading thin wedges (no gradient shader). */
fun DrawScope.drawSweep(c: Offset, radius: Float, angleDeg: Float, peakAlpha: Float) {
    val tl = Offset(c.x - radius, c.y - radius)
    val sz = androidx.compose.ui.geometry.Size(radius * 2, radius * 2)
    val steps = 14
    for (i in 0 until steps) {
        val a = peakAlpha * (1f - i / steps.toFloat()) * 0.55f
        drawArc(Tc.Teal.copy(alpha = a), angleDeg - 90f - (i + 1) * 3f, 3.2f, true, tl, sz)
    }
    val rad = Math.toRadians((angleDeg - 90f).toDouble())
    drawLine(Tc.Teal.copy(alpha = peakAlpha * 1.6f), c, Offset(c.x + (radius * cos(rad)).toFloat(), c.y + (radius * sin(rad)).toFloat()), 2f)
}

/** Cards in one column on phones and two columns on unfolded foldables and tablets. */
@Composable
fun <T> CardGrid(items: List<T>, card: @Composable (T) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 560.dp) 2 else 1
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (row in items.chunked(columns)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (item in row) Box(Modifier.weight(1f)) { card(item) }
                    if (row.size < columns) Box(Modifier.weight(1f))
                }
            }
        }
    }
}
