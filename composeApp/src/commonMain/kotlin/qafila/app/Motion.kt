package qafila.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import qafila.core.Rng
import qafila.model.Biome
import qafila.model.Weather
import qafila.sim.Names
import qafila.state.GameState
import kotlin.math.sin

/** Wind-blown sand streaks; [t] advances the animation. */
fun sandParticles(d: DrawScope, seed: Long, t: Float, density: Int = 90, color: Color = Color(0x88E8C089)) = with(d) {
    val r = Rng.seeded(seed)
    repeat(density) {
        val y = r.range(0.0, size.height.toDouble()).toFloat()
        val speed = r.range(0.4, 1.4).toFloat()
        val len = r.range(20.0, 70.0).toFloat()
        val x = ((r.nextDouble().toFloat() + t * speed) % 1f) * (size.width + len) - len
        drawLine(color.copy(alpha = color.alpha * r.range(0.4, 1.0).toFloat()), Offset(x, y), Offset(x + len, y + len * 0.08f), r.range(1.0, 2.5).toFloat())
    }
}

/**
 * Journey vignette: the caravan crosses the leg's landscape while the day counter runs, the sky cycling from
 * dawn to night. Tap/A/B skips; reduced motion shows a static card briefly.
 */
@Composable
fun JourneyVignette(s: GameState, show: JourneyShow, onDone: () -> Unit) {
    val reduced = LocalReducedMotion.current
    val days = (show.toDay - show.fromDay).coerceAtLeast(1)
    val total = if (reduced) 900L else (900L + days * 450L).coerceAtMost(2600L)
    var elapsed by remember(show.id) { mutableStateOf(0L) }
    val done = rememberUpdatedState(onDone)
    LaunchedEffect(show.id) {
        val step = 33L
        while (elapsed < total) { delay(step); elapsed += step }
        done.value()
    }
    BackHandlerQ { done.value() }
    val hub = LocalInput.current
    DisposableEffect(show.id) {
        val h: (Pad) -> Boolean = { p -> if (p == Pad.A || p == Pad.B) { done.value(); true } else false }
        hub.pushPad(h)
        onDispose { hub.popPad(h) }
    }
    val f = (elapsed.toFloat() / total).coerceIn(0f, 1f)
    val dayNow = show.fromDay + (days * f).toInt().coerceAtMost(days)
    val hour = (6f + 15f * ((days * f) % 1f))
    val pal = remember(show.id, (hour * 2).toInt()) { Art.palette(show.biome, hour, show.weather) }
    Box(
        Modifier.fillMaxSize().background(Color(0xDD0B0907))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { done.value() },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.fillMaxWidth(0.8f).height(300.dp)) {
                Art.scene(this, pal, show.biome, show.id * 7919L, phase = if (reduced) 0.45f else 0.15f + 0.6f * f, caravan = (s.caravan.camels.size).coerceIn(1, 7), palms = show.biome == Biome.WADI)
                if (show.weather == Weather.SANDSTORM && !reduced) sandParticles(this, show.id.toLong(), f * 3f, 140)
                ornamentFrame(this)
            }
            Spacer(Modifier.height(10.dp))
            Txt(tf(S.dayOf, "d" to n(dayNow), "t" to n(s.seasonDays)), Type.title(26f, Pal.sand), align = TextAlign.Center)
            Txt("${t(show.biome.label)} · ${t(show.weather.label)} → ${t(Names.node(s, show.dest))}", Type.body(16f, color = Pal.textDim), align = TextAlign.Center)
        }
    }
}

/** A strip of market life over the market screen: awnings and passers-by (animates briefly, then rests). */
@Composable
fun MarketBustle(seed: Long, bumpKey: Any?, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    var t by remember { mutableStateOf(0f) }
    LaunchedEffect(bumpKey) {
        if (reduced) return@LaunchedEffect
        // ~6 seconds of motion at 20 fps after opening or trading; then idle (no redraws)
        repeat(120) { delay(50); t += 0.0025f }
    }
    Canvas(modifier.fillMaxWidth().height(56.dp)) {
        val w = size.width; val h = size.height
        drawRect(Color(0xFF2E241A))
        val r = Rng.seeded(seed)
        val colors = listOf(Color(0xFFB5523B), Color(0xFFD9A441), Color(0xFF2E8B8B), Color(0xFF6B4E8C), Color(0xFF7A9A3A))
        var x = 0f
        while (x < w) {
            val aw = r.range(70.0, 120.0).toFloat()
            val c = colors[r.nextInt(colors.size)]
            for (k in 0 until (aw / 14).toInt()) drawRect(if (k % 2 == 0) c else c.copy(alpha = 0.6f), Offset(x + k * 14f, 0f), Size(14f, h * 0.28f))
            drawRect(Color(0xFF3A2E22), Offset(x + 4f, h * 0.28f), Size(3f, h * 0.72f))
            drawRect(Color(0xFF3A2E22), Offset(x + aw - 7f, h * 0.28f), Size(3f, h * 0.72f))
            // goods heaps
            drawArc(colors[r.nextInt(colors.size)].copy(alpha = 0.8f), 180f, 180f, true, Offset(x + aw * 0.25f, h * 0.7f), Size(aw * 0.5f, h * 0.5f))
            x += aw + 6f
        }
        // passers-by
        repeat(9) { i ->
            val speed = r.range(0.6, 1.4).toFloat() * (if (i % 2 == 0) 1f else -1f)
            val px = ((r.nextDouble().toFloat() + t * speed * 3f) % 1f + 1f) % 1f * w
            val bob = sin((t * 400f + i) * 1f) * 1.5f
            val col = Color(0xFF14100C)
            drawCircle(col, 5f, Offset(px, h * 0.42f + bob))
            drawRect(col, Offset(px - 5f, h * 0.48f + bob), Size(10f, h * 0.42f))
        }
    }
}

/** Gamepad/keyboard hint bar, shown only while navigating without a pointer. */
@Composable
fun PadHints(modifier: Modifier = Modifier) {
    val hub = LocalInput.current
    if (!hub.navMode) return
    Box(modifier.background(Color(0xCC0B0907)).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Txt(t(qafila.core.L("Ⓐ اختيار · Ⓑ رجوع · LB/RB تبويب · ☰ القائمة", "Ⓐ select · Ⓑ back · LB/RB tabs · ☰ menu")), Type.label(12f, Pal.sand))
    }
}
