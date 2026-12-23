package com.saudinomad.towercontrol.engine

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * World coordinates: x grows right, y grows down (like the screen). Headings are in
 * degrees, 0 = up/"north", 90 = right/"east", clockwise, like a compass.
 */
object Geo {
    const val DEG = Math.PI / 180.0

    fun dirX(headingDeg: Double): Double = sin(headingDeg * DEG)
    fun dirY(headingDeg: Double): Double = -cos(headingDeg * DEG)

    /** Heading (0..360) of the vector (dx, dy). */
    fun headingOf(dx: Double, dy: Double): Double = norm360(atan2(dx, -dy) / DEG)

    fun norm360(a: Double): Double {
        var r = a % 360.0
        if (r < 0) r += 360.0
        return r
    }

    /** Signed smallest difference b - a in (-180, 180]. */
    fun angleDiff(a: Double, b: Double): Double {
        var d = (b - a) % 360.0
        if (d <= -180.0) d += 360.0
        if (d > 180.0) d -= 360.0
        return d
    }

    fun absAngleDiff(a: Double, b: Double): Double = abs(angleDiff(a, b))

    fun dist(x1: Double, y1: Double, x2: Double, y2: Double): Double {
        val dx = x2 - x1
        val dy = y2 - y1
        return sqrt(dx * dx + dy * dy)
    }

    fun dist2(x1: Double, y1: Double, x2: Double, y2: Double): Double {
        val dx = x2 - x1
        val dy = y2 - y1
        return dx * dx + dy * dy
    }

    /** Does segment (x1,y1)-(x2,y2) come within [r] of the point (cx,cy)? */
    fun segmentHitsCircle(x1: Double, y1: Double, x2: Double, y2: Double, cx: Double, cy: Double, r: Double): Boolean =
        pointSegmentDist2(cx, cy, x1, y1, x2, y2) <= r * r

    fun pointSegmentDist2(px: Double, py: Double, x1: Double, y1: Double, x2: Double, y2: Double): Double {
        val vx = x2 - x1
        val vy = y2 - y1
        val len2 = vx * vx + vy * vy
        var t = if (len2 <= 1e-12) 0.0 else ((px - x1) * vx + (py - y1) * vy) / len2
        if (t < 0.0) t = 0.0 else if (t > 1.0) t = 1.0
        val qx = x1 + vx * t
        val qy = y1 + vy * t
        return dist2(px, py, qx, qy)
    }

    /** Proper intersection test between segments p1-p2 and p3-p4. */
    fun segmentsIntersect(
        x1: Double, y1: Double, x2: Double, y2: Double,
        x3: Double, y3: Double, x4: Double, y4: Double,
    ): Boolean {
        val d1 = cross(x4 - x3, y4 - y3, x1 - x3, y1 - y3)
        val d2 = cross(x4 - x3, y4 - y3, x2 - x3, y2 - y3)
        val d3 = cross(x2 - x1, y2 - y1, x3 - x1, y3 - y1)
        val d4 = cross(x2 - x1, y2 - y1, x4 - x1, y4 - y1)
        return ((d1 > 0 && d2 < 0) || (d1 < 0 && d2 > 0)) && ((d3 > 0 && d4 < 0) || (d3 < 0 && d4 > 0))
    }

    private fun cross(ax: Double, ay: Double, bx: Double, by: Double) = ax * by - ay * bx

    fun clamp(v: Double, lo: Double, hi: Double): Double = if (v < lo) lo else if (v > hi) hi else v
}
