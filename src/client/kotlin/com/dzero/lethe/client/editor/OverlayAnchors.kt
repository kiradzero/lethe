package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.EditorOrigin
import com.dzero.lethe.spell.editor.GlyphInstance
import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.RootNode
import kotlin.math.hypot

/**
 * Screen-space anchor geometry shared by the comment (1.8) and error (#4) overlays: where a graph
 * element sits on screen, its rim radius, the outward direction from the mandala centre, on-canvas
 * visibility, and the clamped top-left of a popped overlay box. Holds no overlay state.
 *
 * [layoutSupplier] is a supplier, not a captured ref, because the Screen swaps its [EditorLayout]
 * during `init`; [screenW]/[screenH] read live so a resize is reflected.
 */
class OverlayAnchors(
    private val camera: Camera,
    private val tree: RootNode,
    private val layoutSupplier: () -> EditorLayout,
    private val screenW: () -> Int,
    private val screenH: () -> Int,
) {
  private val layout: EditorLayout
    get() = layoutSupplier()

  private val width: Int
    get() = screenW()

  private val height: Int
    get() = screenH()

  /** Unit direction from the root centre out through ([sx],[sy]) (screen space); (1,0) at the centre. */
  fun outward(sx: Float, sy: Float): Pair<Float, Float> {
    val rcx = camera.toScreenX(layout.pos(tree).x); val rcy = camera.toScreenY(layout.pos(tree).y)
    val dx = sx - rcx; val dy = sy - rcy
    val len = hypot(dx, dy)
    return if (len < 1e-3f) 1f to 0f else (dx / len) to (dy / len)
  }

  /** Screen position + screen-space rim radius of a commentable [target] (node/effect/subject), or null. */
  fun anchorScreen(target: Any): Triple<Float, Float, Float>? {
    val (wx, wy, rimW) = when (target) {
      is Node -> { if (target === tree) return null; val p = layout.pos(target); Triple(p.x, p.y, layout.radiusOf(target)) }
      is GlyphInstance -> {
        val ei = tree.glyphs.indexOf(target)
        if (ei >= 0) { val p = layout.effectAnchor(tree, layout.pos(tree), ei); Triple(p.x, p.y, 3f * EditorLayout.CELL) }
        else {
          val owner = layout.allNodes().firstOrNull { it.triangle === target } ?: return null
          val tp = layout.subjectTriPos(owner); Triple(tp.x, tp.y, EditorLayout.TRI_NODE)
        }
      }
      else -> return null
    }
    return Triple(camera.toScreenX(wx), camera.toScreenY(wy), rimW * camera.scale)
  }

  fun screenAt(p: EditorLayout.P, rimW: Float): Triple<Float, Float, Float> =
      Triple(camera.toScreenX(p.x), camera.toScreenY(p.y), rimW * camera.scale)

  /**
   * Screen anchor of an [EditorOrigin] for error badges (#4) — the same geometry the comment side
   * uses, extended to subjects and the root. Returns null when off-canvas (collapsed/hidden). Empty
   * holes ([EditorOrigin.OfSlot], missing subjects) are *not* badged — the ghost already indicates
   * emptiness — so `OfSlot` resolves to null and `MissingValue` errors are filtered before this is
   * ever called.
   */
  fun originAnchorScreen(o: EditorOrigin): Triple<Float, Float, Float>? = when (o) {
    is EditorOrigin.OfNode -> if (anchorShown(o.node)) anchorScreen(o.node) else null
    is EditorOrigin.OfEffect -> if (anchorShown(o.effect)) anchorScreen(o.effect) else null
    is EditorOrigin.OfSubject ->
        if (layout.isVisible(o.owner) && !layout.isCollapsed(o.owner))
            screenAt(layout.subjectTriPos(o.owner), EditorLayout.TRI_NODE)
        else null
    is EditorOrigin.OfSlot -> null
    EditorOrigin.OfRoot -> screenAt(layout.pos(tree), layout.radiusOf(tree))
  }

  /** Top-left of a [w]×[h] overlay box: popped radially outward from the anchor, clamped to the screen. */
  fun boxXY(sx: Float, sy: Float, rim: Float, w: Int, h: Int): Pair<Int, Int> {
    val (dx, dy) = outward(sx, sy)
    val gap = rim + 10f
    val ax = sx + dx * gap; val ay = sy + dy * gap
    val x = (if (dx >= 0f) ax else ax - w).coerceIn(2f, (width - w - 2).toFloat())
    val y = (ay - h / 2f).coerceIn(2f, (height - h - 2).toFloat())
    return x.toInt() to y.toInt()
  }

  /** Whether [target]'s anchor is currently on the canvas (not hidden by a collapse, not detached). */
  fun anchorShown(target: Any): Boolean = when (target) {
    is Node -> target !== tree && layout.isVisible(target)
    is GlyphInstance ->
        if (tree.glyphs.contains(target)) true // an effect is always shown
        else layout.allNodes().firstOrNull { it.triangle === target }
            ?.let { layout.isVisible(it) && !layout.isCollapsed(it) } ?: false
    else -> false
  }
}
