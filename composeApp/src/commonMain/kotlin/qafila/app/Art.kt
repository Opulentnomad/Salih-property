package qafila.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import qafila.core.Rng
import qafila.model.Biome
import qafila.model.GoodCategory
import qafila.model.NodeKind
import qafila.model.SeasonPhase
import qafila.model.Weather
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Sky/ground palette for a scene, varied by biome, time of day and weather. */
class ScenePalette(val skyTop: Color, val skyBottom: Color, val far: Color, val mid: Color, val near: Color, val sun: Color, val night: Boolean, val haze: Color)

object Art {
    fun palette(biome: Biome, hour: Float, weather: Weather = Weather.CLEAR): ScenePalette {
        val night = hour < 5.5f || hour > 19.5f
        val dusk = hour in 17f..19.5f || hour in 5.5f..7f
        val ground = when (biome) {
            Biome.SAND -> Triple(Color(0xFFC98E52), Color(0xFFD9A066), Color(0xFFE8B97A))
            Biome.GRAVEL -> Triple(Color(0xFF8D7458), Color(0xFFA68A68), Color(0xFFBBA07A))
            Biome.MOUNTAIN -> Triple(Color(0xFF5C5E4E), Color(0xFF6F7558), Color(0xFF8A8D66))
            Biome.COAST -> Triple(Color(0xFF3F7189), Color(0xFFD7BE8C), Color(0xFFE5CFA0))
            Biome.WADI -> Triple(Color(0xFF7A7650), Color(0xFF5E7A44), Color(0xFF7E9450))
            Biome.HARRAH -> Triple(Color(0xFF3A3532), Color(0xFF4A423C), Color(0xFF5E5249))
            Biome.SABKHA -> Triple(Color(0xFFBFB6A2), Color(0xFFD6CFBC), Color(0xFFE8E2D2))
            Biome.STEPPE -> Triple(Color(0xFF8A8A55), Color(0xFF9DA062), Color(0xFFB2B271))
        }
        var skyTop = if (night) Color(0xFF0D1330) else if (dusk) Color(0xFF3B3A6E) else Color(0xFF5E9BC9)
        var skyBottom = if (night) Color(0xFF23284A) else if (dusk) Color(0xFFE89A5C) else Color(0xFFE9D3A6)
        var haze = Color.Transparent
        when (weather) {
            Weather.SANDSTORM -> { skyTop = Color(0xFF8A5A30); skyBottom = Color(0xFFC98E52); haze = Color(0x88B07A44) }
            Weather.RAIN -> { skyTop = Color(0xFF4A5566); skyBottom = Color(0xFF8C96A0); haze = Color(0x33445566) }
            Weather.FOG -> { haze = Color(0x77D8D8D0) }
            Weather.SCORCHING -> { skyBottom = Color(0xFFF2D49A); haze = Color(0x22FFFFFF) }
            else -> {}
        }
        val dim = if (night) 0.45f else if (dusk) 0.8f else 1f
        fun d(c: Color) = lerp(Color(0xFF0D1024), c, dim)
        return ScenePalette(skyTop, skyBottom, d(ground.first), d(ground.second), d(ground.third),
            if (night) Color(0xFFEDE6CF) else Color(0xFFFFE3A0), night, haze)
    }

    /** Layered landscape with optional caravan; [phase] 0..1 scrolls the caravan, [seed] varies the dunes. */
    fun scene(d: DrawScope, pal: ScenePalette, biome: Biome, seed: Long, phase: Float = 0f, caravan: Int = 5, palms: Boolean = false) = with(d) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(pal.skyTop, pal.skyBottom), 0f, h * 0.7f))
        val r = Rng.seeded(seed)
        if (pal.night) {
            repeat(70) { drawCircle(Color.White.copy(alpha = r.range(0.25, 0.9).toFloat()), r.range(0.6, 1.8).toFloat(), Offset(r.range(0.0, w.toDouble()).toFloat(), r.range(0.0, h * 0.5).toFloat())) }
            drawCircle(pal.sun, h * 0.05f, Offset(w * 0.78f, h * 0.18f))
            drawCircle(pal.skyTop, h * 0.045f, Offset(w * 0.79f, h * 0.17f))
        } else {
            drawCircle(pal.sun.copy(alpha = 0.25f), h * 0.12f, Offset(w * 0.75f, h * 0.22f))
            drawCircle(pal.sun, h * 0.065f, Offset(w * 0.75f, h * 0.22f))
        }
        val bands = listOf(Triple(pal.far, 0.52f, 0.05f), Triple(pal.mid, 0.64f, 0.06f), Triple(pal.near, 0.78f, 0.05f))
        for ((i, b) in bands.withIndex()) {
            val (col, base, amp) = b
            val path = Path()
            path.moveTo(0f, h)
            val waves = 2 + i + r.nextInt(2)
            val off = r.nextDouble() * PI * 2
            var x = 0f
            val stepX = w / 60f
            while (x <= w + stepX) {
                val t = x / w
                val y = when (biome) {
                    Biome.MOUNTAIN, Biome.HARRAH -> h * (base - amp * 2.2f * kotlin.math.abs(sin(t * waves * PI + off)).toFloat() - amp * 0.4f * sin(t * 13 + off).toFloat())
                    Biome.COAST -> if (i == 0) h * (base + 0.02f) else h * (base - amp * 0.4f * sin(t * waves * PI + off).toFloat())
                    Biome.SABKHA, Biome.STEPPE -> h * (base - amp * 0.35f * sin(t * waves * PI + off).toFloat())
                    else -> h * (base - amp * (0.6f * sin(t * waves * PI + off) + 0.4f * sin(t * waves * 2.3 * PI + off * 1.7)).toFloat())
                }
                path.lineTo(x, y)
                x += stepX
            }
            path.lineTo(w, h); path.close()
            drawPath(path, col)
            if (biome == Biome.COAST && i == 0) {
                for (k in 0..6) drawLine(Color.White.copy(alpha = 0.25f), Offset(w * (0.05f + k * 0.14f), h * (base + 0.05f)), Offset(w * (0.11f + k * 0.14f), h * (base + 0.05f)), 1.5f)
            }
        }
        if (palms || biome == Biome.WADI) {
            for (k in 0 until 4) palm(this, Offset(w * (0.1f + k * 0.08f + r.range(0.0, 0.03).toFloat()), h * 0.7f), h * r.range(0.16, 0.24).toFloat(), lerp(pal.near, Color(0xFF1E2A12), 0.75f))
        }
        if (biome == Biome.HARRAH) repeat(40) { drawCircle(Color(0xFF221E1B), r.range(1.0, 3.0).toFloat(), Offset(r.range(0.0, w.toDouble()).toFloat(), r.range(h * 0.72, h * 0.98).toFloat())) }
        if (caravan > 0) {
            val baseX = w * (0.15f + 0.7f * phase)
            for (k in 0 until caravan) {
                val bob = sin((phase * 40 + k) * 1.0).toFloat() * h * 0.004f
                camel(this, Offset(baseX - k * w * 0.055f, h * 0.8f + bob), h * 0.07f, Color(0xFF2A1D12), k == 0)
            }
        }
        if (pal.haze != Color.Transparent) drawRect(pal.haze)
    }

    fun palm(d: DrawScope, base: Offset, height: Float, color: Color) = with(d) {
        val top = Offset(base.x + height * 0.12f, base.y - height)
        val trunk = Path().apply {
            moveTo(base.x - height * 0.025f, base.y)
            quadraticTo(base.x + height * 0.05f, base.y - height * 0.5f, top.x, top.y)
            lineTo(top.x + height * 0.02f, top.y)
            quadraticTo(base.x + height * 0.08f, base.y - height * 0.5f, base.x + height * 0.025f, base.y)
            close()
        }
        drawPath(trunk, color)
        for (i in 0 until 7) {
            val a = -PI * 0.95 + i * PI * 0.95 / 6 - 0.1
            val tip = Offset(top.x + (cos(a) * height * 0.42).toFloat(), top.y + (sin(a) * height * 0.28).toFloat() + height * 0.1f)
            val frond = Path().apply {
                moveTo(top.x, top.y)
                quadraticTo((top.x + tip.x) / 2, top.y - height * 0.08f, tip.x, tip.y)
                quadraticTo((top.x + tip.x) / 2, top.y + height * 0.02f, top.x, top.y + height * 0.02f)
                close()
            }
            drawPath(frond, color)
        }
    }

    /** Side-view camel silhouette; [lead] adds a rider. */
    fun camel(d: DrawScope, feet: Offset, s: Float, color: Color, lead: Boolean = false) = with(d) {
        val p = Path().apply {
            moveTo(feet.x - s * 0.9f, feet.y - s * 1.0f)
            cubicTo(feet.x - s * 0.8f, feet.y - s * 1.7f, feet.x - s * 0.2f, feet.y - s * 1.8f, feet.x - s * 0.05f, feet.y - s * 1.35f) // hump
            cubicTo(feet.x + s * 0.2f, feet.y - s * 1.5f, feet.x + s * 0.5f, feet.y - s * 1.45f, feet.x + s * 0.6f, feet.y - s * 1.15f)
            lineTo(feet.x + s * 0.85f, feet.y - s * 1.65f) // neck
            lineTo(feet.x + s * 1.15f, feet.y - s * 1.62f) // head
            lineTo(feet.x + s * 1.18f, feet.y - s * 1.5f)
            lineTo(feet.x + s * 0.95f, feet.y - s * 1.47f)
            lineTo(feet.x + s * 0.72f, feet.y - s * 0.95f)
            lineTo(feet.x + s * 0.55f, feet.y - s * 0.9f)
            close()
        }
        drawPath(p, color)
        val leg = s * 0.07f
        for (lx in listOf(-0.75f, -0.55f, 0.35f, 0.55f)) drawLine(color, Offset(feet.x + s * lx, feet.y - s * 0.95f), Offset(feet.x + s * lx, feet.y), leg * 1.6f, StrokeCap.Round)
        // pack load
        drawRoundRect(lerp(color, Color(0xFF8C5A2B), 0.55f), Offset(feet.x - s * 0.62f, feet.y - s * 1.62f), Size(s * 0.6f, s * 0.42f), androidx.compose.ui.geometry.CornerRadius(s * 0.08f))
        if (lead) {
            drawCircle(color, s * 0.13f, Offset(feet.x - s * 0.15f, feet.y - s * 2.15f))
            drawLine(color, Offset(feet.x - s * 0.15f, feet.y - s * 2.0f), Offset(feet.x - s * 0.2f, feet.y - s * 1.6f), s * 0.16f, StrokeCap.Round)
        }
    }

    /** Map icon for a node kind, centred at c with radius r. */
    fun nodeIcon(d: DrawScope, kind: NodeKind, c: Offset, r: Float, fill: Color, ink: Color) = with(d) {
        when (kind) {
            NodeKind.GREAT_MARKET -> {
                drawPath(starPath(c, r * 1.35f, r * 0.62f, 8), fill)
                drawPath(starPath(c, r * 1.35f, r * 0.62f, 8), ink, style = Stroke(r * 0.12f))
                drawCircle(ink, r * 0.3f, c)
            }
            NodeKind.CITY, NodeKind.TOWN, NodeKind.PORT -> {
                val big = kind == NodeKind.CITY
                val rr = if (big) r * 1.12f else r
                drawCircle(fill, rr, c)
                drawCircle(ink, rr, c, style = Stroke(r * 0.12f))
                // dome and walls
                drawArc(ink, 180f, 180f, true, Offset(c.x - rr * 0.38f, c.y - rr * 0.55f), Size(rr * 0.76f, rr * 0.7f))
                drawRect(ink, Offset(c.x - rr * 0.5f, c.y - rr * 0.2f), Size(rr, rr * 0.5f))
                if (kind == NodeKind.PORT) drawLine(ink, Offset(c.x, c.y + rr * 0.45f), Offset(c.x, c.y + rr * 0.75f), r * 0.1f)
            }
            NodeKind.OASIS -> {
                drawCircle(fill, r, c)
                drawCircle(ink, r, c, style = Stroke(r * 0.12f))
                palm(this, Offset(c.x - r * 0.1f, c.y + r * 0.55f), r * 1.1f, ink)
            }
            NodeKind.CAMP -> {
                drawCircle(fill, r, c)
                drawCircle(ink, r, c, style = Stroke(r * 0.12f))
                val tent = Path().apply { moveTo(c.x - r * 0.6f, c.y + r * 0.35f); lineTo(c.x, c.y - r * 0.45f); lineTo(c.x + r * 0.6f, c.y + r * 0.35f); close() }
                drawPath(tent, ink)
            }
            NodeKind.KHAN -> {
                drawRect(fill, Offset(c.x - r, c.y - r), Size(r * 2, r * 2))
                drawRect(ink, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(r * 0.12f))
                drawRect(ink, Offset(c.x - r * 0.3f, c.y - r * 0.1f), Size(r * 0.6f, r * 0.9f))
            }
            NodeKind.WELL -> {
                drawCircle(fill, r * 0.8f, c)
                drawCircle(ink, r * 0.8f, c, style = Stroke(r * 0.12f))
                drawCircle(Pal.water, r * 0.38f, c)
            }
            NodeKind.PASS -> {
                val m = Path().apply { moveTo(c.x - r, c.y + r * 0.6f); lineTo(c.x - r * 0.35f, c.y - r * 0.7f); lineTo(c.x, c.y); lineTo(c.x + r * 0.35f, c.y - r * 0.7f); lineTo(c.x + r, c.y + r * 0.6f); close() }
                drawPath(m, fill); drawPath(m, ink, style = Stroke(r * 0.12f))
            }
            NodeKind.RUINS -> {
                drawCircle(fill, r * 0.9f, c)
                drawCircle(ink, r * 0.9f, c, style = Stroke(r * 0.12f))
                for (k in -1..1) drawRect(ink, Offset(c.x + k * r * 0.38f - r * 0.1f, c.y - r * (0.5f - 0.15f * (k * k))), Size(r * 0.2f, r * (0.9f - 0.15f * k * k)))
            }
        }
    }

    /** Small vector glyph for a good category. */
    fun goodGlyph(d: DrawScope, cat: GoodCategory, c: Offset, r: Float, color: Color) = with(d) {
        when (cat) {
            GoodCategory.STAPLE -> { // sack
                val p = Path().apply { moveTo(c.x - r * 0.6f, c.y + r * 0.8f); quadraticTo(c.x - r * 0.9f, c.y - r * 0.1f, c.x - r * 0.25f, c.y - r * 0.5f); lineTo(c.x + r * 0.25f, c.y - r * 0.5f); quadraticTo(c.x + r * 0.9f, c.y - r * 0.1f, c.x + r * 0.6f, c.y + r * 0.8f); close() }
                drawPath(p, color); drawLine(color, Offset(c.x - r * 0.3f, c.y - r * 0.75f), Offset(c.x + r * 0.3f, c.y - r * 0.75f), r * 0.2f, StrokeCap.Round)
            }
            GoodCategory.LUXURY -> { val p = Path().apply { moveTo(c.x, c.y - r * 0.8f); lineTo(c.x + r * 0.8f, c.y - r * 0.2f); lineTo(c.x, c.y + r * 0.85f); lineTo(c.x - r * 0.8f, c.y - r * 0.2f); close() }; drawPath(p, color) }
            GoodCategory.AROMATIC -> { drawArc(color, 0f, 180f, true, Offset(c.x - r * 0.6f, c.y - r * 0.1f), Size(r * 1.2f, r * 0.9f)); for (k in -1..1) drawLine(color, Offset(c.x + k * r * 0.3f, c.y - r * 0.2f), Offset(c.x + k * r * 0.3f + r * 0.15f, c.y - r * 0.85f), r * 0.12f, StrokeCap.Round) }
            GoodCategory.SPICE -> { for ((i, o) in listOf(Offset(0f, -0.45f), Offset(-0.45f, 0.3f), Offset(0.45f, 0.3f)).withIndex()) drawCircle(color, r * (0.32f + i * 0.02f), Offset(c.x + o.x * r, c.y + o.y * r)) }
            GoodCategory.TEXTILE -> { drawRoundRect(color, Offset(c.x - r * 0.8f, c.y - r * 0.45f), Size(r * 1.6f, r * 0.9f), androidx.compose.ui.geometry.CornerRadius(r * 0.45f)); drawCircle(Pal.bg, r * 0.18f, Offset(c.x + r * 0.55f, c.y)) }
            GoodCategory.METAL -> { val p = Path().apply { moveTo(c.x - r * 0.85f, c.y + r * 0.45f); lineTo(c.x - r * 0.5f, c.y - r * 0.35f); lineTo(c.x + r * 0.5f, c.y - r * 0.35f); lineTo(c.x + r * 0.85f, c.y + r * 0.45f); close() }; drawPath(p, color) }
            GoodCategory.CRAFT -> { drawOval(color, Offset(c.x - r * 0.55f, c.y - r * 0.4f), Size(r * 1.1f, r * 1.15f)); drawRect(color, Offset(c.x - r * 0.25f, c.y - r * 0.8f), Size(r * 0.5f, r * 0.45f)) }
            GoodCategory.ANIMAL -> { drawOval(color, Offset(c.x - r * 0.7f, c.y - r * 0.3f), Size(r * 1.2f, r * 0.7f)); drawLine(color, Offset(c.x + r * 0.3f, c.y - r * 0.1f), Offset(c.x + r * 0.7f, c.y - r * 0.8f), r * 0.25f, StrokeCap.Round) }
            GoodCategory.KNOWLEDGE -> { drawRect(color, Offset(c.x - r * 0.75f, c.y - r * 0.55f), Size(r * 0.7f, r * 1.1f)); drawRect(color, Offset(c.x + r * 0.05f, c.y - r * 0.55f), Size(r * 0.7f, r * 1.1f)) }
            GoodCategory.SEA -> { drawArc(color, 180f, 180f, true, Offset(c.x - r * 0.8f, c.y - r * 0.6f), Size(r * 1.6f, r * 1.4f)); drawCircle(Color.White, r * 0.22f, Offset(c.x, c.y + r * 0.05f)) }
        }
    }

    /** Illustration for an event card, keyed by the event's art motif. */
    fun eventArt(d: DrawScope, art: String, seed: Long, weather: Weather, season: SeasonPhase) {
        val hour = when (art) { "night", "camp" -> 21f; "storm" -> 13f; else -> 9f + (seed % 8).toFloat() }
        val biome = when (art) {
            "mountain" -> Biome.MOUNTAIN; "coast", "sea" -> Biome.COAST; "oasis", "well" -> Biome.WADI
            "ruins" -> Biome.GRAVEL; "town", "market" -> Biome.GRAVEL; else -> Biome.SAND
        }
        val w = if (art == "storm") Weather.SANDSTORM else weather
        val pal = palette(biome, hour, w)
        scene(d, pal, biome, seed, phase = 0.45f, caravan = if (art in setOf("town", "market", "ruins")) 0 else 3, palms = art == "oasis" || art == "well")
        with(d) {
            val wd = size.width; val h = size.height
            when (art) {
                "town", "market" -> {
                    val ink = Color(0xFF3A2A1C)
                    for (k in 0 until 7) {
                        val bx = wd * (0.12f + k * 0.11f); val bh = h * (0.16f + (k % 3) * 0.06f)
                        drawRect(ink, Offset(bx, h * 0.78f - bh), Size(wd * 0.09f, bh))
                        if (k % 2 == 0) drawArc(ink, 180f, 180f, true, Offset(bx + wd * 0.01f, h * 0.78f - bh - wd * 0.035f), Size(wd * 0.07f, wd * 0.07f))
                        drawRect(Color(0xFFE0B060).copy(alpha = 0.6f), Offset(bx + wd * 0.035f, h * 0.78f - bh * 0.5f), Size(wd * 0.02f, bh * 0.2f))
                    }
                    if (art == "market") for (k in 0 until 4) drawArc(Color(0xFFB5523B), 180f, 180f, true, Offset(wd * (0.2f + k * 0.17f), h * 0.74f), Size(wd * 0.12f, h * 0.08f))
                }
                "ruins" -> {
                    val ink = Color(0xFF6B5A48)
                    for (k in 0 until 6) {
                        val bx = wd * (0.2f + k * 0.1f); val ch = h * (0.1f + ((seed + k) % 4) * 0.05f)
                        drawRect(ink, Offset(bx, h * 0.8f - ch), Size(wd * 0.035f, ch))
                    }
                    drawRect(ink, Offset(wd * 0.2f, h * 0.55f), Size(wd * 0.25f, h * 0.025f))
                }
                "well" -> {
                    drawOval(Color(0xFF6B5A48), Offset(wd * 0.45f, h * 0.72f), Size(wd * 0.12f, h * 0.06f))
                    drawOval(Pal.water, Offset(wd * 0.465f, h * 0.73f), Size(wd * 0.09f, h * 0.035f))
                    drawLine(Color(0xFF3A2A1C), Offset(wd * 0.45f, h * 0.73f), Offset(wd * 0.47f, h * 0.55f), 4f)
                    drawLine(Color(0xFF3A2A1C), Offset(wd * 0.57f, h * 0.73f), Offset(wd * 0.55f, h * 0.55f), 4f)
                    drawLine(Color(0xFF3A2A1C), Offset(wd * 0.46f, h * 0.56f), Offset(wd * 0.56f, h * 0.56f), 4f)
                }
                "camp", "night" -> {
                    val tent = Path().apply { moveTo(wd * 0.55f, h * 0.8f); lineTo(wd * 0.62f, h * 0.66f); lineTo(wd * 0.8f, h * 0.64f); lineTo(wd * 0.86f, h * 0.8f); close() }
                    drawPath(tent, Color(0xFF14100C))
                    drawCircle(Color(0xFFFFB347).copy(alpha = 0.35f), h * 0.08f, Offset(wd * 0.45f, h * 0.8f))
                    drawCircle(Color(0xFFFFB347), h * 0.018f, Offset(wd * 0.45f, h * 0.8f))
                }
                "raiders", "toll" -> {
                    for (k in 0 until 5) {
                        val x = wd * (0.62f + k * 0.07f); val y = h * 0.62f
                        drawLine(Color(0xFF14100C), Offset(x, y), Offset(x, y + h * 0.12f), wd * 0.012f, StrokeCap.Round)
                        drawCircle(Color(0xFF14100C), wd * 0.012f, Offset(x, y - wd * 0.008f))
                        if (art == "raiders") drawLine(Color(0xFF14100C), Offset(x + wd * 0.01f, y + h * 0.02f), Offset(x + wd * 0.03f, y - h * 0.08f), 2f)
                    }
                }
                "beast" -> {
                    for (k in 0 until 3) {
                        val x = wd * (0.65f + k * 0.08f); val y = h * 0.74f
                        drawOval(Color(0xFF1C1712), Offset(x, y), Size(wd * 0.06f, h * 0.04f))
                        drawCircle(Color(0xFFFFE07A), 2.5f, Offset(x + wd * 0.055f, y + h * 0.008f))
                    }
                }
                "sea", "coast" -> {
                    val hull = Path().apply { moveTo(wd * 0.6f, h * 0.6f); lineTo(wd * 0.8f, h * 0.6f); lineTo(wd * 0.76f, h * 0.65f); lineTo(wd * 0.63f, h * 0.65f); close() }
                    drawPath(hull, Color(0xFF3A2A1C))
                    val sail = Path().apply { moveTo(wd * 0.69f, h * 0.6f); lineTo(wd * 0.7f, h * 0.42f); lineTo(wd * 0.78f, h * 0.58f); close() }
                    drawPath(sail, Color(0xFFF0E2C4))
                }
                "storm" -> {
                    val r = Rng.seeded(seed)
                    repeat(60) { drawLine(Color(0x66E8C089), Offset(r.range(0.0, wd.toDouble()).toFloat(), r.range(0.0, h.toDouble()).toFloat()), Offset(r.range(0.0, wd.toDouble()).toFloat() + 40f, r.range(0.0, h.toDouble()).toFloat() + 4f), 1.5f) }
                }
                else -> {}
            }
        }
    }
}
