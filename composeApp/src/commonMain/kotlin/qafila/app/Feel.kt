package qafila.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import qafila.state.GameState
import kotlin.math.PI
import kotlin.math.sin

/*
 * Small responses that make actions feel physical. All of them are short and finite (nothing redraws at rest),
 * and all movement is off under reduced motion.
 */

/** The number itself, counting up or down to its new value. */
@Composable
fun rolling(value: Int): Int {
    val reduced = LocalReducedMotion.current
    return animateIntAsState(value, if (reduced) snap() else tween(420)).value
}

/** How much [value] has just changed, or null when it hasn't for a moment; quick changes add up. */
@Composable
fun recentChange(value: Int): Int? {
    var last by remember { mutableStateOf(value) }
    var delta by remember { mutableStateOf(0) }
    LaunchedEffect(value) {
        delta += value - last
        last = value
        if (delta != 0) { delay(1400); delta = 0 }
    }
    return delta.takeIf { it != 0 }
}

/** Signed number; the left-to-right mark keeps the sign in front of the digits inside Arabic text. */
fun signedChange(d: Int): String = "\u200E" + if (d > 0) "+$d" else "−${-d}"

/** A short sideways shake each time [key] grows (a blow landed). */
@Composable
fun Modifier.shakeOn(key: Int): Modifier {
    val reduced = LocalReducedMotion.current
    val p = remember { Animatable(1f) }
    var seen by remember { mutableStateOf(key) }
    LaunchedEffect(key) {
        if (key != seen && !reduced) { p.snapTo(0f); p.animateTo(1f, tween(340)) }
        seen = key
    }
    return graphicsLayer { translationX = sin(p.value * 6 * PI).toFloat() * (1f - p.value) * 9.dp.toPx() }
}

/** Fades and settles a panel into place when it first appears. */
@Composable
fun Modifier.settleIn(): Modifier {
    val reduced = LocalReducedMotion.current
    val p = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) { p.animateTo(1f, tween(150)) }
    return graphicsLayer { alpha = p.value; scaleX = 0.975f + 0.025f * p.value; scaleY = scaleX }
}

/** Phone vibration for blows and closed deals (system haptics: no permission, silent on desktop). */
@Composable
fun FeelHaptics(app: AppState, session: GameSession) {
    val h = LocalHapticFeedback.current
    val on = app.settings.haptics
    var seen by remember { mutableStateOf(session.hurt to session.deals) }
    LaunchedEffect(session.hurt, session.deals) {
        val before = seen
        seen = session.hurt to session.deals
        if (!on) return@LaunchedEffect
        if (session.hurt > before.first) h.performHapticFeedback(HapticFeedbackType.LongPress)
        else if (session.deals > before.second) h.performHapticFeedback(HapticFeedbackType.ContextClick)
    }
}

/** Names the stop just reached. Purely visual: it never takes touches or focus, and leaves by itself. */
@Composable
fun ArrivalBanner(s: GameState, show: JourneyShow, onDone: () -> Unit) {
    val reduced = LocalReducedMotion.current
    val p = remember(show.id) { Animatable(if (reduced) 1f else 0f) }
    val done = rememberUpdatedState(onDone)
    LaunchedEffect(show.id) {
        if (!reduced) p.animateTo(1f, tween(260))
        delay(1500)
        if (!reduced) p.animateTo(0f, tween(300))
        done.value()
    }
    val node = s.map.nodes[show.dest]
    Box(Modifier.fillMaxSize().padding(top = 64.dp), contentAlignment = Alignment.TopCenter) {
        Panel(Modifier.graphicsLayer { alpha = p.value; translationY = (p.value - 1f) * 24.dp.toPx() }, padding = 14.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Txt(t(qafila.sim.Names.node(s, node.id)), Type.title(26f))
                PatternBand(Modifier.width(150.dp).height(8.dp))
                Txt("${t(node.kind.label)} · ${t(node.biome.label)}", Type.label(13f))
            }
        }
    }
}
