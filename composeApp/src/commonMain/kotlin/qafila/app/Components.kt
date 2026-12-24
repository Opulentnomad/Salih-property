package qafila.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Shared input state: which focused control the gamepad "A" triggers, back handlers, nav mode. */
class InputHub {
    var focused: (() -> Unit)? = null
    var focusedToken: Any? = null
    var navMode by mutableStateOf(false)
    var typing = false
    private val backs = mutableListOf<() -> Boolean>()
    private val shoulder = mutableListOf<(Int) -> Boolean>()
    private val extra = mutableListOf<(Pad) -> Boolean>()

    fun pushBack(h: () -> Boolean) { backs.add(h) }
    fun popBack(h: () -> Boolean) { backs.remove(h) }
    fun back(): Boolean { for (i in backs.indices.reversed()) if (backs[i]()) return true; return false }
    fun pushShoulder(h: (Int) -> Boolean) { shoulder.add(h) }
    fun popShoulder(h: (Int) -> Boolean) { shoulder.remove(h) }
    fun shoulder(dir: Int): Boolean { for (i in shoulder.indices.reversed()) if (shoulder[i](dir)) return true; return false }
    fun pushPad(h: (Pad) -> Boolean) { extra.add(h) }
    fun popPad(h: (Pad) -> Boolean) { extra.remove(h) }
    fun pad(p: Pad): Boolean { for (i in extra.indices.reversed()) if (extra[i](p)) return true; return false }
}

val LocalInput = staticCompositionLocalOf { InputHub() }
val LocalReducedMotion = compositionLocalOf { false }
val LocalAmbientLevel = compositionLocalOf { 1 }

@Composable
fun BackHandlerQ(enabled: Boolean = true, onBack: () -> Unit) {
    val hub = LocalInput.current
    val cb = rememberUpdatedState(onBack)
    DisposableEffect(enabled) {
        val h: () -> Boolean = { if (enabled) { cb.value(); true } else false }
        hub.pushBack(h)
        onDispose { hub.popBack(h) }
    }
}

@Composable
fun ShoulderHandler(onShoulder: (Int) -> Unit) {
    val hub = LocalInput.current
    val cb = rememberUpdatedState(onShoulder)
    DisposableEffect(Unit) {
        val h: (Int) -> Boolean = { cb.value(it); true }
        hub.pushShoulder(h)
        onDispose { hub.popShoulder(h) }
    }
}

@Composable
fun Txt(text: String, style: TextStyle = Type.body(), modifier: Modifier = Modifier, align: TextAlign? = null, maxLines: Int = Int.MAX_VALUE) {
    BasicText(text, modifier, style.copy(textAlign = align ?: style.textAlign), maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

@Composable
fun QButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
    small: Boolean = false,
    sub: String? = null,
    focusRequester: FocusRequester? = null,
    color: Color? = null,
    selected: Boolean = false,
) {
    val hub = LocalInput.current
    var focused by remember { mutableStateOf(false) }
    val token = remember { Any() }
    val click = rememberUpdatedState(onClick)
    val en = rememberUpdatedState(enabled)
    val shape = RoundedCornerShape(if (small) 6.dp else 8.dp)
    val bg = when {
        !enabled -> Pal.bg2
        primary -> Pal.brass
        selected -> Pal.panelHi
        else -> Pal.panel
    }
    val fg = when {
        !enabled -> Pal.textFaint
        primary -> Pal.bg
        else -> color ?: Pal.text
    }
    val ring = focused && hub.navMode
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed && !LocalReducedMotion.current) 0.95f else 1f, tween(if (pressed) 50 else 130))
    Box(
        modifier
            .graphicsLayer { scaleX = press; scaleY = press }
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) { hub.focused = { if (en.value) click.value() }; hub.focusedToken = token }
                else if (hub.focusedToken === token) { hub.focused = null; hub.focusedToken = null }
            }
            .clip(shape)
            .background(bg)
            .border(BorderStroke(if (ring) 3.dp else 1.dp, if (ring) Pal.focus else if (primary) Pal.brass else if (selected) Pal.brass else Pal.line), shape)
            .clickable(enabled = enabled, interactionSource = source, indication = null) { click.value() }
            .padding(horizontal = if (small) 10.dp else 16.dp, vertical = if (small) 6.dp else 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Txt(text, Type.body(if (small) 13f else 15f, androidx.compose.ui.text.font.FontWeight.SemiBold, fg), align = TextAlign.Center, maxLines = 2)
            if (sub != null) Txt(sub, Type.label(11.5f, if (primary) Pal.bg.copy(alpha = 0.75f) else Pal.textDim), align = TextAlign.Center, maxLines = 2)
        }
    }
}

/** Panel with a brass hairline frame and eight-pointed stars at the corners. */
@Composable
fun Panel(modifier: Modifier = Modifier, padding: Dp = 14.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Pal.panel.copy(alpha = 0.96f))
            .drawBehind { ornamentFrame(this) }
            .padding(padding),
        content = content,
    )
}

fun ornamentFrame(d: DrawScope) = with(d) {
    val inset = 5f
    drawRoundRect(Pal.line, topLeft = Offset(inset, inset), size = Size(size.width - inset * 2, size.height - inset * 2),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f), style = Stroke(1.2f))
    val r = 6f
    for (c in listOf(Offset(inset, inset), Offset(size.width - inset, inset), Offset(inset, size.height - inset), Offset(size.width - inset, size.height - inset))) {
        drawPath(starPath(c, r, r * 0.45f, 8), Pal.brassDim)
    }
}

fun starPath(c: Offset, outer: Float, inner: Float, points: Int): Path {
    val p = Path()
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outer else inner
        val a = PI * i / points - PI / 2
        val x = c.x + (r * cos(a)).toFloat()
        val y = c.y + (r * sin(a)).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    return p
}

/** Thin band of interlaced eight-pointed stars (geometric pattern work). */
@Composable
fun PatternBand(modifier: Modifier = Modifier.fillMaxWidth().height(14.dp), color: Color = Pal.brassDim) {
    Canvas(modifier) {
        val h = size.height
        // when layout squeezes the band to nothing, step would be 0 and the loop would never end
        if (h < 2f || size.width < 1f) return@Canvas
        val step = h * 1.6f
        var x = step / 2
        while (x < size.width) {
            drawPath(starPath(Offset(x, h / 2), h * 0.48f, h * 0.22f, 8), color)
            drawCircle(color.copy(alpha = 0.5f), h * 0.08f, Offset(x + step / 2, h / 2))
            x += step
        }
        drawLine(color.copy(alpha = 0.6f), Offset(0f, 0f), Offset(size.width, 0f), 1f)
        drawLine(color.copy(alpha = 0.6f), Offset(0f, h), Offset(size.width, h), 1f)
    }
}

@Composable
fun Bar(value: Float, color: Color, modifier: Modifier = Modifier.fillMaxWidth().height(8.dp), marker: Float? = null) {
    val shown by animateFloatAsState(value.coerceIn(0f, 1f), if (LocalReducedMotion.current) snap() else tween(350))
    Canvas(modifier.clip(RoundedCornerShape(4.dp))) {
        drawRect(Pal.bg2)
        drawRect(color, size = Size(size.width * shown, size.height))
        if (value > 1f) drawRect(Pal.bad, topLeft = Offset(size.width * 0.97f, 0f), size = Size(size.width * 0.03f, size.height))
        marker?.let { drawRect(Pal.text, topLeft = Offset(size.width * it.coerceIn(0f, 1f) - 1f, 0f), size = Size(2f, size.height)) }
    }
}

@Composable
fun Chip(text: String, color: Color = Pal.textDim, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.16f)).border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(12.dp)).padding(horizontal = 8.dp, vertical = 3.dp)) {
        Txt(text, Type.label(12f, color), maxLines = 1)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(vertical = 6.dp)) {
        Txt(text, Type.title(19f))
        Spacer(Modifier.height(2.dp))
        PatternBand(Modifier.fillMaxWidth(0.5f).height(8.dp))
    }
}

/** Opens a page of the Caravan Guide (provided at the app root). */
val LocalOpenGuide = staticCompositionLocalOf<(String) -> Unit> { {} }

/** Full-screen modal layer with a title bar; Back/Esc/B closes it. */
@Composable
fun Overlay(title: String, onClose: (() -> Unit)?, wide: Boolean = true, help: String? = null, content: @Composable ColumnScope.() -> Unit) {
    if (onClose != null) BackHandlerQ { onClose() }
    Box(Modifier.fillMaxSize().background(Color(0xCC0B0907)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}, contentAlignment = Alignment.Center) {
        Panel(Modifier.settleIn().fillMaxWidth(if (wide) 0.96f else 0.7f).fillMaxHeight(0.94f), padding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Txt(title, Type.title(24f), Modifier.weight(1f))
                if (help != null) { val open = LocalOpenGuide.current; QButton(t(qafila.core.L("؟", "?")), { open(help) }, small = true); Spacer(Modifier.width(6.dp)) }
                if (onClose != null) QButton(t(S.close), onClose, small = true)
            }
            PatternBand(Modifier.fillMaxWidth().padding(vertical = 6.dp).height(10.dp))
            content()
        }
    }
}

/** Extra room at the end of scrolling lists, so a card floating at the bottom never hides the last rows. */
val LocalScrollTail = staticCompositionLocalOf { 0.dp }

@Composable
fun ScrollCol(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val tail = LocalScrollTail.current
    Column(modifier.verticalScroll(rememberScrollState())) {
        content()
        if (tail > 0.dp) Spacer(Modifier.height(tail))
    }
}

@Composable
fun KV(k: String, v: String, color: Color = Pal.text) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Txt(k, Type.label(13f), Modifier.weight(1f))
        Txt(v, Type.num(14f, color))
    }
}

@Composable
fun AutoFocus(requester: FocusRequester, key: Any? = Unit) {
    LaunchedEffect(key) { runCatching { requester.requestFocus() } }
}
