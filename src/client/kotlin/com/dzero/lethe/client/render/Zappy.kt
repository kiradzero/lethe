package com.dzero.lethe.client.render

import net.minecraft.util.RandomSource
import net.minecraft.world.level.levelgen.synth.SimplexNoise
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Hex-style stroke geometry (docs/spell-editor.md §10), ported from HexMod's `RenderLib`. Pure: it only
 * appends POSITION_COLOR quads to a [ZappyMesh] — no MC render deps, so it's testable headless. One
 * colour per stroke (we don't encode stroke-order direction, so no tail→head gradient).
 *
 * A stroke is drawn as a double line: [drawLineSeq] at the outer width in the base colour, then again at
 * the inner width in [screen] of the base (a lighter core), with [drawSpot] hexagons at the real corners.
 * [makeZappy] subdivides a bare polyline into a denser, simplex-noise-perturbed one (animated by a time
 * seed) that feeds [drawLineSeq]; the two global endpoints are pinned so they meet their spots exactly.
 */
object Zappy {

    private const val TAU = (2.0 * PI).toFloat()

    /** Shared noise field (Hex's seed 9001); [getNoise] is its scaled, ~[-0.25,0.25] reading. */
    private val NOISE = SimplexNoise(RandomSource.create(9001L))

    private fun getNoise(x: Double, y: Double, z: Double): Double = NOISE.getValue(x * 0.6, y * 0.6, z * 0.6) / 2.0

    // ── line ─────────────────────────────────────────────────────────────────

    /**
     * [pts] = interleaved world-space x,y. Each segment is a clean ±normal rectangle centred on the
     * skeleton (two triangles); a filled disc of radius = half-width is then stamped at **every** vertex.
     * The disc rounds every interior joint (fills the bend gap exactly) and caps both ends — robust,
     * gap-free, no winding/handedness subtleties.
     */
    fun drawLineSeq(mesh: ZappyMesh, pts: FloatArray, width: Float, color: Int) {
        val n = pts.size / 2
        if (n == 0) return
        val hw = width * 0.5f
        if (n == 1) { disc(mesh, px(pts, 0), py(pts, 0), hw, color); return }

        for (i in 0 until n - 1) {
            val p1x = px(pts, i); val p1y = py(pts, i)
            val p2x = px(pts, i + 1); val p2y = py(pts, i + 1)
            var tx = p2x - p1x; var ty = p2y - p1y
            val l = len(tx, ty); if (l < 1e-4f) continue
            tx = tx / l * hw; ty = ty / l * hw           // tangent, half-width long
            val nx = -ty; val ny = tx                    // normal, half-width long
            mesh.quad(p1x - nx, p1y - ny, p1x + nx, p1y + ny, p2x + nx, p2y + ny, p2x - nx, p2y - ny, color)
        }
        for (i in 0 until n) disc(mesh, px(pts, i), py(pts, i), hw, color) // round joints + end caps
    }

    /** A filled [sides]-gon disc of radius [r] about (cx,cy) — round joint/cap. */
    private fun disc(mesh: ZappyMesh, cx: Float, cy: Float, r: Float, color: Int, sides: Int = 12) {
        var prevX = cx + r; var prevY = cy
        for (k in 1..sides) {
            val th = k.toFloat() / sides * TAU
            val x = cx + cos(th) * r; val y = cy + sin(th) * r
            mesh.tri(cx, cy, prevX, prevY, x, y, color)
            prevX = x; prevY = y
        }
    }

    // ── wobble ───────────────────────────────────────────────────────────────

    /**
     * Subdivide a bare polyline ([bare] = interleaved world x,y) into a denser, noise-perturbed one — the
     * `dupIndices == null` branch of Hex's `makeZappy` (our locked decision). Each segment is split into
     * [hops] hops; each hop is offset by `(θ, r)` drawn from two [getNoise] samples, the radius scaled by
     * `maxVariance = (segLen/hops)·variance` (so wobble tracks segment length) and tapered by
     * `min(1, 8·(0.5−|0.5−progress|))` so the two global endpoints stay pinned (their spots show no gap).
     * [time] (seconds) drives `zSeed = time·speed`, drifting the shape every frame. [lastSegProp] < 1
     * stops the final segment short of its node (Hex's directional tail); 1 = full. [kinkChance] < 1
     * (intermittent kinks, ST7): a hop's displacement is zeroed unless a slow-drifting gate-noise sample
     * passes, so most hops sit exactly on the chord and only a fraction (~[kinkChance]) deviate; 1 = all.
     */
    fun makeZappy(
        bare: FloatArray,
        hops: Int = 10,
        variance: Float = 1.0f,
        speed: Float = 2.0f,
        flowIrregular: Float = 0.2f,
        lastSegProp: Float = 1.0f,
        kinkChance: Float = 1.0f,
        seed: Double = 0.0,
        time: Float = 0f,
    ): FloatArray {
        val n = bare.size / 2
        if (n < 2) return bare.copyOf()
        val zSeed = (time * speed).toDouble()
        val cap = 2 * (1 + (n - 1) * (hops + 1))     // upper bound: each segment adds ≤ hops+1 points
        val out = FloatArray(cap)
        var k = 0
        out[k++] = bare[0]; out[k++] = bare[1]       // first point, pinned
        for (i in 0 until n - 1) {
            val sx = px(bare, i); val sy = py(bare, i)
            val dx = px(bare, i + 1) - sx; val dy = py(bare, i + 1) - sy
            val segLen = len(dx, dy)
            val maxVariance = segLen / hops * variance
            val maxJ = if (i == n - 2) (lastSegProp * hops).roundToInt() else hops
            for (j in 1..maxJ) {
                val progress = j.toDouble() / (hops + 1)
                val pxp = sx + dx * progress.toFloat(); val pyp = sy + dy * progress.toFloat()
                val minorPerturb = getNoise(i.toDouble(), j.toDouble(), sin(zSeed)) * flowIrregular
                val theta = 3.0 * getNoise(i + progress + minorPerturb - zSeed, 1337.0, seed) * TAU
                val taper = min(1.0, 8.0 * (0.5 - abs(0.5 - progress)))
                var r = getNoise(i + progress - zSeed, 69420.0, seed) * maxVariance * taper
                if (kinkChance < 1f) {
                    val gate = getNoise(i + progress + zSeed, 4242.0, seed) * 2.0 + 0.5 // ~[0,1], drifts slowly
                    if (gate > kinkChance) r = 0.0
                }
                out[k++] = pxp + (r * cos(theta)).toFloat()
                out[k++] = pyp + (r * sin(theta)).toFloat()
                if (j == hops) { out[k++] = px(bare, i + 1); out[k++] = py(bare, i + 1) } // hit the node
            }
        }
        return if (k == cap) out else out.copyOf(k)
    }

    // ── shape polylines (ST7) ──────────────────────────────────────────────────

    /** A closed circle as [segments] interleaved x,y (last point == first, so [makeZappy] closes it). */
    fun circlePts(cx: Float, cy: Float, r: Float, segments: Int): FloatArray = arcPts(cx, cy, r, 0f, TAU, segments)

    /** [circlePts] into a caller-provided [out] (must be exactly ([segments]+1)·2) to avoid allocating. */
    fun circlePtsInto(out: FloatArray, cx: Float, cy: Float, r: Float, segments: Int) =
        arcPtsInto(out, cx, cy, r, 0f, TAU, segments)

    /** An arc from [a0] to [a1] (radians) as [segments]+1 interleaved x,y points (open polyline). */
    fun arcPts(cx: Float, cy: Float, r: Float, a0: Float, a1: Float, segments: Int): FloatArray {
        val n = segments.coerceAtLeast(1)
        return FloatArray((n + 1) * 2).also { arcPtsInto(it, cx, cy, r, a0, a1, segments) }
    }

    /** [arcPts] into a caller-provided [out] (must be ≥ ([segments]+1)·2) to avoid allocating. */
    fun arcPtsInto(out: FloatArray, cx: Float, cy: Float, r: Float, a0: Float, a1: Float, segments: Int) {
        val n = segments.coerceAtLeast(1)
        for (i in 0..n) {
            val a = a0 + (a1 - a0) * i / n
            out[i * 2] = cx + cos(a) * r
            out[i * 2 + 1] = cy + sin(a) * r
        }
    }

    /**
     * A smoothly-wobbled arc/ring (ST7): each sample's radius is offset by a **low-frequency** periodic
     * noise sampled at `(cosθ·freq, sinθ·freq, time·speed)`, so the offset varies slowly around the loop
     * (neighbours move together → gentle lobes, not per-point jitter; [freq] ≈ the lobe count = the
     * wavelength knob) and is seamless for a full circle. [amp] is the bulge in world px. With [taperEnds]
     * the two ends pin to the true radius (for open arcs); a closed ring passes false (a0..a0+2π).
     */
    fun wobblyArcPts(
        cx: Float, cy: Float, r: Float, a0: Float, a1: Float, segments: Int,
        amp: Float, freq: Float, speed: Float, time: Float, seed: Double, taperEnds: Boolean,
    ): FloatArray {
        val n = segments.coerceAtLeast(1)
        val out = FloatArray((n + 1) * 2)
        val z = (time * speed).toDouble()
        for (i in 0..n) {
            val p = i.toDouble() / n
            val a = a0 + (a1 - a0) * p.toFloat()
            val taper = if (taperEnds) min(1.0, 8.0 * (0.5 - abs(0.5 - p))) else 1.0
            val off = getNoise(cos(a) * freq + seed, (sin(a) * freq).toDouble(), z) * amp * taper
            val rr = r + off.toFloat()
            out[i * 2] = cx + cos(a) * rr
            out[i * 2 + 1] = cy + sin(a) * rr
        }
        return out
    }

    // ── spot (hexagon node) ────────────────────────────────────────────────────

    fun drawSpot(mesh: ZappyMesh, cx: Float, cy: Float, radius: Float, color: Int) {
        val frac = 6
        var prevX = cx + radius; var prevY = cy
        for (i in 1..frac) {
            val th = i.toFloat() / frac * TAU
            val rx = cx + cos(th) * radius; val ry = cy + sin(th) * radius
            mesh.tri(cx, cy, prevX, prevY, rx, ry, color)
            prevX = rx; prevY = ry
        }
    }

    // ── colours ────────────────────────────────────────────────────────────────

    /** Lighten toward white for the inner core: per channel (c + 255) / 2; alpha kept. */
    fun screen(argb: Int): Int {
        val a = (argb ushr 24) and 0xFF
        val r = (((argb ushr 16) and 0xFF) + 255) / 2
        val g = (((argb ushr 8) and 0xFF) + 255) / 2
        val b = ((argb and 0xFF) + 255) / 2
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    /** Dim slightly for the node spots: per channel c * 0.9; alpha kept. */
    fun dodge(argb: Int): Int {
        val a = (argb ushr 24) and 0xFF
        val r = (((argb ushr 16) and 0xFF) * 0.9f).toInt()
        val g = (((argb ushr 8) and 0xFF) * 0.9f).toInt()
        val b = ((argb and 0xFF) * 0.9f).toInt()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private fun px(pts: FloatArray, i: Int) = pts[i * 2]
    private fun py(pts: FloatArray, i: Int) = pts[i * 2 + 1]
    private fun len(x: Float, y: Float) = sqrt(x * x + y * y)
}
