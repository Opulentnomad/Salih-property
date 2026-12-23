package qafila.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import qafila.content.Content
import qafila.core.Lang
import qafila.core.Rng
import qafila.gen.Geography
import qafila.model.Biome
import qafila.model.NodeKind
import qafila.state.GameState
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

fun biomeColor(b: Biome?): Color = when (b) {
    null -> Pal.sea
    Biome.SAND -> Color(0xFFD6A465)
    Biome.GRAVEL -> Color(0xFFB59A74)
    Biome.MOUNTAIN -> Color(0xFF7D7A5E)
    Biome.COAST -> Color(0xFFDCC59A)
    Biome.WADI -> Color(0xFF8E9A5A)
    Biome.HARRAH -> Color(0xFF5A4F47)
    Biome.SABKHA -> Color(0xFFE2DBC8)
    Biome.STEPPE -> Color(0xFFA9AA6C)
}

/** Paints the terrain once into an image (map units → pixels at [scale]). */
fun paintTerrain(geo: Geography, w: Double, h: Double, px: Int, seed: Long): ImageBitmap {
    val pxH = (px * h / w).toInt()
    val img = ImageBitmap(px, pxH)
    val canvas = Canvas(img)
    val paint = Paint()
    val cell = 2
    val sx = w / px
    val r = Rng.seeded(seed)
    val shade = qafila.gen.ValueNoise(r.fork(9), 60.0, 2)
    var y = 0
    while (y < pxH) {
        var x = 0
        while (x < px) {
            val mx = (x + cell / 2) * sx
            val my = (y + cell / 2) * sx
            val b = geo.biomeAt(mx, my)
            var c = biomeColor(b)
            val n = shade.at(mx, my).toFloat()
            c = if (b == null) lerp(Pal.seaDeep, Pal.sea, (geo.inland(mx, my) / geo.seaEdge(mx, my)).toFloat().coerceIn(0f, 1f))
            else lerp(c, Color.Black, (0.5f - n) * 0.25f + 0.02f)
            paint.color = c
            canvas.drawRect(x.toFloat(), y.toFloat(), (x + cell).toFloat(), (y + cell).toFloat(), paint)
            x += cell
        }
        y += cell
    }
    // terrain glyphs
    val glyph = Paint().apply { style = PaintingStyle.Stroke; strokeWidth = 1.4f; isAntiAlias = true }
    val fill = Paint().apply { isAntiAlias = true }
    repeat(px * pxH / 260) {
        val x = r.range(0.0, px.toDouble()).toFloat()
        val yy = r.range(0.0, pxH.toDouble()).toFloat()
        val b = geo.biomeAt(x * sx, yy * sx)
        when (b) {
            Biome.SAND -> { glyph.color = Color(0x55804A1E); val p = Path().apply { moveTo(x - 7, yy); quadraticTo(x, yy - 5, x + 7, yy) }; canvas.drawPath(p, glyph) }
            Biome.MOUNTAIN -> { fill.color = Color(0x66403C2C); val p = Path().apply { moveTo(x - 6, yy + 4); lineTo(x, yy - 6); lineTo(x + 6, yy + 4); close() }; canvas.drawPath(p, fill); fill.color = Color(0x55FFFFFF); canvas.drawPath(Path().apply { moveTo(x - 1.5f, yy - 3.5f); lineTo(x, yy - 6); lineTo(x + 1.5f, yy - 3.5f); close() }, fill) }
            Biome.HARRAH -> { fill.color = Color(0x88241F1C); canvas.drawCircle(Offset(x, yy), 1.6f, fill) }
            Biome.SABKHA -> { glyph.color = Color(0x55FFFFFF); canvas.drawLine(Offset(x - 5, yy), Offset(x + 5, yy), glyph) }
            Biome.STEPPE -> { glyph.color = Color(0x665E6A2C); canvas.drawLine(Offset(x, yy), Offset(x - 2, yy - 4), glyph); canvas.drawLine(Offset(x, yy), Offset(x + 2, yy - 4), glyph) }
            Biome.WADI -> { fill.color = Color(0x77405A22); canvas.drawCircle(Offset(x, yy), 2.2f, fill) }
            null -> { glyph.color = Color(0x33FFFFFF); val p = Path().apply { moveTo(x - 5, yy); quadraticTo(x - 2.5f, yy - 2, x, yy); quadraticTo(x + 2.5f, yy + 2, x + 5, yy) }; canvas.drawPath(p, glyph) }
            else -> {}
        }
    }
    return img
}

class MapCamera {
    var zoom by mutableStateOf(1f)
    var pan by mutableStateOf(Offset.Zero)
}

@Composable
fun MapView(
    s: GameState,
    rev: Int,
    selected: Int?,
    highlightRoute: Int?,
    travelFrom: Pair<Double, Double>?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = LocalLang.current
    val fonts = LocalFonts.current
    val reduced = LocalReducedMotion.current
    val db = Content.db
    val geo = remember(s.map.geoSeed) { Geography(s.map.width, s.map.height, s.map.coast, s.map.geoSeed, s.map.seaBoost) }
    val terrain = remember(s.map.geoSeed) { paintTerrain(geo, s.map.width, s.map.height, 960, s.map.geoSeed) }
    val measurer = rememberTextMeasurer(80)
    val cam = remember { MapCamera() }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    // caravan marker animation
    val target = remember(rev) {
        val j = s.journey
        if (j != null) {
            val r = s.map.routes[j.route]
            val a = s.map.nodes[j.from]; val b = s.map.nodes[j.to]
            val f = (j.progress / r.length).coerceIn(0.0, 1.0)
            Offset((a.x + (b.x - a.x) * f).toFloat(), (a.y + (b.y - a.y) * f).toFloat())
        } else Offset(s.node.x.toFloat(), s.node.y.toFloat())
    }
    val anim = remember { Animatable(0f) }
    var from by remember { mutableStateOf(target) }
    var to by remember { mutableStateOf(target) }
    LaunchedEffect(target) {
        val start = travelFrom?.let { Offset(it.first.toFloat(), it.second.toFloat()) } ?: target
        from = start; to = target
        if (reduced || start == target) anim.snapTo(1f) else { anim.snapTo(0f); anim.animateTo(1f, tween(900)) }
    }
    val marker = from + (to - from) * anim.value

    fun fit(): Pair<Float, Offset> {
        val sw = canvasSize.width.toFloat(); val sh = canvasSize.height.toFloat()
        val base = min(sw / s.map.width.toFloat(), sh / s.map.height.toFloat())
        val z = base * cam.zoom
        val ox = (sw - s.map.width.toFloat() * z) / 2 + cam.pan.x
        val oy = (sh - s.map.height.toFloat() * z) / 2 + cam.pan.y
        return z to Offset(ox, oy)
    }

    Canvas(
        modifier.fillMaxSize()
            .pointerInput(s.map.geoSeed) {
                detectTransformGestures { _, panDelta, zoomDelta, _ ->
                    cam.zoom = (cam.zoom * zoomDelta).coerceIn(1f, 3.5f)
                    cam.pan += panDelta
                }
            }
            .pointerInput(s.map.geoSeed) {
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent()
                        if (e.type == PointerEventType.Scroll) {
                            val dy = e.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                            cam.zoom = (cam.zoom * (if (dy > 0) 0.9f else 1.1f)).coerceIn(1f, 3.5f)
                            e.changes.forEach { it.consume() }
                        }
                    }
                }
            }
            .pointerInput(rev) {
                detectTapGestures { p ->
                    val (z, o) = fit()
                    val mx = (p.x - o.x) / z; val my = (p.y - o.y) / z
                    val hit = s.map.nodes.filter { it.known }.minByOrNull { hypot(it.x - mx, it.y - my) }
                    if (hit != null && hypot(hit.x - mx, hit.y - my) * z < 34f) onSelect(hit.id) else onSelect(null)
                }
            }
    ) {
        canvasSize = IntSize(size.width.toInt(), size.height.toInt())
        if (cam.zoom <= 1.001f) cam.pan = Offset.Zero
        val (z, o) = fit()
        fun P(x: Double, y: Double) = Offset(o.x + x.toFloat() * z, o.y + y.toFloat() * z)
        drawRect(Pal.seaDeep)
        drawImage(terrain, dstOffset = androidx.compose.ui.unit.IntOffset(o.x.toInt(), o.y.toInt()),
            dstSize = IntSize((s.map.width * z).toInt(), (s.map.height * z).toInt()), filterQuality = FilterQuality.Low)
        // islets under offshore stops
        for (node in s.map.nodes) {
            if (!node.known || !geo.isSea(node.x, node.y)) continue
            val c = P(node.x, node.y)
            drawCircle(Color(0xFFDCC59A), 20f * max(1f, z * 0.85f).coerceAtMost(1.8f), c)
            drawCircle(Color(0x55FFFFFF), 23f * max(1f, z * 0.85f).coerceAtMost(1.8f), c, style = Stroke(2f))
        }
        // routes
        val here = s.caravan.node
        for (r in s.map.routes) {
            if (!r.known) continue
            if (r.sea) {
                val a = s.map.nodes[r.a]; val b = s.map.nodes[r.b]
                val pa = P(a.x, a.y); val pb = P(b.x, b.y)
                val mid = (pa + pb) / 2f
                val dx = pb.x - pa.x; val dy = pb.y - pa.y
                val ctrl = mid + Offset(-dy, dx) * 0.12f
                val path = Path().apply { moveTo(pa.x, pa.y); quadraticTo(ctrl.x, ctrl.y, pb.x, pb.y) }
                val hot = r.id == highlightRoute
                drawPath(path, if (hot) Pal.focus else Color(0xFFBFE6F2), style = Stroke((if (hot) 4f else 2.5f) * max(1f, z * 0.9f), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f))))
                continue
            }
            val a = s.map.nodes[r.a]; val b = s.map.nodes[r.b]
            val hot = r.id == highlightRoute
            val fromHere = s.journey == null && (r.a == here || r.b == here)
            val col = when {
                hot -> Pal.focus
                r.danger >= 7 -> Color(0xFFB23A2A)
                r.danger >= 4 -> Color(0xFF7A3B1E)
                else -> Color(0xFF3E2A18)
            }
            val w = (if (hot) 4.5f else if (fromHere) 3f else 2f) * max(1f, z * 0.9f)
            drawLine(Color(0x55FFF2D0), P(a.x, a.y), P(b.x, b.y), w + 2f, StrokeCap.Round)
            drawLine(col, P(a.x, a.y), P(b.x, b.y), w, StrokeCap.Round,
                pathEffect = if (r.danger >= 4) PathEffect.dashPathEffect(floatArrayOf(10f, 6f)) else null)
        }
        // nodes
        val iconR = 11f * max(1f, z * 0.85f).coerceAtMost(1.8f)
        for (node in s.map.nodes) {
            if (!node.known) continue
            val c = P(node.x, node.y)
            val faction = node.faction?.let { db.factionById[it] }
            val fill = if (node.visited) Color(faction?.color ?: 0xFFE9D3A6) else Color(0xFFCBB894)
            Art.nodeIcon(this, node.kind, c, iconR, fill, Color(0xFF2A1D12))
            if (node.id == s.grand.target) drawCircle(Pal.brass, iconR * 2.0f, c, style = Stroke(2.5f))
            if (node.id == selected) drawCircle(Pal.focus, iconR * 1.7f, c, style = Stroke(3f))
        }
        // labels
        for (node in s.map.nodes) {
            if (!node.known) continue
            val important = node.kind in setOf(NodeKind.GREAT_MARKET, NodeKind.CITY, NodeKind.TOWN, NodeKind.PORT) || node.id == selected || node.id == here
            if (!important && z < 0.9f) continue
            val name = db.place(node.nameId).name[lang]
            val style = TextStyle(fontFamily = fonts.ui, fontSize = (if (node.kind == NodeKind.GREAT_MARKET) 14 else 11).sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1A120A))
            val layout = measurer.measure(name, style)
            val c = P(node.x, node.y)
            val tl = Offset(c.x - layout.size.width / 2f, c.y + iconR + 2f)
            drawRoundRect(Color(0xCCF3E3C3), tl - Offset(3f, 1f), Size(layout.size.width + 6f, layout.size.height + 2f), androidx.compose.ui.geometry.CornerRadius(4f))
            drawText(layout, topLeft = tl)
        }
        // rival marker
        val rv = s.rival
        if (!rv.finished) {
            val rp = if (rv.route >= 0) {
                val r = s.map.routes[rv.route]; val a = s.map.nodes[rv.node]; val b = s.map.nodes[r.other(rv.node)]
                val f = (rv.progress / r.length).coerceIn(0.0, 1.0)
                P(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f)
            } else P(s.map.nodes[rv.node].x, s.map.nodes[rv.node].y)
            drawCircle(Color(0xAA2B2B3A), iconR * 1.1f, rp + Offset(iconR, -iconR))
            Art.camel(this, rp + Offset(iconR * 1.4f, -iconR * 0.3f), iconR * 0.55f, Color(0xFFD8D8E8))
        }
        // caravan marker
        val mp = Offset(o.x + marker.x * z, o.y + marker.y * z)
        drawCircle(Color(0x99000000), iconR * 1.25f, mp + Offset(0f, -iconR * 1.4f))
        drawCircle(Pal.brass, iconR * 1.25f, mp + Offset(0f, -iconR * 1.4f), style = Stroke(2.5f))
        Art.camel(this, mp + Offset(-iconR * 0.1f, -iconR * 0.55f), iconR * 0.62f, Pal.sand, lead = true)
    }
}
