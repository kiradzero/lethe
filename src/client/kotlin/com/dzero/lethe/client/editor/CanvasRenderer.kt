package com.dzero.lethe.client.editor

import net.minecraft.client.gui.GuiGraphicsExtractor
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Line-primitive drawing for the sigil editor canvas. MC 26.x's GUI exposes only axis-aligned
 * fills/lines, so every curved or angled shape is built from thin [fill]'d quads rotated via the
 * 2D pose matrix (see docs/spell-editor.md, M5.2 render spike).
 *
 * Shapes are sampled into boundary points; [wobble] displaces each point radially to keep the
 * shape "alive". Wobble is a function of *angle* (not segment index), so it stays a smooth circle
 * with a few slow lobes — raising [segments] only smooths it, never changes its silhouette. Each
 * shape passes a [seed] so neighbouring nodes wobble out of phase.
 */
object CanvasRenderer {

    private const val TWO_PI = (Math.PI * 2.0).toFloat()

    /** Low-frequency organic breathing: 3- and 5-lobe harmonics, small amplitude. */
    private fun wobble(angle: Float, t: Float, amp: Float, seed: Float): Float =
        if (amp == 0f) 0f
        else amp * (0.6f * sin(t * 1.3f + angle * 3f + seed) +
                    0.4f * sin(t * 1.9f + angle * 5f + seed * 1.7f))

    /**
     * A straight segment of [thickness] px from (x0,y0) to (x1,y1): a quad rotated to the angle.
     * When [rounded], a small [dot] is stamped at each endpoint — emulating round caps/joins (§9d),
     * since the GUI only fills axis-aligned quads. Stamping at shared vertices rounds polyline joints.
     */
    fun line(g: GuiGraphicsExtractor, x0: Float, y0: Float, x1: Float, y1: Float,
             thickness: Float, color: Int, rounded: Boolean = false) {
        val dx = x1 - x0
        val dy = y1 - y0
        val len = sqrt(dx * dx + dy * dy)
        if (len < 1e-3f) return
        val ht = Math.round(thickness).coerceAtLeast(1)   // honor sub-2px widths; 1px floor
        val top = -ht / 2
        val pose = g.pose()
        pose.pushMatrix()
        pose.translate(x0, y0)
        pose.rotate(atan2(dy, dx))
        g.fill(0, top, ceil(len).toInt(), top + ht, color)
        pose.popMatrix()
        if (rounded) {
            val r = (thickness / 2f).coerceAtLeast(0.75f)
            dot(g, x0, y0, r, color); dot(g, x1, y1, r, color)
        }
    }

    /**
     * A filled disc of radius [r] centred on the *true* (sub-pixel) point (x,y) — a round cap/join (§9d).
     * Built from horizontal `fill` rows whose half-width follows the circle equation, so it reads round
     * rather than as an off-centre square. Rows span the float centre, so the cap sits on the line end.
     */
    fun dot(g: GuiGraphicsExtractor, x: Float, y: Float, r: Float, color: Int) {
        if (r <= 0f) return
        val ri = ceil(r).toInt()
        for (dy in -ri..ri) {
            val dyf = dy.toFloat()
            if (dyf * dyf > r * r) continue
            val half = sqrt(r * r - dyf * dyf)
            val x0 = Math.round(x - half)
            val x1 = Math.round(x + half).coerceAtLeast(x0 + 1)
            val yy = Math.round(y) + dy
            g.fill(x0, yy, x1, yy + 1, color)
        }
    }

    /**
     * A stroke drawn as overlapping filled discs of radius [r] stamped along the polyline [pts] (§9d).
     * Round caps and joints come for free (a disc sits at every sample) and there are no rotated-quad
     * artifacts, so it stays clean and gap-free at every angle. Stamp spacing is < r to stay continuous.
     * A [closed] path drops a trailing duplicate vertex and stamps the closing segment too.
     */
    fun brush(g: GuiGraphicsExtractor, pts: List<Pair<Float, Float>>, r: Float, color: Int, closed: Boolean = false) {
        val ps = if (closed && pts.size > 1 && pts.first() == pts.last()) pts.dropLast(1) else pts
        val n = ps.size
        if (n == 0) return
        if (n == 1) { dot(g, ps[0].first, ps[0].second, r, color); return }
        val step = (r * 0.6f).coerceAtLeast(0.5f)
        val segs = if (closed) n else n - 1
        for (i in 0 until segs) {
            val a = ps[i]; val b = ps[(i + 1) % n]
            val dx = b.first - a.first; val dy = b.second - a.second
            val len = sqrt(dx * dx + dy * dy)
            val steps = ceil(len / step).toInt().coerceAtLeast(1)
            for (s in 0..steps) {
                val u = s / steps.toFloat()
                dot(g, a.first + dx * u, a.second + dy * u, r, color)
            }
        }
    }

    /** Closed wobbling circle outline. */
    fun ring(g: GuiGraphicsExtractor, cx: Float, cy: Float, r: Float, color: Int,
             thickness: Float = 1.5f, segments: Int = 64, t: Float = 0f, amp: Float = 0f, seed: Float = 0f) {
        val pts = boundary(cx, cy, r, 0f, TWO_PI, segments, t, amp, seed, inclusive = false)
        polyline(g, pts, thickness, color, closed = true)
    }

    /** Open wobbling arc from [from] to [to] (radians); the unfilled span reads as the "open" ring. */
    fun arc(g: GuiGraphicsExtractor, cx: Float, cy: Float, r: Float, from: Float, to: Float, color: Int,
            thickness: Float = 1.5f, segments: Int = 64, t: Float = 0f, amp: Float = 0f, seed: Float = 0f) {
        val pts = boundary(cx, cy, r, from, to, segments, t, amp, seed, inclusive = true)
        polyline(g, pts, thickness, color, closed = false)
    }

    /** Equilateral triangle pointing down, [rotation] radians, circumradius [r]. */
    fun triangle(g: GuiGraphicsExtractor, cx: Float, cy: Float, r: Float, rotation: Float, color: Int,
                 thickness: Float = 1.5f, t: Float = 0f, amp: Float = 0f, seed: Float = 0f) {
        val pts = (0 until 3).map { i ->
            val a = rotation + TWO_PI * i / 3f + (Math.PI / 2.0).toFloat()
            val rr = r + wobble(a, t, amp, seed)
            (cx + rr * cos(a)) to (cy + rr * sin(a))
        }
        polyline(g, pts, thickness, color, closed = true)
    }

    /**
     * Cubic Bézier (P0→P3, controls P1/P2) rendered as a dashed polyline ([dash] on / [gap] off, px).
     * Sampled finely; each sample segment is on/off by its running arc-length phase — visually dashed
     * without exact dash splitting.
     */
    fun bezierDashed(
        g: GuiGraphicsExtractor,
        p0x: Float, p0y: Float, p1x: Float, p1y: Float, p2x: Float, p2y: Float, p3x: Float, p3y: Float,
        color: Int, thickness: Float = 1f, dash: Float = 5f, gap: Float = 4f, segments: Int = 40,
    ) {
        val period = dash + gap
        var px = p0x; var py = p0y; var acc = 0f
        for (i in 1..segments) {
            val u = i / segments.toFloat()
            val qx = cubic(p0x, p1x, p2x, p3x, u)
            val qy = cubic(p0y, p1y, p2y, p3y, u)
            if (acc % period < dash) line(g, px, py, qx, qy, thickness, color)
            acc += sqrt((qx - px) * (qx - px) + (qy - py) * (qy - py))
            px = qx; py = qy
        }
    }

    private fun cubic(a: Float, b: Float, c: Float, d: Float, u: Float): Float {
        val m = 1f - u
        return m * m * m * a + 3f * m * m * u * b + 3f * m * u * u * c + u * u * u * d
    }

    /** Ordinal marker: [count] small dots in a row centred on (x,y). */
    fun pips(g: GuiGraphicsExtractor, x: Float, y: Float, count: Int, color: Int) {
        val spacing = 4f
        val start = x - (count - 1) * spacing / 2f
        for (i in 0 until count) {
            val px = (start + i * spacing).toInt()
            val py = y.toInt()
            g.fill(px - 1, py - 1, px + 1, py + 1, color)
        }
    }

    // ── internals ──────────────────────────────────────────────────────────────

    private fun boundary(
        cx: Float, cy: Float, r: Float, a0: Float, a1: Float, segments: Int,
        t: Float, amp: Float, seed: Float, inclusive: Boolean,
    ): List<Pair<Float, Float>> {
        val n = if (inclusive) segments + 1 else segments
        return (0 until n).map { i ->
            val a = a0 + (a1 - a0) * (i / segments.toFloat())
            val rr = r + wobble(a, t, amp, seed)
            (cx + rr * cos(a)) to (cy + rr * sin(a))
        }
    }

    private fun polyline(g: GuiGraphicsExtractor, pts: List<Pair<Float, Float>>, thickness: Float, color: Int, closed: Boolean) {
        for (i in 0 until pts.size - 1)
            line(g, pts[i].first, pts[i].second, pts[i + 1].first, pts[i + 1].second, thickness, color)
        if (closed && pts.size > 1) {
            val a = pts.last(); val b = pts.first()
            line(g, a.first, a.second, b.first, b.second, thickness, color)
        }
    }
}
