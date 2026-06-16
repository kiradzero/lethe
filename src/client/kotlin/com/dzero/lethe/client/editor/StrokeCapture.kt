package com.dzero.lethe.client.editor

import com.dzero.lethe.client.render.Zappy
import com.dzero.lethe.client.render.ZappyElement
import com.dzero.lethe.client.render.ZappyMesh
import com.dzero.lethe.spell.editor.GlyphInstance
import com.dzero.lethe.spell.glyph.GlyphDef
import com.dzero.lethe.spell.glyph.GlyphForm
import com.dzero.lethe.spell.glyph.GlyphForms
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.ir.SigilNode
import kotlin.math.roundToInt
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.network.chat.Component
import org.joml.Matrix3x2f
import org.slf4j.LoggerFactory

/**
 * Glyph-stroke capture (T3.2c/T3.3): the user draws on the grid ([StrokePad] builds the [GlyphForm]),
 * this matches it ([GlyphForms.match]) and — if the role fits the target region — places the glyph and
 * flies it in. Owns the stroke's target region and the fading recognition message; the stroke geometry,
 * tones and live render live in the shared [StrokePad]. The Screen routes [begin]/[append]/[finish]/
 * [draw] here and reads [active].
 *
 * Seam: [place] mutates the tree and returns the new instance (the Screen's model mutator);
 * [revalidate] recomputes diagnostics/metrics; [isDigit] only shapes the feedback text.
 */
class StrokeCapture(
    private val camera: Camera,
    private val place: (DropTarget, GlyphDef) -> GlyphInstance?,
    private val revalidate: () -> Unit,
    private val isDigit: (String) -> Boolean,
    private val readSubtree: () -> SigilNode?,
) {
  private val log = LoggerFactory.getLogger("LetheGlyphForm")

  private val pad = StrokePad()
  private var strokeTarget: DropTarget? = null

  // Recognition feedback (T3.3): a short message at the stroke's end, lerping to the backdrop over ~1s.
  private class Feedback(val text: String, val rgb: Int, val gi: Int, val gj: Int, val expiry: Long)

  private var feedback: Feedback? = null
  private val FEEDBACK_MS = 1000L
  private val BG_RGB = EditorTheme.FEEDBACK_BG
  private val FB_OK = EditorTheme.FEEDBACK_OK
  private val FB_ROLE = EditorTheme.FEEDBACK_ROLE
  private val FB_MISS = EditorTheme.FEEDBACK_MISS

  /** Whether a glyph stroke is in progress (drag/release routing). */
  val active: Boolean
    get() = strokeTarget != null

  /** Begin a stroke anchored at the grid node nearest the click, bound to [target]. */
  fun begin(wx: Float, wy: Float, target: DropTarget) {
    pad.begin(wx, wy)
    strokeTarget = target
  }

  /** Extend the stroke to the cursor (drag). */
  fun append(wx: Float, wy: Float) = pad.append(wx, wy)

  /** End the stroke: match + commit, then clear the target. */
  fun finish() {
    val built = pad.finish()
    val target = strokeTarget
    strokeTarget = null
    if (built != null && target != null) commitStroke(built.form, built.anchor, built.centroid, target)
  }

  /**
   * Match the drawn [form]; place its glyph if the role fits the stroke's [target] region, else report
   * why (T3.3). On a successful placement, seed the recognized-glyph fly-in from the drawn centre [from].
   */
  private fun commitStroke(form: GlyphForm, anchor: Pair<Int, Int>, from: EditorLayout.P, target: DropTarget) {
    val def = GlyphForms.match(form)?.let { GlyphRegistry.getById(it) }
    // Dev aid (glyph authoring): log the drawn 0x0–0xf move sequence and what it matched.
    log.info("drawn form: \"{}\" ({} moves) -> {}", form.code, form.code.length, def?.id ?: "no match")
    val (text, rgb) =
        when {
          def == null -> "unrecognized" to FB_MISS
          def.role !in target.acceptedRoles -> "${shortId(def.id)} can't go here" to FB_ROLE
          target is DropTarget.NumberCircle && !isDigit(def.id) ->
              "${shortId(def.id)} isn't a digit" to FB_ROLE
          def.id == GlyphRegistry.GAMBIT.id &&
              target !is DropTarget.ValueSlot &&
              target !is DropTarget.IfCircle ->
              "gambit only fills a value slot" to FB_ROLE
          def.id == GlyphRegistry.READ_RUNIC_TABLET.id && target !is DropTarget.ValueSlot ->
              "tablet fills a value slot" to FB_ROLE
          def.id == GlyphRegistry.READ_RUNIC_TABLET.id && readSubtree() == null ->
              "no recorded tablet" to FB_MISS
          else -> {
            val placed = place(target, def)
            revalidate()
            placed?.let { EditorRenderer.flyIn(it, from.x, from.y) }
            val label = if (def.id == GlyphRegistry.READ_RUNIC_TABLET.id) "recorded subtree" else shortId(def.id)
            "+$label" to FB_OK
          }
        }
    feedback = Feedback(text, rgb, anchor.first, anchor.second, System.currentTimeMillis() + FEEDBACK_MS)
  }

  /** The live stroke (shared) plus the fading recognition message at the last stroke end. */
  fun draw(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, t: Float) {
    pad.drawLive(g, camera, mouseX, mouseY, t)
    val f = feedback ?: return
    val remain = f.expiry - System.currentTimeMillis()
    if (remain <= 0) {
      feedback = null
      return
    }
    val color = lerpRgb(BG_RGB, f.rgb, (remain.toFloat() / FEEDBACK_MS).coerceIn(0f, 1f))
    val sx = camera.toScreenX(f.gi * GridRenderer.SPACING).roundToInt()
    val sy = camera.toScreenY(f.gj * GridRenderer.SPACING).roundToInt()
    g.textRenderer()
        .accept(TextAlignment.CENTER, sx, sy - 12, Component.literal(f.text).withColor(color))
  }

  /** Linear RGB interpolation [from]→[to] at fraction [t] (no alpha; text colour is 24-bit). */
  private fun lerpRgb(from: Int, to: Int, t: Float): Int {
    fun ch(shift: Int): Int {
      val a = (from shr shift) and 0xFF
      val b = (to shr shift) and 0xFF
      return (a + (b - a) * t).roundToInt().coerceIn(0, 255)
    }
    return (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
  }

  companion object {
    // Live zappy stroke widths (screen space; the stroke is zoomed-in). Shared with [StrokePad] and the
    // tracer below; the ink itself is EditorTheme.STROKE.
    const val STROKE_W_OUTER = 3f
    const val STROKE_W_INNER = 1.2f
    const val STROKE_VARIANCE = 0.6f // gentle wobble so it still tracks the hand (item 1)

    /**
     * One-segment screen-space tracer (commit chord, gambit wiring): a zappy double-line from
     * ([sx],[sy]) to the cursor with a glow spot at the start, in the live-stroke widths.
     */
    fun drawTracer(
        g: GuiGraphicsExtractor, sx: Float, sy: Float, mx: Float, my: Float,
        t: Float, seed: Double, col: Int,
    ) {
      val mesh = ZappyMesh()
      val bare = floatArrayOf(sx, sy, mx, my)
      val pts = Zappy.makeZappy(bare, variance = STROKE_VARIANCE, seed = seed, time = t)
      Zappy.drawLineSeq(mesh, pts, STROKE_W_OUTER, col)
      Zappy.drawLineSeq(mesh, pts, STROKE_W_INNER, Zappy.screen(col))
      Zappy.drawSpot(mesh, sx, sy, STROKE_W_OUTER * 0.6f, Zappy.dodge(col))
      g.guiRenderState.addGuiElement(
          ZappyElement(
              mesh.verts(),
              mesh.colors(),
              Matrix3x2f(g.pose()),
              ScreenRectangle(0, 0, g.guiWidth(), g.guiHeight()),
              null,
          )
      )
    }
  }
}
