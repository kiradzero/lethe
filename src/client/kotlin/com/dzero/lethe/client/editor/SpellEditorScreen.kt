package com.dzero.lethe.client.editor

import com.dzero.lethe.client.render.Zappy
import com.dzero.lethe.client.render.ZappyElement
import com.dzero.lethe.client.render.ZappyMesh
import com.dzero.lethe.net.LethePackets
import com.dzero.lethe.spell.editor.GlyphInstance
import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.NumberNode
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.SerializeResult
import com.dzero.lethe.spell.editor.Slot
import com.dzero.lethe.spell.editor.detach
import com.dzero.lethe.spell.editor.toSigilNode
import com.dzero.lethe.spell.editor.validate
import com.dzero.lethe.spell.glyph.GlyphDef
import com.dzero.lethe.spell.glyph.GlyphForm
import com.dzero.lethe.spell.glyph.GlyphForms
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.glyph.GlyphReturnKind
import kotlin.math.hypot
import kotlin.math.roundToInt
import net.minecraft.ChatFormatting
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import org.joml.Matrix3x2f
import org.lwjgl.glfw.GLFW
import org.slf4j.LoggerFactory

/**
 * Opens on an empty [RootNode] (M5.3.4): inner circle + open outer arc + empty triangle + empty
 * gap, authored from scratch with a throwaway click-take / click-drop palette ([Pane]). Click a
 * glyph name to *hold* it (right-click or re-click cancels), then click a canvas working
 * sub-region: if the glyph's role fits ([DropTarget.acceptedRoles]) it is placed via the matching
 * model mutator and live-sprouts. With nothing held, left-drag translates a circle and its whole
 * subtree rigidly. Retained-mode render.
 */
class SpellEditorScreen : Screen(Component.literal("Sigil Editor")) {

  private val FORM_LOG = LoggerFactory.getLogger("LetheGlyphForm")

  private val tree = RootNode()
  private var layout = EditorLayout(tree, 0f, 0f)

  private val palette: List<GlyphDef> =
      GlyphRegistry.all().sortedWith(compareBy({ it.role.ordinal }, { it.id }))
  private val paletteLabels: List<String> = palette.map { short(it.id) }
  private lateinit var pane: Pane

  private val camera = Camera()
  private var held: GlyphDef? = null
  private var dragNode: Node? = null

  // Commit gesture (item 4): a 2-node confirm stroke over the ready arc; fills as drawn, cancels if
  // short.
  private var committing = false
  private var commitFrom: EditorLayout.P? = null // grabbed gap-edge handle (world)
  private var commitTo: EditorLayout.P? = null // the other gap-edge handle (world) — the target
  private var commitComplete = false
  private val COMMIT_OK =
      0xFF8AE08A.toInt() // confirm line turns green when the chord reaches the far edge
  private val COMMIT_HANDLE_R =
      EditorLayout.GAP_W // grab/complete tolerance around a gap edge (world)
  private var diag = tree.validate() // recomputed on every placement (drags don't change validity)

  // Stroke capture (T3.2c): grid cells (gi,gj, y-down) of the stroke being drawn, plus its target
  // region.
  private val strokeCells = mutableListOf<Pair<Int, Int>>()
  private val drawnEdges = mutableSetOf<Pair<Pair<Int, Int>, Pair<Int, Int>>>()
  private var strokeTarget: DropTarget? = null
  private var strokeFree = false // item 1: stroke is an inert annotation, not a glyph
  private val annotations =
      mutableListOf<List<Pair<Int, Int>>>() // committed free strokes (grid cells, y-down)
  private val ANNOT = 0xAA9BA7C0.toInt() // dim "comment" ink, distinct from glyph ink
  private val ANNOT_W_OUTER = 2.4f
  private val ANNOT_W_INNER = 0.9f
  private val snapR = GridRenderer.SPACING * 0.32f // tight dead zones so knight moves register
  private val maxStrokeCells = 64 // cap to stop cyclic junk strokes (e.g. 136136…)
  private val STROKE = 0xFFFFE08A.toInt()
  private val STROKE_W_OUTER =
      3f // live zappy stroke widths (screen space; the stroke is zoomed-in)
  private val STROKE_W_INNER = 1.2f
  private val STROKE_VARIANCE = 0.6f // gentle wobble so it still tracks the hand (item 1)

  // Recognition feedback (T3.3): a short message at the stroke's end, lerping to the backdrop over
  // ~1s.
  private class Feedback(val text: String, val rgb: Int, val gi: Int, val gj: Int, val expiry: Long)

  private var feedback: Feedback? = null
  private val FEEDBACK_MS = 1000L
  private val BG_RGB = 0x0B0B12
  private val FB_OK = 0x6AFF8A
  private val FB_ROLE = 0xFFE08A
  private val FB_MISS = 0xAAAAAA

  private var lastT = -1f // previous frame's wall-clock seconds, for dt (S2)
  private val AUTO_RECENTER =
      true // idea 2: glide the camera to frame a freshly-sprouted working area
  private val ANCHOR_WEIGHT =
      0.4f // glyph's weight in the recenter centroid (< 1 → lean toward children)

  private var initialized =
      false // first init() builds/loads; later inits (resize) keep tree + positions
  private var committed = false // commit deletes the draft instead of saving it

  override fun isPauseScreen(): Boolean = false

  override fun init() {
    pane = Pane(6f, 6f, 92f)
    if (initialized) return
    initialized = true
    layout = EditorLayout(tree, width / 2f, height * 0.6f)
    EditorDraft.load(tree, layout, camera)?.let {
      annotations.addAll(it)
    } // resume the saved draft (item 5)
    diag = tree.validate()
  }

  /**
   * Save the in-progress draft on close, or drop it once committed / when there's nothing to keep.
   */
  override fun onClose() {
    if (committed || !hasContent()) EditorDraft.clear()
    else EditorDraft.capture(tree, layout, annotations, camera)
    super.onClose()
  }

  private fun hasContent(): Boolean =
      tree.glyphs.isNotEmpty() ||
          tree.embed != null ||
          tree.spellConditions.isNotEmpty() ||
          annotations.isNotEmpty()

  override fun extractRenderState(
      g: GuiGraphicsExtractor,
      mouseX: Int,
      mouseY: Int,
      partialTick: Float,
  ) {
    super.extractRenderState(g, mouseX, mouseY, partialTick)

    val t = (System.currentTimeMillis() % 100_000L) / 1000f
    val dt =
        when {
          lastT < 0f -> 0f
          t < lastT -> 0f // 100 s wrap
          else -> (t - lastT).coerceAtMost(0.1f) // cap a long gap (pause/alt-tab)
        }
    lastT = t
    camera.update(dt)
    layout.tick(dt)
    g.fill(0, 0, width, height, 0xC00B0B12.toInt())

    // Drawing grid sits behind the graph (dots show through open circle interiors), screen-space.
    GridRenderer.draw(g, camera, mouseX.toFloat(), mouseY.toFloat())

    // Canvas is drawn through the camera (world space); the palette/errors stay in screen space.
    val pose = g.pose()
    pose.pushMatrix()
    pose.translate(camera.panX, camera.panY)
    pose.scale(camera.scale)
    EditorRenderer.draw(g, layout, t, diag, dragNode != null, camera.wobble(), dt)
    pose.popMatrix()

    drawAnnotations(g, t)
    drawStroke(g, mouseX, mouseY, t)
    drawCommitLine(g, mouseX, mouseY, t)

    val hovered = pane.rowAt(mouseX.toFloat(), mouseY.toFloat(), palette.size) ?: -1
    val selected = held?.let { palette.indexOf(it) } ?: -1
    pane.draw(g, paletteLabels, selected, hovered)

    drawErrors(g)
    held?.let {
      g.textRenderer()
          .accept(TextAlignment.LEFT, mouseX + 8, mouseY - 4, Component.literal(short(it.id)))
    }
  }

  /**
   * Committed free annotations (item 1) — inert zappy double-lines in a dim comment ink, projected
   * from grid to screen space so they pan/zoom with the canvas.
   */
  private fun drawAnnotations(g: GuiGraphicsExtractor, t: Float) {
    if (annotations.isEmpty()) return
    val mesh = ZappyMesh()
    for (cells in annotations) {
      val bare = FloatArray(cells.size * 2)
      cells.forEachIndexed { i, (gi, gj) ->
        bare[i * 2] = camera.toScreenX(gi * GridRenderer.SPACING)
        bare[i * 2 + 1] = camera.toScreenY(gj * GridRenderer.SPACING)
      }
      val pts =
          Zappy.makeZappy(
              bare,
              variance = STROKE_VARIANCE,
              seed = (cells.hashCode() % 1000).toDouble(),
              time = t,
          )
      Zappy.drawLineSeq(mesh, pts, ANNOT_W_OUTER, ANNOT)
      Zappy.drawLineSeq(mesh, pts, ANNOT_W_INNER, Zappy.screen(ANNOT))
    }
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

  /**
   * The confirm stroke (item 4): a short zappy line from the start node to the cursor, gold while
   * drawing, green once the 2-node step completes (release to commit).
   */
  private fun drawCommitLine(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, t: Float) {
    val start = commitFrom ?: return
    val sx = camera.toScreenX(start.x)
    val sy = camera.toScreenY(start.y)
    val col = if (commitComplete) COMMIT_OK else STROKE
    val mesh = ZappyMesh()
    val bare = floatArrayOf(sx, sy, mouseX.toFloat(), mouseY.toFloat())
    val pts = Zappy.makeZappy(bare, variance = STROKE_VARIANCE, seed = 11.0, time = t)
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

  /**
   * In-progress stroke as a gentle zappy double-line (item 1), projected from grid to screen space,
   * plus the rubber-band to the cursor and the fading recognition message at the last stroke end.
   */
  private fun drawStroke(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, t: Float) {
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
      Zappy.drawLineSeq(mesh, pts, STROKE_W_OUTER, STROKE)
      Zappy.drawLineSeq(mesh, pts, STROKE_W_INNER, Zappy.screen(STROKE))
      val spotCol = Zappy.dodge(STROKE)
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

  /**
   * Live error list (bottom-left, capped) — the rich expected/got/empty feedback from validation.
   */
  private fun drawErrors(g: GuiGraphicsExtractor) {
    val errors = diag.errors
    if (errors.isEmpty()) return
    val maxLines = 6
    val shown = errors.take(maxLines)
    val baseY = height - 8 - shown.size * 11
    shown.forEachIndexed { i, e ->
      g.textRenderer()
          .accept(
              TextAlignment.LEFT,
              6,
              baseY + i * 11,
              Component.literal("• $e").withStyle(ChatFormatting.RED),
          )
    }
    if (errors.size > maxLines)
        g.textRenderer()
            .accept(
                TextAlignment.LEFT,
                6,
                baseY - 11,
                Component.literal("(+${errors.size - maxLines} more)")
                    .withStyle(ChatFormatting.DARK_RED),
            )
  }

  override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
    val mx = event.x().toFloat()
    val my = event.y().toFloat()
    when (event.button()) {
      GLFW.GLFW_MOUSE_BUTTON_LEFT -> {
        pane.rowAt(mx, my, palette.size)?.let { row ->
          held = if (held === palette[row]) null else palette[row]
          return true
        }
        val wx = camera.toWorldX(mx)
        val wy = camera.toWorldY(my) // canvas queries are world-space
        val h = held
        if (h != null) {
          layout.dropTargetAt(wx, wy)?.let {
            place(it, h)
            diag = tree.validate()
          }
          held = null
          return true
        }
        if (beginCommit(wx, wy)) return true
        // Zoomed in + inside a working sub-region → draw a glyph stroke (shadows node-drag here);
        // on truly empty canvas → a free annotation stroke (item 1); over a bare circle → drag.
        if (camera.scale >= GridRenderer.ZOOM_MIN) {
          layout.dropTargetAt(wx, wy)?.let { target ->
            startStroke(wx, wy)
            strokeTarget = target
            return true
          }
          if (layout.nodeAt(wx, wy) == null) {
            startStroke(wx, wy)
            strokeFree = true
            return true
          }
        }
        layout.nodeAt(wx, wy)?.let {
          dragNode = it
          return true
        }
      }
      GLFW.GLFW_MOUSE_BUTTON_MIDDLE -> return true // consume so the drag pans the camera
      GLFW.GLFW_MOUSE_BUTTON_RIGHT -> {
        if (held != null) {
          held = null
          return true
        }
        if (deleteAt(camera.toWorldX(mx), camera.toWorldY(my))) return true
      }
    }
    return super.mouseClicked(event, doubleClick)
  }

  /**
   * RMB delete (subtask 2): remove the glyph under the cursor, if any. Fires only on a drawn glyph
   * — never a bare circle or a ghost. A node's head takes its whole subtree; a subject clears that
   * triangle; effect/gap glyphs drop from the root. Revalidates on success.
   */
  private fun deleteAt(wx: Float, wy: Float): Boolean {
    val hit = layout.glyphAt(wx, wy)
    if (hit != null) {
      // Capture the node circles this delete removes, so they can fade out (S5b) before vanishing.
      val dyingRoots: List<Node> =
          when (hit) {
            is GlyphHit.EffectGlyph -> hit.root.glyphs[hit.index].inputs.mapNotNull { it.child }
            is GlyphHit.GapGlyph -> emptyList()
            is GlyphHit.NodeHead -> listOf(hit.node)
            is GlyphHit.NodeSubject ->
                hit.node.triangle?.inputs?.mapNotNull { it.child } ?: emptyList()
          }
      when (hit) {
        is GlyphHit.EffectGlyph -> {
          EditorRenderer.killGlyph(hit.root.glyphs[hit.index])
          hit.root.glyphs.removeAt(hit.index)
        }
        is GlyphHit.GapGlyph ->
            if (hit.activation) hit.root.activation = null
            else {
              hit.root.embed?.let { EditorRenderer.killGlyph(it) }
              hit.root.embed = null
            }
        is GlyphHit.NodeHead -> tree.detach(hit.node) // whole node fades via its dying subtree
        is GlyphHit.NodeSubject -> {
          hit.node.triangle?.let { EditorRenderer.killGlyph(it) }
          hit.node.triangle = null
        }
      }
      dyingRoots.forEach { EditorRenderer.kill(it) }
      diag = tree.validate()
      return true
    }
    val ai = annotationAt(wx, wy)
    if (ai >= 0) {
      annotations.removeAt(ai)
      return true
    } // erase a free comment (not a glyph)
    return false
  }

  /**
   * Index of the free annotation nearest world point [wx],[wy] within a small threshold, else -1.
   */
  private fun annotationAt(wx: Float, wy: Float): Int {
    val tol = GridRenderer.SPACING * 1.5f
    var best = -1
    var bestD = tol
    annotations.forEachIndexed { idx, cells ->
      for (i in 1 until cells.size) {
        val (ax, ay) = cells[i - 1]
        val (bx, by) = cells[i]
        val d =
            pointSegDist(
                wx,
                wy,
                ax * GridRenderer.SPACING,
                ay * GridRenderer.SPACING,
                bx * GridRenderer.SPACING,
                by * GridRenderer.SPACING,
            )
        if (d < bestD) {
          bestD = d
          best = idx
        }
      }
    }
    return best
  }

  /** Distance from point P to segment AB. */
  private fun pointSegDist(
      px: Float,
      py: Float,
      ax: Float,
      ay: Float,
      bx: Float,
      by: Float,
  ): Float {
    val dx = bx - ax
    val dy = by - ay
    val len2 = dx * dx + dy * dy
    val t = if (len2 < 1e-6f) 0f else (((px - ax) * dx + (py - ay) * dy) / len2).coerceIn(0f, 1f)
    return hypot(px - (ax + t * dx), py - (ay + t * dy))
  }

  /**
   * Commit gesture (item 4): pressing the open outer arc while the spell validates *starts* a
   * confirm stroke rather than committing immediately. The arc fills as a single 16-neighbour step
   * is drawn ([updateCommit]); the actual commit happens on release only if the step completed
   * ([finishCommit]). No-op (falls through to drag) when the rim isn't pressed or the spell isn't
   * ready.
   */
  private fun beginCommit(wx: Float, wy: Float): Boolean {
    if (tree.outerClosed || !diag.ready) return false
    val (a, b) = layout.gapEdges()
    val da = hypot(wx - a.x, wy - a.y)
    val db = hypot(wx - b.x, wy - b.y)
    if (da > COMMIT_HANDLE_R && db > COMMIT_HANDLE_R)
        return false // must grab one of the two edge handles
    committing = true
    if (da <= db) {
      commitFrom = a
      commitTo = b
    } else {
      commitFrom = b
      commitTo = a
    }
    commitComplete = false
    return true
  }

  /** Track the confirm chord: complete once the cursor reaches the opposite gap edge. */
  private fun updateCommit(wx: Float, wy: Float) {
    val to = commitTo ?: return
    commitComplete = hypot(wx - to.x, wy - to.y) <= COMMIT_HANDLE_R
  }

  /**
   * Release: commit iff the chord reached the far edge, else cancel. Resets the gesture either way.
   */
  private fun finishCommit() {
    val complete = commitComplete
    committing = false
    commitFrom = null
    commitTo = null
    commitComplete = false
    if (!complete) return
    val lowered = tree.toSigilNode() as? SerializeResult.Ok ?: return
    LethePackets.submitSpell.send(lowered.node)
    tree.outerClosed = true
    committed = true // onClose drops the draft — it became a real spell
    onClose()
  }

  /**
   * Apply a click-drop: gate by role, then call the matching model mutator (lets the tree
   * re-sprout).
   */
  /**
   * Apply a click-drop / recognized stroke; returns the placed glyph (for the fly-in key), or null.
   */
  private fun place(target: DropTarget, def: GlyphDef): GlyphInstance? {
    if (def.role !in target.acceptedRoles) return null
    return when (target) {
      is DropTarget.EffectRing -> {
        target.root.addEffect(def.id)
        val i = target.root.glyphs.lastIndex
        val eff = target.root.glyphs[i]
        val a = layout.effectAnchor(target.root, layout.pos(target.root), i)
        recenter(a.x, a.y, eff.inputs)
        eff
      }
      is DropTarget.Triangle -> {
        target.owner.setSubject(def.id)
        val tp = layout.subjectTriPos(target.owner) // 1.2: subject sits outside the circle
        recenter(tp.x, tp.y, emptyList()) // selectors (self/single) have no inputs
        target.owner.triangle
      }
      is DropTarget.Gap -> { // gap glyphs sprout no working area → no recenter, no fly-in
        if (def.returnKind == GlyphReturnKind.ACTIVATION) target.root.activation = def.id
        else target.root.embed = GlyphInstance(def.id)
        null
      }
      is DropTarget.ValueSlot -> {
        val ghost = layout.ghostPos(target.slot)
        if (isDigitGlyph(def.id)) {
          // First digit into a NUMBER slot creates a number circle (3.0); more digits append below.
          val num = target.slot.dropNumber(def.id)
          if (ghost != null) layout.seedAt(num, ghost.x, ghost.y)
          num.glyphs.last()
        } else {
          val child = target.slot.drop(def.id)
          if (ghost != null) layout.seedAt(child, ghost.x, ghost.y)
          val p = layout.pos(child)
          recenter(p.x, p.y, child.head?.inputs ?: emptyList())
          child.head
        }
      }
      is DropTarget.NumberCircle -> { // gated to digits in commitStroke; append in draw order
        target.node.addDigit(def.id)
        target.node.glyphs.last()
      }
    }
  }

  /** True for the digit/sign/point glyphs that make up a number (3.0). */
  private fun isDigitGlyph(id: String): Boolean {
    val n = id.substringAfterLast(':')
    return n == "val_neg" || n == "val_dot" || (n.length == 5 && n.startsWith("val_") && n[4].isDigit())
  }

  /**
   * Idea 2: glide the camera so the new working area — the just-placed glyph at
   * ([anchorX],[anchorY]) plus the empty child ghosts it sprouted — is centred on screen. Fires
   * only when there is ≥1 new ghost to fill (the centroid then includes them); a glyph with no open
   * inputs moves nothing.
   */
  private fun recenter(anchorX: Float, anchorY: Float, slots: List<Slot>) {
    if (!AUTO_RECENTER) return
    val ghosts = slots.mapNotNull { if (it.filled) null else layout.ghostPos(it) }
    if (ghosts.isEmpty()) return
    // Weighted centroid: the glyph counts for ANCHOR_WEIGHT, each child ghost for 1, so the camera
    // leans toward the new child nodes rather than sitting on the parent glyph.
    var sx = anchorX * ANCHOR_WEIGHT
    var sy = anchorY * ANCHOR_WEIGHT
    for (gp in ghosts) {
      sx += gp.x
      sy += gp.y
    }
    val w = ANCHOR_WEIGHT + ghosts.size
    camera.centerOn(sx / w, sy / w, width / 2f, height / 2f)
  }

  override fun mouseScrolled(
      mouseX: Double,
      mouseY: Double,
      scrollX: Double,
      scrollY: Double,
  ): Boolean {
    if (scrollY != 0.0) {
      camera.zoomAt(mouseX.toFloat(), mouseY.toFloat(), if (scrollY > 0) 1.1f else 1f / 1.1f)
      return true
    }
    return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)
  }

  override fun mouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean {
    if (event.button() == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
      camera.pan(dragX.toFloat(), dragY.toFloat())
      return true
    }
    if (committing) {
      updateCommit(camera.toWorldX(event.x().toFloat()), camera.toWorldY(event.y().toFloat()))
      return true
    }
    if (strokeTarget != null || strokeFree) {
      appendStroke(camera.toWorldX(event.x().toFloat()), camera.toWorldY(event.y().toFloat()))
      return true
    }
    val node = dragNode ?: return super.mouseDragged(event, dragX, dragY)
    layout.drag(
        node,
        dragX.toFloat() / camera.scale,
        dragY.toFloat() / camera.scale,
    ) // screen Δ → world Δ
    return true
  }

  override fun mouseReleased(event: MouseButtonEvent): Boolean {
    if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
      if (committing) {
        finishCommit()
        return true
      }
      if (strokeTarget != null || strokeFree) {
        finalizeStroke()
        strokeTarget = null
        strokeFree = false
        return true
      }
      dragNode?.let {
        layout.snapToGrid(it)
        dragNode = null
        return true
      }
    }
    return super.mouseReleased(event)
  }

  /** Nearest grid node (gi,gj; y-down world) to a world point. */
  private fun nearestNode(wx: Float, wy: Float): Pair<Int, Int> =
      (wx / GridRenderer.SPACING).roundToInt() to (wy / GridRenderer.SPACING).roundToInt()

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
      return
    }
    if (strokeCells.size > maxStrokeCells) return
    // form delta is y-up, so flip the y step.
    if (GlyphForm.moveIndex(node.first - last.first, -(node.second - last.second)) == null) return
    // Each line may be drawn once (revisiting a node is fine, retracing an edge isn't) — kills
    // 35713571….
    val edge = edgeOf(last, node)
    if (edge in drawnEdges) return
    drawnEdges += edge
    strokeCells += node
  }

  /** Canonical (order-independent) key for the undirected segment between two grid nodes. */
  private fun edgeOf(a: Pair<Int, Int>, b: Pair<Int, Int>): Pair<Pair<Int, Int>, Pair<Int, Int>> =
      if (a.first < b.first || (a.first == b.first && a.second <= b.second)) a to b else b to a

  /** Begin a stroke (glyph or free) anchored at the grid node nearest the click. */
  private fun startStroke(wx: Float, wy: Float) {
    strokeCells.clear()
    drawnEdges.clear()
    strokeCells += nearestNode(wx, wy)
  }

  private fun finalizeStroke() {
    if (strokeFree) {
      if (strokeCells.size >= 2)
          annotations += strokeCells.toList() // inert comment, no recognition
      strokeCells.clear()
      drawnEdges.clear()
      return
    }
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
    FORM_LOG.info("drawn form: \"{}\" ({} moves) -> {}", form.code, form.code.length, def?.id ?: "no match")
    val (text, rgb) =
        when {
          def == null -> "unrecognized" to FB_MISS
          def.role !in target.acceptedRoles -> "${short(def.id)} can't go here" to FB_ROLE
          target is DropTarget.NumberCircle && !isDigitGlyph(def.id) ->
              "${short(def.id)} isn't a digit" to FB_ROLE
          else -> {
            val placed = place(target, def)
            diag = tree.validate()
            placed?.let { EditorRenderer.flyIn(it, from.x, from.y) }
            "+${short(def.id)}" to FB_OK
          }
        }
    feedback =
        Feedback(text, rgb, anchor.first, anchor.second, System.currentTimeMillis() + FEEDBACK_MS)
  }

  private fun short(id: String): String = id.substringAfter(':')
}
