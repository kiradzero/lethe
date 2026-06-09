package com.dzero.lethe.client.book

import com.dzero.lethe.client.editor.EditorDraft
import com.dzero.lethe.client.render.Zappy
import com.dzero.lethe.client.render.ZappyElement
import com.dzero.lethe.client.render.ZappyMesh
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.SpellLayout
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.navigation.ScreenRectangle
import org.joml.Matrix3x2f

/**
 * Mini-mandala thumbnail of a saved spell (S5): dots for nodes, thin straight lines for edges — a
 * compact, deliberately-approximate read of the spell's shape. Reuses [SpellLayout] for faithful
 * positions, then normalises into the target box. Built from the opaque payload via
 * [EditorDraft.loadSpell] and cached by payload (one selected spell shown at a time).
 */
object SpellThumbnail {
  private var key: String? = null
  private var pts = FloatArray(0) // normalised x,y pairs (dots)
  private var edges = FloatArray(0) // normalised x1,y1,x2,y2 (lines)

  fun render(g: GuiGraphicsExtractor, x: Int, y: Int, w: Int, h: Int, payload: String) {
    build(payload)
    if (pts.isEmpty()) return
    val mesh = ZappyMesh()
    val pad = 5f
    fun mapX(t: Float) = x + pad + t * (w - 2 * pad)
    fun mapY(t: Float) = y + pad + t * (h - 2 * pad)

    var i = 0
    while (i < edges.size) {
      Zappy.drawLineSeq(
          mesh,
          floatArrayOf(mapX(edges[i]), mapY(edges[i + 1]), mapX(edges[i + 2]), mapY(edges[i + 3])),
          1.0f,
          BookTheme.THUMB_EDGE,
      )
      i += 4
    }
    var j = 0
    while (j < pts.size) {
      Zappy.drawSpot(mesh, mapX(pts[j]), mapY(pts[j + 1]), 1.6f, BookTheme.THUMB_DOT)
      j += 2
    }
    val clip = ScreenRectangle(x, y, w, h)
    g.guiRenderState.addGuiElement(ZappyElement(mesh.verts(), mesh.colors(), Matrix3x2f(g.pose()), clip, clip))
  }

  private fun build(payload: String) {
    if (key == payload) return
    key = payload
    val root = RootNode()
    EditorDraft.loadSpell(root, payload)
    if (root.glyphs.isEmpty()) {
      pts = FloatArray(0)
      edges = FloatArray(0)
      return
    }
    val n = root.glyphs.size
    val angles = (0 until n).map { (-PI / 2.0 + 2.0 * PI * it / n).toFloat() }
    val res = SpellLayout.compute(root, 0f, 0f, angles)

    val dots = ArrayList<Float>()
    val lines = ArrayList<Float>()
    dots.add(0f) // root at centre
    dots.add(0f)
    // Effects ride a ring inside the first argument ring; SpellLayout doesn't place them.
    val arg1R = res.nodes.values.filter { it.depth == 2 }.minOfOrNull { it.radius } ?: 30f
    val effR = arg1R * 0.5f
    root.glyphs.forEachIndexed { i, eff ->
      val ex = cos(angles[i]) * effR
      val ey = sin(angles[i]) * effR
      dots.add(ex)
      dots.add(ey)
      lines.add(0f); lines.add(0f); lines.add(ex); lines.add(ey) // root → effect
      eff.inputs.forEach { s ->
        s.child?.let { c -> res.nodes[c]?.let { p -> lines.add(ex); lines.add(ey); lines.add(p.x); lines.add(p.y) } }
      }
    }
    res.nodes.forEach { (node, p) ->
      dots.add(p.x)
      dots.add(p.y)
      node.slots().forEach { s ->
        s.child?.let { c -> res.nodes[c]?.let { cp -> lines.add(p.x); lines.add(p.y); lines.add(cp.x); lines.add(cp.y) } }
      }
    }
    normalize(dots, lines)
  }

  /** Uniform-scale + centre [dots]/[lines] into the unit box (so the mandala isn't distorted). */
  private fun normalize(dots: ArrayList<Float>, lines: ArrayList<Float>) {
    var minX = Float.MAX_VALUE
    var maxX = -Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxY = -Float.MAX_VALUE
    var i = 0
    while (i < dots.size) {
      minX = minOf(minX, dots[i]); maxX = maxOf(maxX, dots[i])
      minY = minOf(minY, dots[i + 1]); maxY = maxOf(maxY, dots[i + 1])
      i += 2
    }
    val cx = (minX + maxX) / 2f
    val cy = (minY + maxY) / 2f
    val span = max(maxX - minX, maxY - minY).coerceAtLeast(1e-3f)
    fun nx(v: Float) = 0.5f + (v - cx) / span
    fun ny(v: Float) = 0.5f + (v - cy) / span
    pts = FloatArray(dots.size) { if (it % 2 == 0) nx(dots[it]) else ny(dots[it]) }
    edges = FloatArray(lines.size) { if (it % 2 == 0) nx(lines[it]) else ny(lines[it]) }
  }
}
