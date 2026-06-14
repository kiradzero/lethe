package com.dzero.lethe.client.book

import com.dzero.lethe.client.render.Zappy
import com.dzero.lethe.client.render.ZappyElement
import com.dzero.lethe.client.render.ZappyMesh
import com.dzero.lethe.spell.glyph.GlyphForm
import com.dzero.lethe.spell.glyph.GlyphForms
import kotlin.math.hypot
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.network.chat.Component
import org.joml.Matrix3x2f

/**
 * Animated lexicon picture of a single glyph (S6), Hexcasting-style: the whole stroke is always
 * drawn **faint**; an **accent** pen-hexagon walks the path lighting each segment it passes; on
 * reaching the end it holds, then the lit colour **fades back to faint** before the next pass. Drawn
 * as straight segments (not the editor's per-frame zappy wobble) so the accent layer registers
 * exactly over the faint base. Formless glyphs (`single`, `get_entity_health`,
 * `get_entity_max_health`) fall back to a centred text label.
 */
object GlyphPicture {
  private const val INSET = 8f // margin inside the working rect, so the stroke never kisses the frame
  private const val PER_SEG = 0.22f // seconds for the pen to cross one move
  private const val MIN_TRACE = 1.1f // floor on total trace time, so few-segment glyphs aren't instant
  private const val HOLD = 1.0f // fully-lit rest once the pen reaches the end
  private const val FADE = 0.6f // lit → faint fade after the hold
  private const val REST = 0.5f // fully-faint pause before the next pass

  private const val LINE_W = 2.0f
  private const val SPOT_R = 1.3f
  private const val PEN_R = 3.2f

  /** [x],[y],[w],[h] is the working area (already inside the frame's border). A registered glyph that
   *  has no drawn form (the formless few) falls back to a centred text label. */
  fun render(g: GuiGraphicsExtractor, x: Int, y: Int, w: Int, h: Int, glyphId: String, time: Float) {
    val form = GlyphForms.formOf(glyphId)
    if (form == null) {
      g.textRenderer()
          .accept(
              TextAlignment.CENTER,
              x + w / 2,
              y + h / 2,
              Component.literal(glyphId.substringAfter(':')).withColor(BookTheme.INK_DIM).withoutShadow(),
          )
      return
    }
    render(g, x, y, w, h, form, time)
  }

  /** Fit a form's cells into the working rect → a bare interleaved x,y polyline (y-up → screen y-down). */
  private fun fitBare(form: GlyphForm, x: Int, y: Int, w: Int, h: Int): FloatArray {
    val cells = form.cells()
    var minX = cells[0].x; var maxX = minX; var minY = cells[0].y; var maxY = minY
    for (c in cells) {
      if (c.x < minX) minX = c.x; if (c.x > maxX) maxX = c.x
      if (c.y < minY) minY = c.y; if (c.y > maxY) maxY = c.y
    }
    val spanX = (maxX - minX).coerceAtLeast(1)
    val spanY = (maxY - minY).coerceAtLeast(1)
    val avail = minOf((w - 2 * INSET) / spanX, (h - 2 * INSET) / spanY)
    val cx = x + w / 2f
    val cy = y + h / 2f
    val bx = (minX + maxX) / 2f
    val by = (minY + maxY) / 2f
    val bare = FloatArray(cells.size * 2)
    cells.forEachIndexed { i, c ->
      bare[i * 2] = cx + (c.x - bx) * avail
      bare[i * 2 + 1] = cy - (c.y - by) * avail // form is y-up, screen y-down
    }
    return bare
  }

  // ── editor-style wobbly stroke (for the Runic Tablet) ──────────────────────────
  private const val WOBBLY_W_OUTER = 2.2f
  private const val WOBBLY_W_INNER = 1.0f
  private const val WOBBLY_SPOT_R = 1.5f
  private val WOBBLY_STROKE = 0xFFC8CCE0.toInt() // light, for the dark slate

  /**
   * Draw [form] as the editor's animated zappy double line — a [Zappy.makeZappy]-wobbled polyline drawn
   * dark-outer + light-inner with hexagon spots at the (un-wobbled) nodes. No faint guide base, no frame
   * (cf. the lexicon [render]). [clip] bounds the mesh so it can be scrolled under a frame. [seed] picks
   * the noise lane so different glyphs wobble distinctly.
   */
  fun renderWobbly(g: GuiGraphicsExtractor, x: Int, y: Int, w: Int, h: Int, form: GlyphForm, time: Float, seed: Double, clip: ScreenRectangle) {
    val bare = fitBare(form, x, y, w, h)
    if (bare.size < 4) return
    val pts = Zappy.makeZappy(bare, variance = 1.1f, seed = seed, time = time)
    val mesh = ZappyMesh()
    Zappy.drawLineSeq(mesh, pts, WOBBLY_W_OUTER, WOBBLY_STROKE)
    Zappy.drawLineSeq(mesh, pts, WOBBLY_W_INNER, Zappy.screen(WOBBLY_STROKE))
    val spot = Zappy.dodge(WOBBLY_STROKE)
    var i = 0
    while (i < bare.size) { Zappy.drawSpot(mesh, bare[i], bare[i + 1], WOBBLY_SPOT_R, spot); i += 2 }
    g.guiRenderState.addGuiElement(ZappyElement(mesh.verts(), mesh.colors(), Matrix3x2f(g.pose()), clip, clip))
  }

  /** Trace an explicit [form] — for user glyphs (macros), whose forms aren't in [GlyphForms]. */
  fun render(g: GuiGraphicsExtractor, x: Int, y: Int, w: Int, h: Int, form: GlyphForm, time: Float) {

    // Fit the cells upright into the working rect (uniform scale, y-up → screen y-down).
    val bare = fitBare(form, x, y, w, h)
    val nSeg = bare.size / 2 - 1
    if (nSeg <= 0) return

    // Segment lengths in screen space: the pen is paced by *arc length*, not move count, so a long
    // king/knight move no longer races past an orthogonal one (constant visual speed).
    val segLen = FloatArray(nSeg)
    var total = 0f
    for (i in 0 until nSeg) {
      val l = hypot(bare[(i + 1) * 2] - bare[i * 2], bare[(i + 1) * 2 + 1] - bare[i * 2 + 1])
      segLen[i] = l; total += l
    }

    // Timeline: trace → hold (full accent) → fade (accent→faint) → rest (faint). Trace spans a fixed
    // time (floored by MIN_TRACE) so short glyphs don't flash by; `progress` is the fraction of the
    // path *length* the pen has covered.
    val traceT = (nSeg * PER_SEG).coerceAtLeast(MIN_TRACE)
    val cycle = traceT + HOLD + FADE + REST
    val phase = time % cycle
    val tracing = phase < traceT
    var accent = BookTheme.GLYPH_ACCENT
    val progress: Float =
        when {
          tracing -> (phase / traceT).coerceIn(0f, 1f)
          phase < traceT + HOLD -> 1f
          phase < traceT + HOLD + FADE -> {
            accent = lerpArgb(BookTheme.GLYPH_ACCENT, BookTheme.GLYPH_FAINT, (phase - traceT - HOLD) / FADE)
            1f
          }
          else -> 0f
        }

    val mesh = ZappyMesh()
    // Faint base: the whole stroke + a dot at every vertex.
    Zappy.drawLineSeq(mesh, bare, LINE_W, BookTheme.GLYPH_FAINT)
    var v = 0
    while (v < bare.size) {
      Zappy.drawSpot(mesh, bare[v], bare[v + 1], SPOT_R, BookTheme.GLYPH_FAINT)
      v += 2
    }

    // Accent layer: the path up to `dist` along its length, drawn over the faint base.
    if (progress > 0f) {
      val dist = progress * total
      val lit = FloatArray((nSeg + 2) * 2) // start + ≤nSeg vertices + a partial tip
      var pc = 0
      lit[pc++] = bare[0]; lit[pc++] = bare[1]
      var passed = 0 // fully-lit segments → vertices to spot in accent
      var penX = bare[0]; var penY = bare[1]
      var acc = 0f
      for (i in 0 until nSeg) {
        val l = segLen[i]
        if (acc + l <= dist + 1e-3f) {
          penX = bare[(i + 1) * 2]; penY = bare[(i + 1) * 2 + 1]
          lit[pc++] = penX; lit[pc++] = penY
          acc += l; passed = i + 1
        } else {
          val frac = if (l > 1e-4f) ((dist - acc) / l).coerceIn(0f, 1f) else 0f
          penX = bare[i * 2] + (bare[(i + 1) * 2] - bare[i * 2]) * frac
          penY = bare[i * 2 + 1] + (bare[(i + 1) * 2 + 1] - bare[i * 2 + 1]) * frac
          lit[pc++] = penX; lit[pc++] = penY
          break
        }
      }
      if (pc >= 4) Zappy.drawLineSeq(mesh, lit.copyOf(pc), LINE_W, accent)
      for (i in 0..passed) Zappy.drawSpot(mesh, bare[i * 2], bare[i * 2 + 1], SPOT_R, accent)
      if (tracing) Zappy.drawSpot(mesh, penX, penY, PEN_R, BookTheme.GLYPH_PEN)
    }

    val clip = ScreenRectangle(x, y, w, h)
    g.guiRenderState.addGuiElement(ZappyElement(mesh.verts(), mesh.colors(), Matrix3x2f(g.pose()), clip, clip))
  }

  private fun lerpArgb(a: Int, b: Int, t: Float): Int {
    val u = 1f - t
    fun ch(sh: Int) = (((a ushr sh) and 0xFF) * u + ((b ushr sh) and 0xFF) * t).toInt() and 0xFF
    return (ch(24) shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
  }
}
