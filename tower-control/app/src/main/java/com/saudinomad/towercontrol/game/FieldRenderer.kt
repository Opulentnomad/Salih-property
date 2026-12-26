package com.saudinomad.towercontrol.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.saudinomad.towercontrol.engine.AcState
import com.saudinomad.towercontrol.engine.Aircraft
import com.saudinomad.towercontrol.engine.AircraftClass
import com.saudinomad.towercontrol.engine.Backdrop
import com.saudinomad.towercontrol.engine.Balance
import com.saudinomad.towercontrol.engine.GameEngine
import com.saudinomad.towercontrol.engine.Geo
import com.saudinomad.towercontrol.engine.PathBuffer
import com.saudinomad.towercontrol.engine.PathKind
import com.saudinomad.towercontrol.engine.Role
import com.saudinomad.towercontrol.engine.Rng
import com.saudinomad.towercontrol.engine.RunwayDef
import com.saudinomad.towercontrol.engine.Verdict
import com.saudinomad.towercontrol.ui.components.drawSweep
import com.saudinomad.towercontrol.ui.theme.Tc
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * World <-> screen mapping. The base field is fitted into the canvas at a uniform scale and the
 * sky is then extended (minX..maxX, minY..maxY) so the radar fills the whole canvas: taller on
 * phones, wider on unfolded foldables and tablets.
 */
class FieldTransform {
    var scale = 1f
    var ox = 0f
    var oy = 0f
    var ready = false
        private set
    var minX = 0.0
        private set
    var minY = 0.0
        private set
    var maxX = Balance.FIELD_W
        private set
    var maxY = Balance.FIELD_H
        private set

    fun update(width: Float, height: Float) {
        if (width <= 0f || height <= 0f) return
        scale = min(width / Balance.FIELD_W.toFloat(), height / Balance.FIELD_H.toFloat())
        ox = (width - Balance.FIELD_W.toFloat() * scale) / 2f
        oy = (height - Balance.FIELD_H.toFloat() * scale) / 2f
        minX = wx(0f)
        minY = wy(0f)
        maxX = wx(width)
        maxY = wy(height)
        ready = true
    }

    /** Applies this screen's bounds to the engine; true if the playable area changed. */
    fun applyTo(e: GameEngine): Boolean = ready && e.setBounds(minX, minY, maxX, maxY)

    fun sx(x: Double) = ox + x.toFloat() * scale
    fun sy(y: Double) = oy + y.toFloat() * scale
    fun wx(px: Float) = ((px - ox) / scale).toDouble()
    fun wy(py: Float) = ((py - oy) / scale).toDouble()
}

/** Settings the renderer needs. */
class RenderOptions {
    var reduceFlashing = false
}

/**
 * Draws the radar field. Holds every reusable object (paths, brushes, text layouts) so a
 * frame allocates nothing in steady state.
 */
class FieldRenderer(private val measurer: TextMeasurer, private val density: Density) {
    private val work = Path()
    private val glow = Path()
    private val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
    private val dashFine = PathEffect.dashPathEffect(floatArrayOf(6f, 8f))
    private val labels = HashMap<String, TextLayoutResult>()
    private val labelStyle = TextStyle(fontSize = 11.sp, fontFamily = Tc.Mono, fontWeight = FontWeight.SemiBold, color = Tc.Text)
    private val runwayStyle = TextStyle(fontSize = 12.sp, fontFamily = Tc.Mono, fontWeight = FontWeight.Bold, color = Tc.Text)
    private val popStyle = TextStyle(fontSize = 20.sp, fontFamily = Tc.Mono, fontWeight = FontWeight.Bold, color = Tc.Gold)
    private val bigStyle = TextStyle(fontSize = 14.sp, fontFamily = Tc.Mono, fontWeight = FontWeight.Bold, color = Tc.Text)

    private val shapes = HashMap<AircraftClass, Path>().apply {
        put(AircraftClass.JET, jetShape())
        put(AircraftClass.LIGHT, lightShape())
        put(AircraftClass.HEAVY, heavyShape())
        put(AircraftClass.HELI, heliShape())
        put(AircraftClass.REGIONAL, regionalShape())
        put(AircraftClass.SUPER, superShape())
    }

    private var fogBrush: Brush? = null
    private var fogKey = -1f
    private var fogCenter = Offset.Zero
    private var backdrop: BackdropCache? = null

    // Floating "+points" where an aircraft landed or left (fixed pool, reused).
    private val popText = arrayOfNulls<String>(6)
    private val popX = DoubleArray(6)
    private val popY = DoubleArray(6)
    private val popAt = FloatArray(6)
    private var popNext = 0

    fun popup(points: Int, x: Double, y: Double, clock: Float) {
        popText[popNext] = "+$points"
        popX[popNext] = x
        popY[popNext] = y
        popAt[popNext] = clock
        popNext = (popNext + 1) % popText.size
    }

    val ghost = PathBuffer()
    var ghostVisible = false

    private fun px(dp: Float) = dp * density.density

    private fun label(text: String, style: TextStyle = labelStyle): TextLayoutResult =
        labels.getOrPut(text) { measurer.measure(text, style) }

    fun draw(
        ds: DrawScope,
        e: GameEngine,
        t: FieldTransform,
        alpha: Float,
        clock: Float,
        opts: RenderOptions,
    ) = with(ds) {
        val pulse = if (opts.reduceFlashing) 1f else (0.55f + 0.45f * sin(clock * 2f * PI.toFloat() * 2.5f))
        val blinkOn = opts.reduceFlashing || ((clock * 3f).toInt() % 2 == 0)
        val night = e.stage.night

        drawRect(if (night) Tc.NavyDeep else Tc.Navy)
        drawBackdrop(e, t)
        drawRadar(e, t, clock)
        clipRect {
            drawNoFly(e, t)
            for (r in e.airport.runways.indices) drawRunway(e, r, t, night)
            drawHelipads(e, t)
            drawExits(e, t)
            if (e.drawingSlot >= 0) drawApproachGuides(e, t)
            drawAssignedPaths(e, t)
            if (ghostVisible) drawGhost(t, clock)
            if (e.drawingSlot >= 0) drawCurrentPath(e, t)
            drawConflictLinks(e, t, alpha, pulse)
            // Ground traffic first, airborne on top.
            for (a in e.aircraft) if (a.active && !a.airborne) drawAircraft(e, a, t, alpha, pulse, blinkOn)
            for (a in e.aircraft) if (a.active && a.airborne) drawAircraft(e, a, t, alpha, pulse, blinkOn)
            drawFog(e, t)
            drawIncoming(e, t, pulse)
            drawPopups(t, clock)
        }
    }

    // --- Backdrop & radar --------------------------------------------------------------

    private class BackdropCache(val kind: Backdrop, val pts: FloatArray)

    private fun DrawScope.drawBackdrop(e: GameEngine, t: FieldTransform) {
        val kind = e.airport.backdrop
        val cache = backdrop?.takeIf { it.kind == kind } ?: run {
            val rng = Rng(kind.ordinal * 7919L + 13)
            val pts = FloatArray(120) { rng.nextDouble().toFloat() }
            BackdropCache(kind, pts).also { backdrop = it }
        }
        val w = Balance.FIELD_W.toFloat()
        val h = Balance.FIELD_H.toFloat()
        // Scenery coordinates span the base field; stretch them over the extended sky.
        val kx = size.width / w
        val ky = size.height / h
        val ox = 0f
        val oy = 0f
        when (kind) {
            Backdrop.MADINAH -> {
                // Warm city lights to the east and a few palm groves.
                for (i in 0 until 40) {
                    val x = 640f + cache.pts[i] * 340f
                    val y = 120f + cache.pts[i + 40] * 520f
                    drawCircle(Tc.Gold.copy(alpha = 0.10f + 0.12f * cache.pts[i + 80]), px(1.6f), Offset(ox + x * kx, oy + y * ky))
                }
                for (g in 0 until 3) {
                    val gx = (if (g == 1) 150f else 120f + g * 20f) + cache.pts[g] * 60f
                    val gy = (if (g == 0) 1500f else if (g == 1) 1580f else 1420f) + cache.pts[g + 3] * 40f
                    for (k in 0 until 4) drawPalm(ox + (gx + k * 34f) * kx, oy + (gy + (k % 2) * 26f) * ky, 22f * t.scale)
                }
                // Faint dune lines.
                for (k in 0 until 3) {
                    work.reset()
                    val by = h * (0.12f + k * 0.04f)
                    work.moveTo(ox, oy + by * ky)
                    var x = 0f
                    while (x <= w) {
                        work.lineTo(ox + x * kx, oy + (by + 18f * sin(x / 90f + k)) * ky)
                        x += 40f
                    }
                    drawPath(work, Tc.Gold.copy(alpha = 0.05f), style = Stroke(px(1.2f)))
                }
            }
            Backdrop.TAIF -> {
                // Mountain ridges along both sides of the valley.
                for (side in 0..1) {
                    work.reset()
                    val x0 = if (side == 0) 0f else w
                    work.moveTo(ox + x0 * kx, oy)
                    var y = 0f
                    var k = side * 7
                    while (y <= h) {
                        val depth = 60f + cache.pts[k % 120] * 120f
                        val x = if (side == 0) depth else w - depth
                        work.lineTo(ox + x * kx, oy + y * ky)
                        y += 70f
                        k++
                    }
                    work.lineTo(ox + x0 * kx, oy + h * ky)
                    work.close()
                    drawPath(work, Color(0xFF3A2E26).copy(alpha = 0.45f))
                    drawPath(work, Color(0xFF8A6A4E).copy(alpha = 0.25f), style = Stroke(px(1f)))
                }
            }
            Backdrop.ABHA -> {
                // Green terraces climbing the highlands and juniper dots.
                for (k in 0 until 9) {
                    work.reset()
                    val by = 120f + k * 190f
                    work.moveTo(ox, oy + by * ky)
                    var x = 0f
                    while (x <= w) {
                        work.lineTo(ox + x * kx, oy + (by + 22f * sin(x / 120f + k * 1.7f)) * ky)
                        x += 40f
                    }
                    drawPath(work, Tc.Green.copy(alpha = 0.06f), style = Stroke(px(1.3f)))
                }
                for (i in 0 until 50) {
                    val x = cache.pts[i] * w
                    val y = cache.pts[i + 50] * h
                    drawCircle(Color(0xFF1F5B44).copy(alpha = 0.35f), px(2.2f), Offset(ox + x * kx, oy + y * ky))
                }
            }
            Backdrop.JEDDAH -> {
                drawSea(t, cache, left = true)
                for (i in 0 until 40) {
                    val x = 760f + cache.pts[i] * 220f
                    val y = 200f + cache.pts[i + 40] * 1300f
                    drawCircle(Tc.Gold.copy(alpha = 0.10f + 0.12f * cache.pts[i + 80]), px(1.5f), Offset(ox + x * kx, oy + y * ky))
                }
            }
            Backdrop.DAMMAM -> {
                drawSea(t, cache, left = false)
                // Industrial lights and flare stacks to the south-west.
                for (i in 0 until 30) {
                    val x = 40f + cache.pts[i] * 300f
                    val y = 1400f + cache.pts[i + 30] * 320f
                    drawCircle(Tc.Amber.copy(alpha = 0.12f + 0.15f * cache.pts[i + 60]), px(1.6f), Offset(ox + x * kx, oy + y * ky))
                }
            }
            Backdrop.RIYADH -> {
                // City grid and lights.
                val gx0 = 620f
                val gy0 = 1150f
                var gx = gx0
                while (gx < w) {
                    drawLine(Tc.Gold.copy(alpha = 0.05f), Offset(ox + gx * kx, oy + gy0 * ky), Offset(ox + gx * kx, oy + h * ky), px(1f))
                    gx += 60f
                }
                var gy = gy0
                while (gy < h) {
                    drawLine(Tc.Gold.copy(alpha = 0.05f), Offset(ox + gx0 * kx, oy + gy * ky), Offset(ox + w * kx, oy + gy * ky), px(1f))
                    gy += 60f
                }
                for (i in 0 until 60) {
                    val x = gx0 + cache.pts[i] * (w - gx0)
                    val y = gy0 + cache.pts[i + 60] * (h - gy0)
                    drawCircle(Tc.Gold.copy(alpha = 0.10f + 0.15f * cache.pts[(i + 13) % 120]), px(1.5f), Offset(ox + x * kx, oy + y * ky))
                }
                for (i in 0 until 20) {
                    val x = 60f + cache.pts[i + 20] * 260f
                    val y = 60f + cache.pts[i + 70] * 260f
                    drawCircle(Tc.Gold.copy(alpha = 0.12f), px(1.4f), Offset(ox + x * kx, oy + y * ky))
                }
            }
        }
    }

    /** Sea along one side with a wavy coastline and wave dashes. */
    private fun DrawScope.drawSea(t: FieldTransform, cache: BackdropCache, left: Boolean) {
        val w = Balance.FIELD_W.toFloat()
        val h = Balance.FIELD_H.toFloat()
        // Scenery coordinates span the base field; stretch them over the extended sky.
        val kx = size.width / w
        val ky = size.height / h
        val ox = 0f
        val oy = 0f
        work.reset()
        val edge = if (left) 0f else w
        work.moveTo(ox + edge * kx, oy)
        var y = 0f
        while (y <= h) {
            val c = 105f + 25f * sin(y / 160f) + 12f * sin(y / 47f)
            val x = if (left) c else w - c
            work.lineTo(ox + x * kx, oy + y * ky)
            y += 40f
        }
        work.lineTo(ox + edge * kx, oy + h * ky)
        work.close()
        drawPath(work, Color(0xFF0E3A5C).copy(alpha = 0.55f))
        drawPath(work, Tc.Teal.copy(alpha = 0.22f), style = Stroke(px(1.2f)))
        for (i in 0 until 26) {
            val wy = cache.pts[i] * h
            val wx = 15f + cache.pts[i + 26] * 60f
            val x = if (left) wx else w - wx - 20f
            drawLine(Tc.Teal.copy(alpha = 0.16f), Offset(ox + x * kx, oy + wy * ky), Offset(ox + (x + 20f) * kx, oy + wy * ky), px(1.2f), StrokeCap.Round)
        }
    }

    private fun DrawScope.drawPalm(x: Float, y: Float, s: Float) {
        val c = Color(0xFF1E5A4A).copy(alpha = 0.55f)
        drawLine(c, Offset(x, y), Offset(x + s * 0.1f, y - s), strokeWidth = px(1.6f))
        for (k in 0 until 5) {
            val ang = (-150f + k * 30f) * (PI.toFloat() / 180f)
            val ex = x + s * 0.1f + kotlin.math.cos(ang) * s * 0.65f
            val ey = y - s + sin(ang) * s * 0.35f + s * 0.15f
            drawLine(c, Offset(x + s * 0.1f, y - s), Offset(ex, ey), strokeWidth = px(1.4f), cap = StrokeCap.Round)
        }
    }

    private fun DrawScope.drawRadar(e: GameEngine, t: FieldTransform, clock: Float) {
        val c = Offset(t.sx(e.airport.centerX), t.sy(e.airport.centerY))
        var r = 200f
        while (r < 2000f) {
            drawCircle(Tc.Teal.copy(alpha = 0.09f), r * t.scale, c, style = Stroke(px(1f)))
            r += 200f
        }
        drawLine(Tc.Teal.copy(alpha = 0.06f), Offset(0f, c.y), Offset(size.width, c.y), px(1f))
        drawLine(Tc.Teal.copy(alpha = 0.06f), Offset(c.x, 0f), Offset(c.x, size.height), px(1f))
        val angle = (clock * 60f) % 360f
        drawSweep(c, 2200f * t.scale, angle, 0.14f)
    }

    private fun DrawScope.drawNoFly(e: GameEngine, t: FieldTransform) {
        for (z in e.airport.noFly) {
            val c = Offset(t.sx(z.x), t.sy(z.y))
            val r = z.r.toFloat() * t.scale
            drawCircle(Tc.Red.copy(alpha = 0.07f), r, c)
            drawCircle(Tc.Red.copy(alpha = 0.45f), r, c, style = Stroke(px(1.5f), pathEffect = dashFine))
            // Mountain peaks inside the zone.
            work.reset()
            work.moveTo(c.x - r * 0.7f, c.y + r * 0.35f)
            work.lineTo(c.x - r * 0.25f, c.y - r * 0.45f)
            work.lineTo(c.x + r * 0.05f, c.y + r * 0.05f)
            work.lineTo(c.x + r * 0.32f, c.y - r * 0.3f)
            work.lineTo(c.x + r * 0.7f, c.y + r * 0.35f)
            work.close()
            drawPath(work, Color(0xFF5B4636).copy(alpha = 0.7f))
            drawPath(work, Tc.Red.copy(alpha = 0.35f), style = Stroke(px(1f)))
        }
    }

    // --- Runways -----------------------------------------------------------------------

    private fun DrawScope.drawRunway(e: GameEngine, r: Int, t: FieldTransform, night: Boolean) {
        val rw = e.airport.runways[r]
        val cx = t.sx(rw.cx)
        val cy = t.sy(rw.cy)
        val len = rw.length.toFloat() * t.scale
        val wid = rw.width.toFloat() * t.scale
        val closed = e.closed[r]
        val occupied = e.runwayOccupied[r] > 0
        withTransform({
            translate(cx, cy)
            rotate(rw.headingA.toFloat(), Offset.Zero)
        }) {
            drawRect(Tc.Asphalt, Offset(-wid / 2, -len / 2), Size(wid, len))
            drawRect(Color.White.copy(alpha = 0.22f), Offset(-wid / 2, -len / 2), Size(wid, len), style = Stroke(px(1f)))
            // Centre-line dashes.
            var y = -len / 2 + wid * 1.6f
            val dashLen = 22f * t.scale
            while (y < len / 2 - wid * 1.6f) {
                drawRect(Color.White.copy(alpha = 0.45f), Offset(-px(0.8f), y), Size(px(1.6f), dashLen))
                y += dashLen * 2f
            }
            // Threshold "piano keys" at both ends.
            for (end in 0..1) {
                val ty = if (end == 0) len / 2 - wid * 0.9f else -len / 2 + wid * 0.2f
                var x = -wid / 2 + wid * 0.12f
                while (x < wid / 2 - wid * 0.1f) {
                    drawRect(Color.White.copy(alpha = 0.6f), Offset(x, ty), Size(wid * 0.07f, wid * 0.7f))
                    x += wid * 0.14f
                }
            }
            if (night) {
                var ly = -len / 2
                while (ly <= len / 2) {
                    drawCircle(Color(0xFFFFE8B0).copy(alpha = 0.8f), px(1.4f), Offset(-wid / 2 - px(2f), ly))
                    drawCircle(Color(0xFFFFE8B0).copy(alpha = 0.8f), px(1.4f), Offset(wid / 2 + px(2f), ly))
                    ly += 40f * t.scale
                }
                for (k in -2..2) {
                    drawCircle(Tc.Green.copy(alpha = 0.9f), px(1.6f), Offset(k * wid / 5f, len / 2))
                    drawCircle(Tc.Green.copy(alpha = 0.9f), px(1.6f), Offset(k * wid / 5f, -len / 2))
                }
            }
            if (occupied && !closed) {
                drawRect(Tc.Amber.copy(alpha = 0.16f), Offset(-wid / 2, -len / 2), Size(wid, len))
            }
            if (closed) {
                drawRect(Tc.Red.copy(alpha = 0.22f), Offset(-wid / 2, -len / 2), Size(wid, len))
                var xy = -len / 2 + wid
                while (xy < len / 2) {
                    drawLine(Tc.Red, Offset(-wid / 2, xy - wid / 2), Offset(wid / 2, xy + wid / 2), px(2f))
                    drawLine(Tc.Red, Offset(wid / 2, xy - wid / 2), Offset(-wid / 2, xy + wid / 2), px(2f))
                    xy += len / 4
                }
            }
        }
        // Runway end numbers, upright, just before each threshold; green when into the wind.
        for (end in 0..1) {
            val h = rw.heading(end)
            val into = e.wind.headwind(h) >= -0.5
            val nx = t.sx(rw.thresholdX(end) - Geo.dirX(h) * 34)
            val ny = t.sy(rw.thresholdY(end) - Geo.dirY(h) * 34)
            val l = label(rw.name(end), runwayStyle)
            val tl = Offset(nx - l.size.width / 2f, ny - l.size.height / 2f)
            drawRoundRect(
                Tc.NavyDeep.copy(alpha = 0.75f), tl - Offset(px(4f), px(2f)),
                Size(l.size.width + px(8f), l.size.height + px(4f)), CornerRadius(px(4f)),
            )
            drawText(l, color = if (closed) Tc.Red else if (into) Tc.Green else Tc.Muted, topLeft = tl)
            if (into && !closed) drawChevrons(rw, end, t)
        }
    }

    private fun DrawScope.drawChevrons(rw: RunwayDef, end: Int, t: FieldTransform) {
        val h = rw.heading(end)
        for (k in 1..3) {
            val d = 60.0 + k * 34.0
            val x = rw.thresholdX(end) - Geo.dirX(h) * d
            val y = rw.thresholdY(end) - Geo.dirY(h) * d
            withTransform({
                translate(t.sx(x), t.sy(y))
                rotate(h.toFloat(), Offset.Zero)
            }) {
                val s = 9f * t.scale + px(2f)
                drawLine(Tc.Green.copy(alpha = 0.22f), Offset(-s, s * 0.6f), Offset(0f, -s * 0.2f), px(2f), StrokeCap.Round)
                drawLine(Tc.Green.copy(alpha = 0.22f), Offset(s, s * 0.6f), Offset(0f, -s * 0.2f), px(2f), StrokeCap.Round)
            }
        }
    }

    private fun DrawScope.drawApproachGuides(e: GameEngine, t: FieldTransform) {
        val a = e.aircraft[e.drawingSlot]
        if (a.cls == AircraftClass.HELI || a.state != AcState.AIRBORNE || a.role != Role.ARRIVAL) return
        for (r in e.airport.runways.indices) {
            if (e.closed[r]) continue
            val rw = e.airport.runways[r]
            if (a.spec.needsLongRunway && !rw.long) continue
            for (end in 0..1) {
                val h = rw.heading(end)
                val tol = e.approachTolerance(a, r, end)
                val tx = rw.thresholdX(end)
                val ty = rw.thresholdY(end)
                val reach = 300.0
                val into = e.wind.tailwind(h) <= Balance.TAILWIND_LIMIT
                work.reset()
                work.moveTo(t.sx(tx), t.sy(ty))
                work.lineTo(t.sx(tx - Geo.dirX(h - tol) * reach), t.sy(ty - Geo.dirY(h - tol) * reach))
                work.lineTo(t.sx(tx - Geo.dirX(h + tol) * reach), t.sy(ty - Geo.dirY(h + tol) * reach))
                work.close()
                drawPath(work, (if (into) Tc.Green else Tc.Amber).copy(alpha = if (into) 0.10f else 0.06f))
            }
        }
    }

    private fun DrawScope.drawHelipads(e: GameEngine, t: FieldTransform) {
        for ((i, p) in e.airport.helipads.withIndex()) {
            val c = Offset(t.sx(p.x), t.sy(p.y))
            val r = 30f * t.scale
            drawCircle(Tc.Asphalt, r, c)
            drawCircle(if (e.padOccupied[i] > 0) Tc.Amber else Color.White.copy(alpha = 0.6f), r, c, style = Stroke(px(1.5f)))
            val l = label("H", bigStyle)
            drawText(l, color = Color.White.copy(alpha = 0.85f), topLeft = c - Offset(l.size.width / 2f, l.size.height / 2f))
        }
    }

    private fun DrawScope.drawExits(e: GameEngine, t: FieldTransform) {
        for (ex in e.exits) {
            val c = Offset(t.sx(ex.x), t.sy(ex.y))
            val out = Geo.headingOf(ex.x - e.airport.centerX, ex.y - e.airport.centerY).toFloat()
            withTransform({
                translate(c.x, c.y)
                rotate(out, Offset.Zero)
            }) {
                val s = 16f * t.scale + px(4f)
                work.reset()
                work.moveTo(0f, -s)
                work.lineTo(s * 0.8f, s * 0.3f)
                work.lineTo(0f, -s * 0.15f)
                work.lineTo(-s * 0.8f, s * 0.3f)
                work.close()
                drawPath(work, Tc.Gold.copy(alpha = 0.75f))
            }
            val l = label(ex.label, bigStyle)
            val toward = Offset(
                (e.airport.centerX - ex.x).toFloat(), (e.airport.centerY - ex.y).toFloat(),
            ).let { it / max(1f, it.getDistance()) }
            val lc = c + toward * px(24f)
            drawText(l, color = Tc.Gold, topLeft = lc - Offset(l.size.width / 2f, l.size.height / 2f))
        }
    }

    // --- Paths -------------------------------------------------------------------------

    private fun buildPath(p: PathBuffer, from: Int, t: FieldTransform, startX: Float, startY: Float, out: Path): Boolean {
        out.reset()
        if (p.count - from < 1) return false
        out.moveTo(startX, startY)
        for (i in from until p.count) out.lineTo(t.sx(p.xs[i]), t.sy(p.ys[i]))
        return true
    }

    private fun DrawScope.drawAssignedPaths(e: GameEngine, t: FieldTransform) {
        for (a in e.aircraft) {
            if (!a.active || a.pathKind == PathKind.NONE || a.path.count == 0) continue
            if (a.slot == e.drawingSlot) continue
            val from = if (a.state == AcState.AIRBORNE) a.pathK else 0
            val sx = t.sx(a.x)
            val sy = t.sy(a.y)
            if (!buildPath(a.path, from, t, sx, sy, work)) continue
            val c = when (a.pathKind) {
                PathKind.LAND_RUNWAY, PathKind.LAND_PAD -> Tc.Green
                PathKind.DEPART -> Tc.Gold
                else -> Tc.Teal
            }
            val fade = 1f - a.fade.toFloat()
            drawPath(work, c.copy(alpha = 0.16f * fade), style = Stroke(px(7f), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(work, c.copy(alpha = 0.85f * fade), style = Stroke(px(2.2f), cap = StrokeCap.Round, join = StrokeJoin.Round))
            // End marker.
            val ex = t.sx(a.path.lastX)
            val ey = t.sy(a.path.lastY)
            drawCircle(c.copy(alpha = 0.9f * fade), px(3.5f), Offset(ex, ey))
        }
    }

    private fun DrawScope.drawCurrentPath(e: GameEngine, t: FieldTransform) {
        val p = e.drawPath
        if (p.count < 2) return
        glow.reset()
        glow.moveTo(t.sx(p.xs[0]), t.sy(p.ys[0]))
        for (i in 1 until p.count) glow.lineTo(t.sx(p.xs[i]), t.sy(p.ys[i]))
        val v = e.verdict
        val c = when (v.status) {
            Verdict.INVALID -> Tc.Red
            Verdict.MARGINAL -> Tc.Amber
            Verdict.VALID -> if (v.kind == PathKind.VECTOR) Tc.Text else Tc.Green
        }
        drawPath(glow, c.copy(alpha = 0.22f), style = Stroke(px(10f), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(glow, c, style = Stroke(px(3f), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(c, px(6f), Offset(t.sx(p.lastX), t.sy(p.lastY)))
        drawCircle(Tc.NavyDeep, px(2.5f), Offset(t.sx(p.lastX), t.sy(p.lastY)))
    }

    private fun DrawScope.drawGhost(t: FieldTransform, clock: Float) {
        val p = ghost
        if (p.count < 2) return
        if (!buildPath(p, 1, t, t.sx(p.xs[0]), t.sy(p.ys[0]), work)) return
        drawPath(work, Color.White.copy(alpha = 0.45f), style = Stroke(px(2.5f), pathEffect = dash, cap = StrokeCap.Round))
        val f = (clock / 3f) % 1f
        val i = p.indexAtArc(p.length * f)
        val c = Offset(t.sx(p.xs[i]), t.sy(p.ys[i]))
        drawCircle(Color.White.copy(alpha = 0.25f), px(18f), c)
        drawCircle(Color.White.copy(alpha = 0.8f), px(7f), c)
    }

    private fun DrawScope.drawConflictLinks(e: GameEngine, t: FieldTransform, alpha: Float, pulse: Float) {
        val ac = e.aircraft
        for (i in ac.indices) {
            val a = ac[i]
            if (!a.active || !a.airborne) continue
            for (j in i + 1 until ac.size) {
                val b = ac[j]
                if (!b.active || !b.airborne || !e.pairInCaution(i, j)) continue
                val violation = a.sepLevel == 2 && b.sepLevel == 2 &&
                    Geo.dist(a.x, a.y, b.x, b.y) < Balance.separation(a.spec, b.spec)
                val c = if (violation) Tc.Red else Tc.Amber
                drawLine(
                    c.copy(alpha = 0.85f * pulse),
                    Offset(lerpX(a, alpha, t), lerpY(a, alpha, t)),
                    Offset(lerpX(b, alpha, t), lerpY(b, alpha, t)),
                    px(2f), pathEffect = dash,
                )
            }
        }
    }

    private fun lerpX(a: Aircraft, f: Float, t: FieldTransform) = t.sx(a.px + (a.x - a.px) * f)
    private fun lerpY(a: Aircraft, f: Float, t: FieldTransform) = t.sy(a.py + (a.y - a.py) * f)

    // --- Aircraft ----------------------------------------------------------------------

    private fun DrawScope.drawAircraft(e: GameEngine, a: Aircraft, t: FieldTransform, f: Float, pulse: Float, blinkOn: Boolean) {
        val x = lerpX(a, f, t)
        val y = lerpY(a, f, t)
        val heading = (a.ph + Geo.angleDiff(a.ph, a.heading) * f).toFloat()
        val fade = (1f - a.fade.toFloat()).coerceIn(0f, 1f)
        val ground = !a.airborne
        val vis = a.spec.radius.toFloat() * 1.25f * t.scale * (if (ground) 0.82f else 1f)
        val c = Offset(x, y)
        val selected = a.slot == e.drawingSlot
        val fogged = a.airborne && e.visibility < Double.MAX_VALUE &&
            Geo.dist(a.x, a.y, e.airport.centerX, e.airport.centerY) > e.visibility
        val bodyAlpha = fade * if (fogged) 0.45f else 1f

        // Warning halos.
        if (a.state != AcState.DIVERTING && a.state != AcState.FINISHED) {
            val ringR = vis + px(9f)
            when {
                a.sepLevel == 2 -> {
                    drawCircle(Tc.Red.copy(alpha = 0.25f * pulse), ringR + px(6f), c)
                    drawCircle(Tc.Red.copy(alpha = pulse), ringR + px(4f), c, style = Stroke(px(2.5f)))
                }
                a.sepLevel == 1 -> drawCircle(Tc.Amber.copy(alpha = pulse), ringR + px(4f), c, style = Stroke(px(2f)))
            }
            if (a.runwayWarn) {
                drawCircle(Tc.Red.copy(alpha = pulse), ringR + px(9f), c, style = Stroke(px(2f), pathEffect = dashFine))
            }
            if (selected) drawCircle(Tc.Gold, ringR + px(2f), c, style = Stroke(px(2.5f)))
        }

        // Fuel / patience ring.
        if (a.state == AcState.AIRBORNE || a.state == AcState.HOLDING || a.state == AcState.LINEUP) {
            val rr = vis + px(5f)
            val frac = a.fuelFraction.toFloat()
            val fc = when {
                a.fuel <= 0 -> Tc.Red
                frac <= Balance.FUEL_WARNING -> Tc.Red
                frac <= Balance.FUEL_CAUTION -> Tc.Amber
                a.role == Role.DEPARTURE && !a.airborne -> Tc.Gold
                else -> Tc.Teal
            }
            val tl = Offset(x - rr, y - rr)
            val sz = Size(rr * 2, rr * 2)
            drawArc(Tc.Line.copy(alpha = 0.7f * fade), 0f, 360f, false, tl, sz, style = Stroke(px(2.5f)))
            if (a.fuel <= 0) {
                if (blinkOn) drawArc(Tc.Red.copy(alpha = fade), 0f, 360f, false, tl, sz, style = Stroke(px(3.5f)))
            } else {
                drawArc(fc.copy(alpha = fade), -90f, 360f * frac, false, tl, sz, style = Stroke(px(3f), cap = StrokeCap.Round))
            }
        }

        // Body.
        val shape = shapes.getValue(a.cls)
        withTransform({
            translate(x, y)
            rotate(heading, Offset.Zero)
            scale(vis, vis, Offset.Zero)
        }) {
            drawPath(shape, Tc.NavyDeep.copy(alpha = 0.9f * bodyAlpha), style = Stroke(width = px(3f) / vis))
            drawPath(shape, (if (a.emergency) Color(0xFFFFE3E3) else Tc.Aircraft).copy(alpha = bodyAlpha))
            if (a.cls == AircraftClass.HELI) {
                drawCircle(Tc.Aircraft.copy(alpha = 0.35f * bodyAlpha), 1.05f, Offset(0f, -0.15f), style = Stroke(px(1.2f) / vis))
            }
        }
        if (a.cls == AircraftClass.HELI && a.state != AcState.FINISHED) {
            val rot = (a.id * 37f + e.time.toFloat() * 900f) % 180f
            rotate(rot, c) {
                drawLine(Tc.Aircraft.copy(alpha = 0.7f * bodyAlpha), Offset(x - vis, y), Offset(x + vis, y), px(1.6f))
                drawLine(Tc.Aircraft.copy(alpha = 0.7f * bodyAlpha), Offset(x, y - vis), Offset(x, y + vis), px(1.6f))
            }
        }

        // Emergency badge: a cross in a circle (shape, not just colour).
        if (a.emergency && a.state != AcState.FINISHED && a.state != AcState.DIVERTING) {
            val bc = Offset(x - vis - px(4f), y - vis - px(4f))
            val col = if (blinkOn) Tc.Red else Color.White
            drawCircle(col.copy(alpha = fade), px(7f), bc)
            val arm = px(4f)
            val ink = if (blinkOn) Color.White else Tc.Red
            drawLine(ink, bc - Offset(arm, 0f), bc + Offset(arm, 0f), px(2.2f))
            drawLine(ink, bc - Offset(0f, arm), bc + Offset(0f, arm), px(2.2f))
        }

        // Label.
        if (a.state == AcState.FINISHED || (fogged && !selected)) return
        val text = if (a.role == Role.DEPARTURE && a.exitIndex >= 0) {
            exitLabel(a.callsign, e.airport.exits[a.exitIndex].label)
        } else {
            a.callsign
        }
        val l = label(text)
        // Keep callsigns readable at the screen edges: flip to the left side when there is no room.
        val right = x + vis + px(6f)
        val lx = if (right + l.size.width + px(4f) > size.width) x - vis - px(6f) - l.size.width else right
        val ly = max(px(2f), y - vis - px(2f) - l.size.height / 2f)
        drawRoundRect(
            Tc.NavyDeep.copy(alpha = 0.72f * fade), Offset(lx - px(3f), ly - px(1f)),
            Size(l.size.width + px(6f), l.size.height + px(2f)), CornerRadius(px(4f)),
        )
        val lc = when {
            a.state == AcState.DIVERTING -> Tc.Red
            a.goAroundTimer > 0 -> Tc.Amber
            a.emergency -> Color(0xFFFFB3B3)
            a.role == Role.DEPARTURE -> Tc.Gold
            else -> Tc.Text
        }
        drawText(l, color = lc.copy(alpha = fade), topLeft = Offset(lx, ly))
    }

    private val exitLabels = HashMap<String, String>()
    private fun exitLabel(callsign: String, exit: String): String = exitLabels.getOrPut(callsign) { "$callsign →$exit" }

    /** Arrow on the edge where the next arrival enters, with a silhouette showing its size. */
    private fun DrawScope.drawIncoming(e: GameEngine, t: FieldTransform, pulse: Float) {
        val cls = e.incomingClass ?: return
        val x = e.incomingX.coerceIn(e.minX + 34.0, e.maxX - 34.0)
        val y = e.incomingY.coerceIn(e.minY + 34.0, e.maxY - 34.0)
        val c = Offset(t.sx(x), t.sy(y))
        val h = Geo.headingOf(e.airport.centerX - x, e.airport.centerY - y).toFloat()
        val r = Balance.spec(cls).radius.toFloat() * t.scale
        drawCircle(Tc.Teal.copy(alpha = 0.16f * pulse), r + px(9f), c)
        withTransform({
            translate(c.x, c.y)
            rotate(h, Offset.Zero)
        }) {
            val s = px(6f)
            val tip = -(r + px(13f))
            for (k in 0..1) {
                val y0 = tip - k * s
                drawLine(Tc.Teal.copy(alpha = pulse), Offset(-s, y0 + s * 0.8f), Offset(0f, y0), px(2.2f), StrokeCap.Round)
                drawLine(Tc.Teal.copy(alpha = pulse), Offset(s, y0 + s * 0.8f), Offset(0f, y0), px(2.2f), StrokeCap.Round)
            }
            scale(r, r, Offset.Zero) { drawPath(shapes.getValue(cls), Tc.Teal.copy(alpha = 0.55f + 0.35f * pulse)) }
        }
    }

    private fun DrawScope.drawPopups(t: FieldTransform, clock: Float) {
        for (i in popText.indices) {
            val text = popText[i] ?: continue
            val f = (clock - popAt[i]) / 1.8f
            if (f >= 1f || f < 0f) {
                popText[i] = null
                continue
            }
            val c = Offset(t.sx(popX[i]), t.sy(popY[i]))
            drawCircle(Tc.Green.copy(alpha = 0.55f * (1f - f)), px(10f + 46f * f), c, style = Stroke(px(2.5f)))
            val l = label(text, popStyle)
            drawText(l, color = Tc.Gold.copy(alpha = min(1f, 2f * (1f - f))), topLeft = Offset(c.x - l.size.width / 2f, c.y - px(26f + 34f * f)))
        }
    }

    private fun DrawScope.drawFog(e: GameEngine, t: FieldTransform) {
        if (e.visibility >= Double.MAX_VALUE) return
        val c = Offset(t.sx(e.airport.centerX), t.sy(e.airport.centerY))
        val r = e.visibility.toFloat() * t.scale
        if (fogBrush == null || kotlin.math.abs(fogKey - r) > 0.5f || fogCenter != c) {
            fogKey = r
            fogCenter = c
            fogBrush = Brush.radialGradient(
                0f to Color.Transparent, 0.8f to Color.Transparent, 0.9f to Color(0xFF3B4866).copy(alpha = 0.45f),
                1f to Color(0xFF2B3654).copy(alpha = 0.82f),
                center = c, radius = r * 1.25f,
            )
        }
        drawRect(fogBrush!!)
    }

    companion object {
        /** Unit-size silhouettes, nose pointing up (-y), span about +/-1. */
        fun jetShape() = Path().apply {
            moveTo(0f, -1f)
            cubicTo(0.12f, -0.95f, 0.14f, -0.8f, 0.14f, -0.6f)
            lineTo(0.14f, 0.55f); lineTo(0.09f, 0.95f); lineTo(-0.09f, 0.95f); lineTo(-0.14f, 0.55f); lineTo(-0.14f, -0.6f)
            cubicTo(-0.14f, -0.8f, -0.12f, -0.95f, 0f, -1f)
            close()
            moveTo(0.1f, -0.22f); lineTo(1f, 0.22f); lineTo(1f, 0.36f); lineTo(0.1f, 0.12f); close()
            moveTo(-0.1f, -0.22f); lineTo(-1f, 0.22f); lineTo(-1f, 0.36f); lineTo(-0.1f, 0.12f); close()
            moveTo(0.08f, 0.62f); lineTo(0.42f, 0.86f); lineTo(0.42f, 0.97f); lineTo(0.08f, 0.9f); close()
            moveTo(-0.08f, 0.62f); lineTo(-0.42f, 0.86f); lineTo(-0.42f, 0.97f); lineTo(-0.08f, 0.9f); close()
        }

        fun lightShape() = Path().apply {
            moveTo(0f, -0.88f)
            cubicTo(0.12f, -0.86f, 0.13f, -0.7f, 0.13f, -0.55f)
            lineTo(0.08f, 0.85f); lineTo(-0.08f, 0.85f); lineTo(-0.13f, -0.55f)
            cubicTo(-0.13f, -0.7f, -0.12f, -0.86f, 0f, -0.88f)
            close()
            addRect(androidx.compose.ui.geometry.Rect(-1f, -0.38f, 1f, -0.14f))
            addRect(androidx.compose.ui.geometry.Rect(-0.4f, 0.66f, 0.4f, 0.8f))
            addRect(androidx.compose.ui.geometry.Rect(-0.34f, -0.98f, 0.34f, -0.92f))
        }

        /** Large twin-engine wide-body. */
        fun heavyShape() = Path().apply {
            fuselage(0.16f)
            wings(0.13f, -0.3f, 0.32f, 0.1f)
            engine(0.38f, -0.2f, 0.15f, 0.34f)
            tail(0.46f)
        }

        /** Very large four-engine jumbo with a broad double-deck body. */
        fun superShape() = Path().apply {
            fuselage(0.205f)
            wings(0.17f, -0.38f, 0.3f, 0.16f)
            engine(0.36f, -0.3f, 0.12f, 0.3f)
            engine(0.66f, -0.1f, 0.12f, 0.28f)
            tail(0.54f)
        }

        /** Small twin turboprop: straight high wing, two propellers, T-tail. */
        fun regionalShape() = Path().apply {
            fuselage(0.12f)
            addRect(androidx.compose.ui.geometry.Rect(-1f, -0.28f, 1f, -0.08f))
            for (side in intArrayOf(-1, 1)) {
                val c = side * 0.4f
                addOval(androidx.compose.ui.geometry.Rect(c - 0.075f, -0.5f, c + 0.075f, 0.1f))
                addRect(androidx.compose.ui.geometry.Rect(c - 0.22f, -0.55f, c + 0.22f, -0.495f))
            }
            addRect(androidx.compose.ui.geometry.Rect(-0.4f, 0.78f, 0.4f, 0.93f))
        }

        private fun Path.fuselage(w: Float) {
            moveTo(0f, -1f)
            cubicTo(w * 0.9f, -0.96f, w, -0.8f, w, -0.62f)
            lineTo(w, 0.55f); lineTo(w * 0.5f, 0.98f); lineTo(-w * 0.5f, 0.98f); lineTo(-w, 0.55f); lineTo(-w, -0.62f)
            cubicTo(-w, -0.8f, -w * 0.9f, -0.96f, 0f, -1f)
            close()
        }

        private fun Path.wings(root: Float, front: Float, tip: Float, back: Float) {
            for (s in intArrayOf(-1, 1)) {
                moveTo(s * root, front); lineTo(s * 1f, tip); lineTo(s * 1f, tip + 0.1f); lineTo(s * 0.45f, back + 0.08f); lineTo(s * root, back); close()
            }
        }

        private fun Path.engine(x: Float, y: Float, w: Float, len: Float) {
            for (s in intArrayOf(-1, 1)) addOval(androidx.compose.ui.geometry.Rect(s * x - w / 2, y - 0.02f, s * x + w / 2, y + len))
        }

        private fun Path.tail(span: Float) {
            for (s in intArrayOf(-1, 1)) {
                moveTo(s * 0.08f, 0.62f); lineTo(s * span, 0.88f); lineTo(s * span, 0.98f); lineTo(s * 0.08f, 0.9f); close()
            }
        }

        fun heliShape() = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(-0.34f, -0.62f, 0.34f, 0.28f))
            addRect(androidx.compose.ui.geometry.Rect(-0.07f, 0.2f, 0.07f, 1f))
            addRect(androidx.compose.ui.geometry.Rect(-0.26f, 0.86f, 0.26f, 0.98f))
        }
    }
}
