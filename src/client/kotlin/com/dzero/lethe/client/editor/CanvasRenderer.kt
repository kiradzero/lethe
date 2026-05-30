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

    /** A straight segment of [thickness] px from (x0,y0) to (x1,y1): a quad rotated to the angle. */
    fun line(g: GuiGraphicsExtractor, x0: Float, y0: Float, x1: Float, y1: Float, thickness: Float, color: Int) {
        val dx = x1 - x0
        val dy = y1 - y0
        val len = sqrt(dx * dx + dy * dy)
        if (len < 1e-3f) return
        val half = ceil(thickness / 2f).toInt().coerceAtLeast(1)
        val pose = g.pose()
        pose.pushMatrix()
        pose.translate(x0, y0)
        pose.rotate(atan2(dy, dx))
        g.fill(0, -half, ceil(len).toInt(), half, color)
        pose.popMatrix()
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
