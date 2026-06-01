package com.dzero.lethe.client.editor

import net.minecraft.client.gui.GuiGraphicsExtractor
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The glyph-drawing snap grid (T3.2b, spec §8a). World-space lattice (spacing [SPACING]) drawn as
 * crisp screen-space dots near the cursor: a sharp 5×5 core, fading out by Chebyshev grid-distance,
 * and the whole grid ramping in with zoom so it's hidden at the default view and revealed as you zoom.
 */
object GridRenderer {
    const val SPACING = 6f           // world units between adjacent grid nodes (fine enough to draw inside a triangle)
    const val ZOOM_MIN = 3f          // grid (and drawing) start appearing at this zoom
    private const val ZOOM_FULL = 6f
    private const val PATCH = 6      // grid-step radius of the rendered patch around the cursor
    private const val CORE = 2       // full-alpha core half-extent (Chebyshev ≤ CORE = a 5×5 block)
    private const val RGB = 0x00B6C4FF

    fun draw(g: GuiGraphicsExtractor, camera: Camera, mouseScreenX: Float, mouseScreenY: Float) {
        val zoomFade = ((camera.scale - ZOOM_MIN) / (ZOOM_FULL - ZOOM_MIN)).coerceIn(0f, 1f)
        if (zoomFade <= 0f) return

        val gi = (camera.toWorldX(mouseScreenX) / SPACING).roundToInt()
        val gj = (camera.toWorldY(mouseScreenY) / SPACING).roundToInt()
        for (di in -PATCH..PATCH) for (dj in -PATCH..PATCH) {
            val cheb = max(abs(di), abs(dj))
            val distFade = if (cheb <= CORE) 1f
                           else (1f - (cheb - CORE).toFloat() / (PATCH - CORE)).coerceIn(0f, 1f)
            val a = distFade * zoomFade
            if (a <= 0.02f) continue
            val sx = camera.toScreenX((gi + di) * SPACING).roundToInt()
            val sy = camera.toScreenY((gj + dj) * SPACING).roundToInt()
            val color = ((a * 255f).toInt() shl 24) or RGB
            g.fill(sx - 1, sy - 1, sx + 1, sy + 1, color)
        }
    }
}
