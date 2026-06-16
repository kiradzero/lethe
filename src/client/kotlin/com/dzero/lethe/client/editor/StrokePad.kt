package com.dzero.lethe.client.editor

import com.dzero.lethe.client.render.Zappy
import com.dzero.lethe.client.render.ZappyElement
import com.dzero.lethe.client.render.ZappyMesh
import com.dzero.lethe.config.LetheTunables
import com.dzero.lethe.spell.glyph.GlyphForm
import com.dzero.lethe.spell.sound.EasterEggMelodies
import com.dzero.lethe.spell.sound.GlyphTone
import com.dzero.lethe.spell.sound.ModSounds
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import org.joml.Matrix3x2f

/**
 * Grid-snap stroke building, shared by [StrokeCapture] (glyph placement) and [MacroFormCapture] (a
 * macro's drawn identity). A zoomed-in LMB drag snaps to 16-neighbour grid moves, building a
 * [GlyphForm]; backtracking onto the previous node undoes the last move, and each undirected edge may
 * be drawn once (so cyclic junk like 35713571… can't accumulate). Owns the per-snap generative tones
 * (sound system) and the live zappy-stroke render. Callers route [begin]/[append]/[finish]/[drawLive]
 * here and read [active]; what a completed stroke *means* (place a glyph vs. store a form) is theirs.
 */
class StrokePad {
  // Grid cells (gi,gj, y-down) of the stroke being drawn and the edges already drawn.
  private val strokeCells = mutableListOf<Pair<Int, Int>>()
  private val drawnEdges = mutableSetOf<Pair<Pair<Int, Int>, Pair<Int, Int>>>()
  // Per-move snap dead zone (acceptance radius around a candidate node), as a fraction of grid spacing.
  // King steps snap tight: a stray diagonal step back to the previous node shouldn't read as an erase,
  // and adjacent nodes are close, so precision is cheap. Knight steps snap loose: they're longer reaches
  // the hand undershoots, and the previous node is never knight-distance away, so a wide zone is safe.
  private val snapKing = GridRenderer.SPACING * 0.24f
  private val snapKnight = GridRenderer.SPACING * 0.42f
  private val snapOther = GridRenderer.SPACING * 0.32f // invalid candidates (rejected by moveIndex anyway)
  private val maxStrokeCells = 64 // cap to stop cyclic junk strokes (e.g. 136136…)
  private var drawing = false

  // Key-drift (sound system): rotates the scale; advanced once per completed stroke.
  private var toneRoot = 0

  // Easter egg (sound system): when armed, line N plays melody note N (direction ignored), looped.
  private var eggMelody: FloatArray? = null
  private var eggIndex = 0

  /** A completed stroke's result: the built [form], its [anchor] grid cell, and the drawn pose
   *  [centroid] (world) — the fly-in / feedback origin. */
  class Built(val form: GlyphForm, val anchor: Pair<Int, Int>, val centroid: EditorLayout.P)

  /** Whether a stroke is in progress (drag/release routing). */
  val active: Boolean
    get() = drawing

  /** Begin a stroke anchored at the grid node nearest the click. */
  fun begin(wx: Float, wy: Float) {
    strokeCells.clear()
    drawnEdges.clear()
    strokeCells += nearestNode(wx, wy)
    drawing = true
    // Roll the easter egg; on a hit the per-snap melody replaces the generative tones for this stroke.
    eggMelody = EasterEggMelodies.pick(Random)
    eggIndex = 0
    val egg = eggMelody
    if (egg != null) playTone(GlyphTone.Note(0, egg[eggIndex++ % egg.size]))
    else playTone(GlyphTone.start(toneRoot)) // opening tonic on the start dot, in the current key
  }

  /** Append the cursor's grid node to the stroke when it's a snapped, valid 16-neighbour step. */
  fun append(wx: Float, wy: Float) {
    if (!drawing) return
    val node = nearestNode(wx, wy)
    val last = strokeCells.last()
    if (node == last) return
    val snap = snapRadiusFor(node.first - last.first, node.second - last.second)
    if (hypot(wx - node.first * GridRenderer.SPACING, wy - node.second * GridRenderer.SPACING) > snap) return
    // Backtrack onto the previous node = undo the last move (kills 4040… and lets you correct).
    if (strokeCells.size >= 2 && node == strokeCells[strokeCells.size - 2]) {
      strokeCells.removeAt(strokeCells.size - 1)
      drawnEdges.remove(edgeOf(node, last))
      if (eggMelody != null && eggIndex > 0) eggIndex-- // keep the melody synced with the visible stroke
      playTone(GlyphTone.start(toneRoot), volume = 0.12f) // soft low tone on backtrack/undo
      return
    }
    if (strokeCells.size > maxStrokeCells) return
    // form delta is y-up, so flip the y step.
    val dir = GlyphForm.moveIndex(node.first - last.first, -(node.second - last.second)) ?: return
    // Each line may be drawn once (revisiting a node is fine, retracing an edge isn't) — kills 35713571….
    val edge = edgeOf(last, node)
    if (edge in drawnEdges) return
    drawnEdges += edge
    strokeCells += node
    val egg = eggMelody
    if (egg != null) {
      // Easter egg: Nth line plays Nth melody note, direction ignored, looped on overrun.
      playTone(GlyphTone.Note(0, egg[eggIndex++ % egg.size]))
      return
    }
    // per-snap tone (sound system): direction → degree, radius from origin → register
    val origin = strokeCells.first()
    val radius = hypot((node.first - origin.first).toDouble(), (node.second - origin.second).toDouble())
    playTone(GlyphTone.note(dir, radius, toneRoot))
  }

  /**
   * End the stroke: build the [GlyphForm] from the snapped moves (null if < 2 nodes), advance the key
   * drift, and clear. Returns the [Built] result, or null if nothing usable was drawn.
   */
  fun finish(): Built? {
    val anchor = strokeCells.lastOrNull()
    val form =
        if (strokeCells.size >= 2)
            GlyphForm(
                (1 until strokeCells.size).map { i ->
                  val (px, py) = strokeCells[i - 1]
                  val (cx, cy) = strokeCells[i]
                  GlyphForm.moveIndex(cx - px, -(cy - py))!! // every appended step was validated
                })
        else null
    val centroid = centroidWorld() // drawn pose centre (world), before clearing
    strokeCells.clear()
    drawnEdges.clear()
    drawing = false
    eggMelody = null // disarm; next stroke re-rolls
    // Key-drift: step by 2 (coprime with 5) so each new stroke lands in a different rotation.
    toneRoot = (toneRoot + 2) % GlyphTone.PENTATONIC.size
    return if (form != null && anchor != null) Built(form, anchor, centroid) else null
  }

  /** Acceptance dead-zone radius for a candidate step ([dx],[dy] in grid cells): tight for a king step
   *  (chebyshev 1), loose for a knight step ({1,2}); a fallback for anything else (later rejected). */
  private fun snapRadiusFor(dx: Int, dy: Int): Float {
    val lo = min(abs(dx), abs(dy))
    val hi = max(abs(dx), abs(dy))
    return when {
      hi == 1 -> snapKing // orthogonal or diagonal one-step
      lo == 1 && hi == 2 -> snapKnight
      else -> snapOther
    }
  }

  /** Nearest grid node (gi,gj; y-down world) to a world point. */
  private fun nearestNode(wx: Float, wy: Float): Pair<Int, Int> =
      (wx / GridRenderer.SPACING).roundToInt() to (wy / GridRenderer.SPACING).roundToInt()

  /** Canonical (order-independent) key for the undirected segment between two grid nodes. */
  private fun edgeOf(a: Pair<Int, Int>, b: Pair<Int, Int>): Pair<Pair<Int, Int>, Pair<Int, Int>> =
      if (a.first < b.first || (a.first == b.first && a.second <= b.second)) a to b else b to a

  /** World-space centroid of the current stroke cells (the fly-in's from-position). */
  private fun centroidWorld(): EditorLayout.P {
    var sx = 0f
    var sy = 0f
    strokeCells.forEach { (gi, gj) ->
      sx += gi * GridRenderer.SPACING
      sy += gj * GridRenderer.SPACING
    }
    val n = strokeCells.size.coerceAtLeast(1)
    return EditorLayout.P(sx / n, sy / n)
  }

  private fun playTone(tone: GlyphTone.Note, volume: Float = 0.25f) {
    // ±10% humanization so repeats aren't mechanical, scaled by the configured editor sound volume.
    val v = volume * (0.9f + Random.nextFloat() * 0.2f) * LetheTunables.editorSoundVolume
    Minecraft.getInstance()
        .soundManager
        .play(SimpleSoundInstance.forUI(ModSounds.ADD_SEGMENT, tone.pitch, v))
  }

  /**
   * The in-progress stroke as a gentle zappy double-line (item 1), projected grid→screen, with the
   * trailing segment to the cursor wobbled as one continuous gold line and a spot at each snapped node.
   */
  fun drawLive(g: GuiGraphicsExtractor, camera: Camera, mouseX: Int, mouseY: Int, t: Float) {
    if (strokeCells.isEmpty()) return
    val n = strokeCells.size
    val bare = FloatArray((n + 1) * 2)
    strokeCells.forEachIndexed { i, (gi, gj) ->
      bare[i * 2] = camera.toScreenX(gi * GridRenderer.SPACING)
      bare[i * 2 + 1] = camera.toScreenY(gj * GridRenderer.SPACING)
    }
    bare[n * 2] = mouseX.toFloat()
    bare[n * 2 + 1] = mouseY.toFloat()
    val mesh = ZappyMesh()
    val pts = Zappy.makeZappy(bare, variance = StrokeCapture.STROKE_VARIANCE, seed = 7.0, time = t)
    Zappy.drawLineSeq(mesh, pts, StrokeCapture.STROKE_W_OUTER, EditorTheme.STROKE)
    Zappy.drawLineSeq(mesh, pts, StrokeCapture.STROKE_W_INNER, Zappy.screen(EditorTheme.STROKE))
    val spotCol = Zappy.dodge(EditorTheme.STROKE)
    var i = 0
    while (i < n * 2) {
      Zappy.drawSpot(mesh, bare[i], bare[i + 1], StrokeCapture.STROKE_W_OUTER * 0.6f, spotCol)
      i += 2
    } // spots at snapped nodes only
    g.guiRenderState.addGuiElement(
        ZappyElement(
            mesh.verts(),
            mesh.colors(),
            Matrix3x2f(g.pose()),
            ScreenRectangle(0, 0, g.guiWidth(), g.guiHeight()),
            null))
  }
}
