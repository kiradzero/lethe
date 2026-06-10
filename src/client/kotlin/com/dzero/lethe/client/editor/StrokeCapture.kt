package com.dzero.lethe.client.editor

import com.dzero.lethe.client.render.Zappy
import com.dzero.lethe.client.render.ZappyElement
import com.dzero.lethe.client.render.ZappyMesh
import com.dzero.lethe.spell.editor.GlyphInstance
import com.dzero.lethe.spell.glyph.GlyphDef
import com.dzero.lethe.spell.glyph.GlyphForm
import com.dzero.lethe.spell.glyph.GlyphForms
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.sound.GlyphTone
import com.dzero.lethe.spell.sound.ModSounds
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.network.chat.Component
import org.joml.Matrix3x2f
import org.slf4j.LoggerFactory

/**
 * Glyph-stroke capture (T3.2c/T3.3): zoomed-in LMB-drag snaps to 16-neighbour grid moves, builds a
 * [GlyphForm], matches it ([GlyphForms.match]) and — if the role fits the target region — places the
 * glyph and flies it in. Owns the in-progress stroke geometry, the per-snap generative tones (sound
 * system), and the fading recognition message. The Screen routes [begin]/[append]/[finish]/[draw]
 * here and reads [active].
 *
 * Seam: [place] mutates the tree and returns the new instance (the Screen's model mutator);
 * [revalidate] recomputes diagnostics/metrics; [isDigit] only shapes the feedback text.
 */
class StrokeCapture(
    private val camera: Camera,
    private val place: (DropTarget, GlyphDef) -> GlyphInstance?,
    private val revalidate: () -> Unit,
    private val isDigit: (String) -> Boolean,
) {
  private val log = LoggerFactory.getLogger("LetheGlyphForm")

  // Grid cells (gi,gj, y-down) of the stroke being drawn, the edges already drawn, and its target region.
  private val strokeCells = mutableListOf<Pair<Int, Int>>()
  private val drawnEdges = mutableSetOf<Pair<Pair<Int, Int>, Pair<Int, Int>>>()
  private var strokeTarget: DropTarget? = null
  private val snapR = GridRenderer.SPACING * 0.32f // tight dead zones so knight moves register
  private val maxStrokeCells = 64 // cap to stop cyclic junk strokes (e.g. 136136…)

  // Recognition feedback (T3.3): a short message at the stroke's end, lerping to the backdrop over ~1s.
  private class Feedback(val text: String, val rgb: Int, val gi: Int, val gj: Int, val expiry: Long)

  private var feedback: Feedback? = null
  private val FEEDBACK_MS = 1000L
  private val BG_RGB = EditorTheme.FEEDBACK_BG
  private val FB_OK = EditorTheme.FEEDBACK_OK
  private val FB_ROLE = EditorTheme.FEEDBACK_ROLE
  private val FB_MISS = EditorTheme.FEEDBACK_MISS

  // Key-drift (sound system): rotates the scale; advanced once per completed stroke.
  private var toneRoot = 0

  /** Whether a glyph stroke is in progress (drag/release routing). */
  val active: Boolean
    get() = strokeTarget != null

  /** Begin a stroke anchored at the grid node nearest the click, bound to [target]. */
  fun begin(wx: Float, wy: Float, target: DropTarget) {
    startStroke(wx, wy)
    strokeTarget = target
  }

  /** Extend the stroke to the cursor (drag). */
  fun append(wx: Float, wy: Float) = appendStroke(wx, wy)

  /** End the stroke: match + commit, then clear the target. */
  fun finish() {
    finalizeStroke()
    strokeTarget = null
  }

  /** Nearest grid node (gi,gj; y-down world) to a world point. */
  private fun nearestNode(wx: Float, wy: Float): Pair<Int, Int> =
      (wx / GridRenderer.SPACING).roundToInt() to (wy / GridRenderer.SPACING).roundToInt()

  /** Begin a stroke anchored at the grid node nearest the click. */
  private fun startStroke(wx: Float, wy: Float) {
    strokeCells.clear()
    drawnEdges.clear()
    strokeCells += nearestNode(wx, wy)
    playTone(GlyphTone.start(toneRoot)) // opening tonic on the start dot, in the current key
  }

  /** Append the cursor's grid node to the stroke when it's a snapped, valid 16-neighbour step. */
  private fun appendStroke(wx: Float, wy: Float) {
    val node = nearestNode(wx, wy)
    val last = strokeCells.last()
    if (node == last) return
    if (
        hypot(wx - node.first * GridRenderer.SPACING, wy - node.second * GridRenderer.SPACING) >
            snapR
    )
        return
    // Backtrack onto the previous node = undo the last move (kills 4040… and lets you correct).
    if (strokeCells.size >= 2 && node == strokeCells[strokeCells.size - 2]) {
      strokeCells.removeAt(strokeCells.size - 1)
      drawnEdges.remove(edgeOf(node, last))
      playTone(GlyphTone.start(toneRoot), volume = 0.12f) // soft low tone on backtrack/undo
      return
    }
    if (strokeCells.size > maxStrokeCells) return
    // form delta is y-up, so flip the y step.
    val dir = GlyphForm.moveIndex(node.first - last.first, -(node.second - last.second)) ?: return
    // Each line may be drawn once (revisiting a node is fine, retracing an edge isn't) — kills
    // 35713571….
    val edge = edgeOf(last, node)
    if (edge in drawnEdges) return
    drawnEdges += edge
    strokeCells += node
    // per-snap tone (sound system): direction → degree, radius from origin → register
    val origin = strokeCells.first()
    val radius = hypot((node.first - origin.first).toDouble(), (node.second - origin.second).toDouble())
    playTone(GlyphTone.note(dir, radius, toneRoot))
  }

  private fun playTone(tone: GlyphTone.Note, volume: Float = 0.25f) {
    val v = volume * (0.9f + Random.nextFloat() * 0.2f) // ±10% humanization so repeats aren't mechanical
    Minecraft.getInstance()
        .soundManager
        .play(SimpleSoundInstance.forUI(ModSounds.ADD_SEGMENT, tone.pitch, v))
  }

  /** Canonical (order-independent) key for the undirected segment between two grid nodes. */
  private fun edgeOf(a: Pair<Int, Int>, b: Pair<Int, Int>): Pair<Pair<Int, Int>, Pair<Int, Int>> =
      if (a.first < b.first || (a.first == b.first && a.second <= b.second)) a to b else b to a

  private fun finalizeStroke() {
    val anchor = strokeCells.lastOrNull()
    val form =
        if (strokeCells.size >= 2)
            GlyphForm(
                (1 until strokeCells.size).map { i ->
                  val (px, py) = strokeCells[i - 1]
                  val (cx, cy) = strokeCells[i]
                  GlyphForm.moveIndex(cx - px, -(cy - py))!! // every appended step was validated
                }
            )
        else null
    val from = strokeCentroidWorld() // drawn pose centre (world), for the fly-in — before clearing
    strokeCells.clear()
    drawnEdges.clear()
    // Key-drift: step by 2 (coprime with 5) so each new stroke lands in a different rotation.
    toneRoot = (toneRoot + 2) % GlyphTone.PENTATONIC.size
    if (form != null && anchor != null) commitStroke(form, anchor, from)
  }

  /** World-space centroid of the current stroke cells (the fly-in's from-position). */
  private fun strokeCentroidWorld(): EditorLayout.P {
    var sx = 0f
    var sy = 0f
    strokeCells.forEach { (gi, gj) ->
      sx += gi * GridRenderer.SPACING
      sy += gj * GridRenderer.SPACING
    }
    val n = strokeCells.size.coerceAtLeast(1)
    return EditorLayout.P(sx / n, sy / n)
  }

  /**
   * Match the drawn [form]; place its glyph if the role fits the stroke's region, else report why
   * (T3.3). On a successful placement, seed the recognized-glyph fly-in from the drawn centre
   * [from] (S4).
   */
  private fun commitStroke(form: GlyphForm, anchor: Pair<Int, Int>, from: EditorLayout.P) {
    val target = strokeTarget ?: return
    val def = GlyphForms.match(form)?.let { GlyphRegistry.getById(it) }
    // Dev aid (glyph authoring): log the drawn 0x0–0xf move sequence and what it matched.
    log.info("drawn form: \"{}\" ({} moves) -> {}", form.code, form.code.length, def?.id ?: "no match")
    val (text, rgb) =
        when {
          def == null -> "unrecognized" to FB_MISS
          def.role !in target.acceptedRoles -> "${shortId(def.id)} can't go here" to FB_ROLE
          target is DropTarget.NumberCircle && !isDigit(def.id) ->
              "${shortId(def.id)} isn't a digit" to FB_ROLE
          def.id == GlyphRegistry.GAMBIT.id && target !is DropTarget.ValueSlot ->
              "gambit only fills a value slot" to FB_ROLE
          else -> {
            val placed = place(target, def)
            revalidate()
            placed?.let { EditorRenderer.flyIn(it, from.x, from.y) }
            "+${shortId(def.id)}" to FB_OK
          }
        }
    feedback =
        Feedback(text, rgb, anchor.first, anchor.second, System.currentTimeMillis() + FEEDBACK_MS)
  }

  /**
   * In-progress stroke as a gentle zappy double-line (item 1), projected from grid to screen space,
   * plus the rubber-band to the cursor and the fading recognition message at the last stroke end.
   */
  fun draw(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, t: Float) {
    if (strokeCells.isNotEmpty()) {
      // Idea 3: the whole live stroke including the cursor is one continuous gold zappy line (the
      // trailing segment to the cursor is wobbled with the rest, not a separate straight
      // rubber-band).
      val n = strokeCells.size
      val bare = FloatArray((n + 1) * 2)
      strokeCells.forEachIndexed { i, (gi, gj) ->
        bare[i * 2] = camera.toScreenX(gi * GridRenderer.SPACING)
        bare[i * 2 + 1] = camera.toScreenY(gj * GridRenderer.SPACING)
      }
      bare[n * 2] = mouseX.toFloat()
      bare[n * 2 + 1] = mouseY.toFloat()
      val mesh = ZappyMesh()
      val pts = Zappy.makeZappy(bare, variance = STROKE_VARIANCE, seed = 7.0, time = t)
      Zappy.drawLineSeq(mesh, pts, STROKE_W_OUTER, EditorTheme.STROKE)
      Zappy.drawLineSeq(mesh, pts, STROKE_W_INNER, Zappy.screen(EditorTheme.STROKE))
      val spotCol = Zappy.dodge(EditorTheme.STROKE)
      var i = 0
      while (i < n * 2) {
        Zappy.drawSpot(mesh, bare[i], bare[i + 1], STROKE_W_OUTER * 0.6f, spotCol)
        i += 2
      } // spots at snapped nodes only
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
    // Live zappy stroke widths (screen space; the stroke is zoomed-in). Shared with the tracer
    // below; the ink itself is EditorTheme.STROKE.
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
