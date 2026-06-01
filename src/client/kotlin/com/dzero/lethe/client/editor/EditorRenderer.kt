package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.EditorDiagnostics
import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.glyph.GlyphForms
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.network.chat.Component

/**
 * M5.3.3: renders the editor tree from [EditorLayout]'s stored positions. Two passes — all
 * connections first, then all circles/labels on top — so wires read as a single layer *below* the
 * circles instead of cutting across outlines. Connections are cubic Béziers that leave the parent
 * and enter the child radially. Origin rules: an effect's argument starts at that effect's glyph in
 * the inner circle; a radius starts at the triangle (root centre); a regular node's inputs start at
 * its circle edge. Ordinal pips only on non-commutative parents.
 */
object EditorRenderer {

  private val INK = 0xFFB6C4FF.toInt()
  private val FAINT = 0xFF7C8AD0.toInt()
  private val ACCENT = 0xFFFFD08A.toInt()
  private val PIP = 0xFFFFFFFF.toInt()
  private val GHOST = 0x55B6C4FF // empty drop targets: low-alpha placeholder
  private val WARN = 0xFFFF6B6B.toInt() // unsatisfied required slot (e.g. missing subject)
  private val READY = 0xFF8AE08A.toInt() // spell validates: outer arc cue
  private val TOP = (-PI / 2.0).toFloat() // screen-top; angle increases clockwise (y-down)
  private val GAP_CENTER =
      (3.0 * PI / 4.0).toFloat() // §9c: outer-arc opening at lower-left (≈7:30); y-down, so +135°
  private const val GAP_HALF_DEG = 15.0 // half-width of the outer-arc opening, degrees
  private const val GLYPH_RING = 12f // effect-ring + gap form display radius (T3.4)
  private const val GLYPH_HEAD =
      12f // centred head-glyph form display radius (node with no triangle); kept compact (§9-fix)
  private const val GAP_HALF_ARC =
      0.45f // half-angle embed/activation forms spread over, around the opening
  private const val TRI_GLYPH_FIT =
      0.45f // §9a: triangle glyph fits the incircle (radius = circumR/2) with a small margin
  private const val GLYPH_STROKE_R =
      0.9f // disc-stamp brush radius for glyph strokes (§9d) — thin but solid
  private const val WIRE_HANDLE =
      0.18f // bezier handle as a fraction of chord — how much wires bend
  private const val WIRE_HANDLE_MAX =
      24f // px cap on the handle, so the curve can't bow inside a circle

  fun draw(g: GuiGraphicsExtractor, layout: EditorLayout, t: Float, diag: EditorDiagnostics) {
    layout.ensureSeeded()
    drawGhosts(g, layout, t)
    drawConnections(g, layout, layout.root, 0f, 0f) // wires, below
    drawCircles(g, layout, layout.root, t, diag) // circles/labels, on top
  }

  /** Faint placeholder circles for every empty sprouted slot, with a stub to their origin. */
  private fun drawGhosts(g: GuiGraphicsExtractor, layout: EditorLayout, t: Float) {
    for (gh in layout.emptyGhosts()) {
      val (ux, uy) = unit(gh.originX, gh.originY, gh.x, gh.y)
      wire(
          g,
          gh.originX,
          gh.originY,
          gh.x - ux * EditorLayout.GHOST_R,
          gh.y - uy * EditorLayout.GHOST_R,
          ux,
          uy,
          ux,
          uy,
          GHOST,
      )
      val s = (System.identityHashCode(gh.slot) % 1000) / 7f
      CanvasRenderer.ring(g, gh.x, gh.y, EditorLayout.GHOST_R, GHOST, 1f, 32, t, 1.0f, s)
    }
  }

  // ── pass 1: connections (below) ──────────────────────────────────────────

  private fun drawConnections(
      g: GuiGraphicsExtractor,
      layout: EditorLayout,
      node: Node,
      flowX: Float,
      flowY: Float,
  ) {
    if (node is RootNode) {
      val p = layout.pos(node)
      effectPositions(layout, node).forEach { (eff, a) ->
        val (lvx, lvy) = unit(p.x, p.y, a.x, a.y) // effect wires leave radially out to the anchor
        eff.inputs.forEachIndexed { i, slot ->
          slot.child?.let { c ->
            connectAndRecurse(
                g,
                layout,
                a.x,
                a.y,
                lvx,
                lvy,
                c,
                eff.def?.commutative == true,
                eff.inputs.size,
                i,
            )
          }
        }
      }
      node.triangle?.let { tri ->
        tri.inputs.forEachIndexed { i, slot ->
          slot.child?.let { c ->
            connectAndRecurse(
                g,
                layout,
                p.x,
                p.y,
                0f,
                1f,
                c,
                tri.def?.commutative == true,
                tri.inputs.size,
                i,
            )
          } // radius leaves downward
        }
      }
    } else {
      val p = layout.pos(node)
      val r = layout.radiusOf(node)
      val head = node.head ?: return
      head.inputs.forEachIndexed { i, slot ->
        slot.child?.let { c ->
          val cp = layout.pos(c)
          val (ux, uy) = unit(p.x, p.y, cp.x, cp.y)
          // Leave along the node's incoming flow (so circle-to-circle wires bend, not just central
          // ones).
          connectAndRecurse(
              g,
              layout,
              p.x + ux * r,
              p.y + uy * r,
              flowX,
              flowY,
              c,
              head.def?.commutative == true,
              head.inputs.size,
              i,
          )
        }
      }
    }
  }

  /**
   * Draw the wire from (ox,oy)/[lv-dir] to [child], then recurse — the child's flow is the entering
   * chord.
   */
  private fun connectAndRecurse(
      g: GuiGraphicsExtractor,
      layout: EditorLayout,
      ox: Float,
      oy: Float,
      lvx: Float,
      lvy: Float,
      child: Node,
      commutative: Boolean,
      arity: Int,
      index: Int,
  ) {
    val cp = layout.pos(child)
    val (ux, uy) = unit(ox, oy, cp.x, cp.y)
    val r = layout.radiusOf(child)
    val ex = cp.x - ux * r // arrival point on the child edge
    val ey = cp.y - uy * r
    wire(g, ox, oy, ex, ey, lvx, lvy, ux, uy, FAINT)
    if (!commutative && arity > 1)
        CanvasRenderer.pips(g, ex - ux * 8f, ey - uy * 8f, index + 1, PIP)
    drawConnections(g, layout, child, ux, uy)
  }

  /**
   * A dashed cubic Bézier whose end tangents follow the leave (lvx,lvy) and enter (etx,ety) unit
   * directions — leaving along the parent's flow, entering along the line into the child. The bend
   * therefore depends on the anchor positions: near-straight when those align with the chord,
   * bowing when they don't (fanned siblings, dragged nodes), instead of a fixed perpendicular bow.
   */
  private fun wire(
      g: GuiGraphicsExtractor,
      ox: Float,
      oy: Float,
      ex: Float,
      ey: Float,
      lvx: Float,
      lvy: Float,
      etx: Float,
      ety: Float,
      color: Int,
  ) {
    val len = hypot(ex - ox, ey - oy)
    if (len < 1e-3f) return
    val h = (WIRE_HANDLE * len).coerceAtMost(WIRE_HANDLE_MAX)
    CanvasRenderer.bezierDashed(
        g,
        ox,
        oy,
        ox + lvx * h,
        oy + lvy * h,
        ex - etx * h,
        ey - ety * h,
        ex,
        ey,
        color,
    )
  }

  // ── pass 2: circles / labels (on top) ──────────────────────────────────────

  private fun drawCircles(
      g: GuiGraphicsExtractor,
      layout: EditorLayout,
      node: Node,
      t: Float,
      diag: EditorDiagnostics,
  ) {
    if (node is RootNode) {
      drawRootShape(g, layout, node, t, diag)
      node.glyphs.forEach { eff ->
        eff.inputs.forEach { it.child?.let { c -> drawCircles(g, layout, c, t, diag) } }
      }
      node.triangle?.inputs?.forEach { it.child?.let { c -> drawCircles(g, layout, c, t, diag) } }
    } else {
      drawNodeShape(g, layout, node, t, diag)
      node.head?.inputs?.forEach { it.child?.let { c -> drawCircles(g, layout, c, t, diag) } }
    }
  }

  private fun drawRootShape(
      g: GuiGraphicsExtractor,
      layout: EditorLayout,
      root: RootNode,
      t: Float,
      diag: EditorDiagnostics,
  ) {
    val p = layout.pos(root)
    val innerR = EditorLayout.ROOT_R
    val outerR = innerR + EditorLayout.GAP_W

    CanvasRenderer.ring(g, p.x, p.y, innerR, INK, 1f, 72, t, 1.3f, seed(root))
    // §9c: outer-arc opening at lower-left — filled the long way round, leaving a gap centred on
    // GAP_CENTER.
    val gapDeg = Math.toDegrees(GAP_CENTER.toDouble())
    if (root.outerClosed)
        CanvasRenderer.ring(g, p.x, p.y, outerR, FAINT, 1f, 80, t, 1.8f, seed(root) + 9f)
    else
        CanvasRenderer.arc(
            g,
            p.x,
            p.y,
            outerR,
            rad(gapDeg - GAP_HALF_DEG),
            rad(gapDeg + GAP_HALF_DEG - 360.0),
            if (diag.ready) READY else FAINT,
            1f,
            80,
            t,
            1.8f,
            seed(root) + 9f,
        )

    // Root gap (embed slot): embed + activation as separate forms, spread across the opening (the
    // unfilled span of the outer arc, now lower-left); a faint marker when both are empty.
    val bandR = (innerR + outerR) / 2f
    val gapGlyphs = listOfNotNull(root.embed?.id, root.activation)
    if (gapGlyphs.isEmpty()) {
      CanvasRenderer.ring(
          g,
          p.x + bandR * cos(GAP_CENTER),
          p.y + bandR * sin(GAP_CENTER),
          7f,
          GHOST,
          1f,
          20,
          t,
          0.6f,
          seed(root) + 6f,
      )
    } else {
      val n = gapGlyphs.size
      gapGlyphs.forEachIndexed { i, gid ->
        val a = GAP_CENTER + if (n == 1) 0f else GAP_HALF_ARC * (2f * i / (n - 1) - 1f)
        glyph(g, p.x + bandR * cos(a), p.y + bandR * sin(a), gid, GLYPH_RING)
      }
    }

    // Inner ordered effect list on a ring, clockwise from top (root always shows its target
    // triangle).
    effectPositions(layout, root).forEach { (eff, a) -> glyph(g, a.x, a.y, eff.id, GLYPH_RING) }

    // Triangle is a permanent, centred working area; red while its required target is empty (§8c).
    val triColor = if (root in diag.missingSubjects) WARN else ACCENT
    CanvasRenderer.triangle(
        g,
        p.x,
        p.y,
        EditorLayout.TRI_ROOT,
        0f,
        triColor,
        1f,
        t,
        0.8f,
        seed(root) + 3f,
    )
    root.triangle?.let {
      glyph(g, p.x, p.y, it.id, EditorLayout.TRI_ROOT * TRI_GLYPH_FIT, fitDiagonal = true)
    }
  }

  private fun drawNodeShape(
      g: GuiGraphicsExtractor,
      layout: EditorLayout,
      node: Node,
      t: Float,
      diag: EditorDiagnostics,
  ) {
    val p = layout.pos(node)
    CanvasRenderer.ring(g, p.x, p.y, layout.radiusOf(node), INK, 1f, 56, t, 1.0f, seed(node))

    // Head glyph: centred when the node has no subject triangle, else on the ring at top (clears
    // it).
    val (hx, hy) = contentPos(p.x, p.y, EditorLayout.RING_NODE, 0, 1, node.needsSubject)
    val head = node.head
    if (head != null) glyph(g, hx, hy, head.id, if (node.needsSubject) GLYPH_RING else GLYPH_HEAD)
    else label(g, hx, hy, "?")

    if (node.needsSubject) {
      val triColor = if (node in diag.missingSubjects) WARN else ACCENT
      CanvasRenderer.triangle(
          g,
          p.x,
          p.y,
          EditorLayout.TRI_NODE,
          0f,
          triColor,
          1f,
          t,
          0.6f,
          seed(node) + 3f,
      )
      node.triangle?.let {
        glyph(g, p.x, p.y, it.id, EditorLayout.TRI_NODE * TRI_GLYPH_FIT, fitDiagonal = true)
      }
    }
  }

  // ── helpers ──────────────────────────────────────────────────────────────

  /**
   * Each root effect glyph paired with its anchor (clockwise from top), from the layout's geometry.
   */
  private fun effectPositions(layout: EditorLayout, root: RootNode) =
      layout.pos(root).let { p ->
        root.glyphs.mapIndexed { i, eff -> eff to layout.effectAnchor(root, p, i) }
      }

  /**
   * Placement rule: lone glyph + no triangle → centred; else evenly on a ring, clockwise from top.
   */
  private fun contentPos(
      cx: Float,
      cy: Float,
      radius: Float,
      i: Int,
      n: Int,
      hasTriangle: Boolean,
  ): Pair<Float, Float> {
    if (n == 1 && !hasTriangle) return cx to cy
    val a = TOP + (2f * PI.toFloat()) * i / n
    return (cx + radius * cos(a)) to (cy + radius * sin(a))
  }

  private fun unit(ax: Float, ay: Float, bx: Float, by: Float): Pair<Float, Float> {
    val dx = bx - ax
    val dy = by - ay
    val len = hypot(dx, dy).coerceAtLeast(1e-3f)
    return dx / len to dy / len
  }

  private fun seed(node: Node): Float = (System.identityHashCode(node) % 1000) / 7f

  private fun short(id: String): String = id.substringAfter(':')

  private fun label(g: GuiGraphicsExtractor, cx: Float, cy: Float, text: String) {
    g.textRenderer()
        .accept(TextAlignment.CENTER, cx.toInt(), (cy - 4f).toInt(), Component.literal(text))
  }

  /**
   * A committed glyph (T3.4): its canonical drawing form, centred on [cx],[cy] and scaled —
   * independent of the capture grid/camera ("not attached to grid"). Default scaling makes the
   * bbox's larger side span 2·[displayR]; with [fitDiagonal] the bbox *diagonal* spans 2·[displayR]
   * instead, so the whole box fits inside a circle of radius [displayR] — used to keep a triangle's
   * target glyph inside the incircle (§9a). Form space is y-up, screen is y-down, so y is flipped.
   * The stroke is a thin disc-stamp brush along the form's grid polyline — clean round joints/caps,
   * no smoothing, so the shape stays true (§9d). A closed form (loop) stamps its closing segment
   * too. Formless glyphs (`val_1`/`val_10`/`if_*`) fall back to the text label.
   */
  private fun glyph(
      g: GuiGraphicsExtractor,
      cx: Float,
      cy: Float,
      id: String,
      displayR: Float,
      fitDiagonal: Boolean = false,
  ) {
    val form = GlyphForms.formOf(id) ?: return label(g, cx, cy, short(id))
    val cells = form.cells()
    val minX = cells.minOf { it.x }
    val maxX = cells.maxOf { it.x }
    val minY = cells.minOf { it.y }
    val maxY = cells.maxOf { it.y }
    val w = (maxX - minX).toFloat()
    val h = (maxY - minY).toFloat()
    val span = if (fitDiagonal) hypot(w, h) else maxOf(w, h)
    val s = 2f * displayR / span.coerceAtLeast(1f)
    val bx = (minX + maxX) / 2f
    val by = (minY + maxY) / 2f
    val pts = cells.map { (cx + (it.x - bx) * s) to (cy - (it.y - by) * s) }
    CanvasRenderer.brush(
        g,
        pts,
        GLYPH_STROKE_R,
        INK,
        closed = pts.size > 1 && pts.first() == pts.last(),
    )
  }

  private fun rad(deg: Double): Float = (deg * PI / 180.0).toFloat()
}
