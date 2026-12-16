package app.thawani

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

enum class Mood { Happy, Cheer, Wow, Worry, Think }

/** تعطيل الحركة (للاختبارات واللقطات). */
object KidFx { var anim = true }

/** «مِشمِش»: القطة المرشدة، مرسومة بالكود بلا صور. */
@Composable
fun Cat(mood: Mood, modifier: Modifier = Modifier.size(150.dp)) {
    var bob = 0f; var blink = 0f; var wag = 0f
    if (KidFx.anim) {
        val tr = rememberInfiniteTransition(label = "cat")
        val b by tr.animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse), label = "bob")
        val bl by tr.animateFloat(0f, 1f, infiniteRepeatable(keyframes { durationMillis = 3400; 0f at 0; 0f at 3100; 1f at 3200; 0f at 3300 }), label = "blink")
        val w by tr.animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse), label = "wag")
        bob = b; blink = bl; wag = w
    }
    Canvas(modifier) {
        val s = size.minDimension / 200f
        val dy = (bob * 4f) - 2f
        fun o(x: Float, y: Float) = Offset(x * s, (y + dy) * s)
        val orange = Color(0xFFF4A340); val dark = Color(0xFFD9822B); val cream = Color(0xFFFFE9C9)
        val ink = Color(0xFF3B2A20); val pink = Color(0xFFFF9FA8)

        // الذيل
        val tail = Path().apply {
            moveTo(142 * s, (168 + dy) * s)
            cubicTo(192 * s, (160 + wag * 14 + dy) * s, 198 * s, (105 + wag * 10 + dy) * s, 168 * s, (96 + dy) * s)
        }
        drawPath(tail, orange, style = Stroke(width = 17 * s, cap = StrokeCap.Round))
        drawPath(tail, dark, style = Stroke(width = 3 * s, cap = StrokeCap.Round), alpha = .25f)
        // الجسم
        drawRoundRect(orange, o(58f, 118f), Size(84f * s, 72f * s), CornerRadius(36 * s))
        drawOval(cream, o(76f, 138f), Size(48f * s, 50f * s))
        // الأذنان
        val ear1 = Path().apply { moveTo(46 * s, (76 + dy) * s); lineTo(54 * s, (14 + dy) * s); lineTo(98 * s, (48 + dy) * s); close() }
        val ear2 = Path().apply { moveTo(154 * s, (76 + dy) * s); lineTo(146 * s, (14 + dy) * s); lineTo(102 * s, (48 + dy) * s); close() }
        drawPath(ear1, orange); drawPath(ear2, orange)
        val in1 = Path().apply { moveTo(57 * s, (66 + dy) * s); lineTo(60 * s, (32 + dy) * s); lineTo(86 * s, (52 + dy) * s); close() }
        val in2 = Path().apply { moveTo(143 * s, (66 + dy) * s); lineTo(140 * s, (32 + dy) * s); lineTo(114 * s, (52 + dy) * s); close() }
        drawPath(in1, pink); drawPath(in2, pink)
        // الرأس
        drawOval(orange, o(38f, 36f), Size(124f * s, 104f * s))
        // خطوط الجبهة
        listOf(-14f, 0f, 14f).forEach { dx ->
            drawLine(dark, o(100f + dx, 40f), o(100f + dx, 54f - kotlin.math.abs(dx) * .25f), strokeWidth = 4 * s, cap = StrokeCap.Round)
        }
        // الفم والخدّان
        drawOval(cream, o(70f, 92f), Size(60f * s, 42f * s))
        drawCircle(pink.copy(alpha = .55f), 9 * s, o(56f, 100f)); drawCircle(pink.copy(alpha = .55f), 9 * s, o(144f, 100f))
        // العيون
        val closed = blink > .5f || mood == Mood.Cheer
        listOf(76f, 124f).forEach { ex ->
            if (closed) {
                drawArc(ink, 200f, 140f, false, o(ex - 10f, 76f), Size(20f * s, 16f * s), style = Stroke(width = 4 * s, cap = StrokeCap.Round))
            } else {
                val r = if (mood == Mood.Wow) 13f else 11f
                drawCircle(Color.White, r * s, o(ex, 82f)); drawCircle(ink, (r * .58f) * s, o(ex, 83f))
                drawCircle(Color.White, 2.4f * s, o(ex + 2.5f, 80f))
            }
        }
        // الحواجب
        when (mood) {
            Mood.Worry -> {
                drawLine(ink, o(62f, 66f), o(88f, 58f), strokeWidth = 3.5f * s, cap = StrokeCap.Round)
                drawLine(ink, o(138f, 66f), o(112f, 58f), strokeWidth = 3.5f * s, cap = StrokeCap.Round)
            }
            Mood.Think -> drawLine(ink, o(112f, 62f), o(138f, 54f), strokeWidth = 3.5f * s, cap = StrokeCap.Round)
            else -> {}
        }
        // الأنف
        val nose = Path().apply { moveTo(93 * s, (98 + dy) * s); lineTo(107 * s, (98 + dy) * s); lineTo(100 * s, (106 + dy) * s); close() }
        drawPath(nose, pink)
        // الفم
        when (mood) {
            Mood.Happy, Mood.Think -> {
                drawArc(ink, 10f, 150f, false, o(88f, 104f), Size(12f * s, 11f * s), style = Stroke(width = 3 * s, cap = StrokeCap.Round))
                drawArc(ink, 20f, 150f, false, o(100f, 104f), Size(12f * s, 11f * s), style = Stroke(width = 3 * s, cap = StrokeCap.Round))
            }
            Mood.Cheer -> {
                val m = Path().apply { moveTo(88 * s, (108 + dy) * s); quadraticTo(100 * s, (128 + dy) * s, 112 * s, (108 + dy) * s); close() }
                drawPath(m, ink); drawCircle(pink, 5 * s, o(100f, 118f))
            }
            Mood.Wow -> drawOval(ink, o(93f, 108f), Size(14f * s, 17f * s))
            Mood.Worry -> drawArc(ink, 200f, 140f, false, o(88f, 112f), Size(24f * s, 12f * s), style = Stroke(width = 3 * s, cap = StrokeCap.Round))
        }
        // الشوارب
        listOf(-1f, 1f).forEach { d ->
            drawLine(ink.copy(alpha = .7f), o(100f + d * 24f, 104f), o(100f + d * 52f, 98f), strokeWidth = 2 * s, cap = StrokeCap.Round)
            drawLine(ink.copy(alpha = .7f), o(100f + d * 24f, 110f), o(100f + d * 52f, 112f), strokeWidth = 2 * s, cap = StrokeCap.Round)
        }
        // شارة الإسعاف على الصدر
        drawCircle(Color.White, 12 * s, o(100f, 150f))
        drawRoundRect(Color(0xFFD0392B), o(95f, 140f), Size(10f * s, 20f * s), CornerRadius(2 * s))
        drawRoundRect(Color(0xFFD0392B), o(90f, 145f), Size(20f * s, 10f * s), CornerRadius(2 * s))
        // الكفّان
        drawOval(cream, o(70f, 176f), Size(24f * s, 16f * s)); drawOval(cream, o(106f, 176f), Size(24f * s, 16f * s))
    }
}
