package com.dzero.lethe.client.editor

import com.dzero.lethe.client.render.Zappy
import com.dzero.lethe.client.render.ZappyElement
import com.dzero.lethe.client.render.ZappyMesh
import com.dzero.lethe.net.LethePackets
import com.dzero.lethe.spell.compiler.CompileError
import com.dzero.lethe.spell.editor.EditorOrigin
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
import com.dzero.lethe.spell.attribute.ModAttributes
import com.dzero.lethe.spell.metrics.SpellMetrics
import com.dzero.lethe.spell.sound.GlyphTone
import com.dzero.lethe.spell.sound.ModSounds
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import kotlin.math.roundToInt
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.resources.sounds.SimpleSoundInstance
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

  // Left spell-tree panel (1.7); debug glyph palette [pane] moves to the right.
  private val treePanel = TreePanel()
  private var resizingTree = false
  // Selected tree target (a GlyphInstance effect or a Node), by identity; synced both ways (1.9).
  private var selectedTreeTarget: Any? = null

  private val camera = Camera()
  private var held: GlyphDef? = null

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

  // Live spell metrics (ξ/μ + φ/P(drift) once paired with θ), recomputed alongside [diag]. Null
  // until the lenient tree compiles cleanly. θ can't change while the editor is open (no in-edit
  // buffs), so a snapshot beside [diag] is enough — no per-frame recompute.
  private var metrics: SpellMetrics.Metrics? = null
  private var theta = 0.0
  private var maxMana = 0.0
  // True when some effect arg's value is only known at cast time (e.g. health from an accessor):
  // SpellMetrics prices it from a nominal estimate, so the reported mana is approximate (shown "~N").
  private var manaDynamic = false
  // Last *valid* metrics, kept so an incomplete edit shows the previous numbers (greyed "pending")
  // instead of blanking the panel.
  private var lastMetrics: SpellMetrics.Metrics? = null
  private var lastManaDynamic = false
  // Metrics-driven ambient mood (subtask 5), recomputed with the snapshot; animation rides time.
  private var ambient = Ambient.CALM

  // Stroke capture (T3.2c): grid cells (gi,gj, y-down) of the stroke being drawn, plus its target
  // region.
  private val strokeCells = mutableListOf<Pair<Int, Int>>()
  private val drawnEdges = mutableSetOf<Pair<Pair<Int, Int>, Pair<Int, Int>>>()
  private var strokeTarget: DropTarget? = null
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

  // Comments (item 1.8): notes pinned to a graph element (a node, an effect, or a subject) — the
  // anchor rides reflow/zoom/collapse via the layout. One per target. A note badge marks every
  // commented element; the text box shows only for the *selected* one. Press C with a selection to
  // create/edit. Drawn at a fixed screen size regardless of zoom.
  private class Comment(val target: Any, var text: String = "") {
    var caret: Int = text.length // edit position, index into [text]
  }

  // One wrapped display line: its rendered text + the raw [Comment.text] index of its first char,
  // so the caret can map between text offset and screen position.
  private class WLine(val text: String, val start: Int)

  private val comments = java.util.IdentityHashMap<Any, Comment>()
  private var focusedComment: Comment? = null
  private var showAllComments = false // "show all" toggle: draw every shown element's note, not just the selected one
  private var showAllErrors = false // "show all" toggle (#4): every errored element's message box, not just the selected one
  private val COMMENT_W = 120 // *max* box width (screen px); a short note shrinks to fit (no min, just a tiny floor)
  private val COMMENT_MIN = 12 // tiny floor so an empty/short box stays visible & clickable
  private val COMMENT_PAD = 4
  // Eased appear/disappear alpha for comment badges/boxes (by target identity) and error badges/boxes
  // (by origin, structural) — fade in on appear, out on resolve/collapse (2c-fade).
  private val commentAlpha = java.util.IdentityHashMap<Any, Float>() // presence (element has note, on canvas)
  private val commentBoxAlpha = java.util.IdentityHashMap<Any, Float>() // box-vs-badge (selected / show-all)
  private val errorAlpha = HashMap<EditorOrigin, Float>()
  private val errorBoxAlpha = HashMap<EditorOrigin, Float>()
  private val FADE_RATE = 14f
  private var lastMx = 0f // last cursor position (screen), tracked for the C keybind
  private var lastMy = 0f
  private var swallowNextChar = false // eat the 'c' charTyped that follows the create keybind

  override fun isPauseScreen(): Boolean = false

  override fun init() {
    pane = Pane(width - 98f, 6f, 92f) // debug palette docked right (1.7: left is the tree panel)
    if (initialized) return
    initialized = true
    layout = EditorLayout(tree, width / 2f, height * 0.6f)
    EditorDraft.load(tree, layout, camera)?.forEach { (target, text) -> comments[target] = Comment(target, text) }
    val prefs = EditorPrefs.load() // tree panel fold/width persist across spells (1.7)
    treePanel.folded = prefs.treeFolded
    treePanel.width = prefs.treeWidth.coerceIn(TreePanel.MIN_W, TreePanel.MAX_W)
    revalidate()
  }

  // Recompute diagnostics and the metrics snapshot together so they never drift apart. Called from
  // every site that mutates the tree.
  private fun revalidate() {
    diag = tree.validate()
    val player = Minecraft.getInstance().player
    theta = player?.getAttributeValue(ModAttributes.THETA) ?: 0.0
    maxMana = player?.getAttributeValue(ModAttributes.MANA_MAX) ?: 0.0
    metrics = diag.sigil?.let { SpellMetrics.compute(it) }
    manaDynamic =
        diag.sigil?.effects?.any { e -> e.args.any { it.constValue() == null } } ?: false
    metrics?.let {
      lastMetrics = it
      lastManaDynamic = manaDynamic
    }
    // Mood follows the displayed metrics (live, or the last valid while mid-edit) so it stays steady.
    ambient = Ambient.from(metrics ?: lastMetrics, theta, maxMana)
  }

  // Metrics-driven canvas mood: base fill lightened by μ (brightness) and warmed by φ (warmth), plus a
  // slow-pulsing warm vignette on the top/bottom edges scaled by P(drift). CALM ambient ≈ the old flat fill.
  private fun drawAmbientBackground(g: GuiGraphicsExtractor, t: Float) {
    val lift = (ambient.brightness * 9f).toInt()
    val warm = (ambient.warmth * 16f).toInt()
    val r = (0x0B + lift + warm).coerceIn(0, 255)
    val gg = (0x0B + lift).coerceIn(0, 255)
    val b = (0x12 + lift - warm / 2).coerceIn(0, 255)
    g.fill(0, 0, width, height, (0xC0 shl 24) or (r shl 16) or (gg shl 8) or b)

    val pulse = 0.7f + 0.3f * sin(t * 1.5f) // slow breathe
    val a = (ambient.motion * pulse * 255f).toInt().coerceIn(0, 255)
    if (a > 2) {
      val h = (height * 0.22f).toInt()
      val edge = (a shl 24) or 0xA0381C // warm ember, bright enough to read over the dark canvas
      val clear = 0x00A0381C
      g.fillGradient(0, 0, width, h, edge, clear) // top edge fades inward
      g.fillGradient(0, height - h, width, height, clear, edge) // bottom edge
    }
  }

  /**
   * Save the in-progress draft on close, or drop it once committed / when there's nothing to keep.
   */
  override fun onClose() {
    EditorPrefs.save(treePanel.folded, treePanel.width) // remember the tree panel layout (1.7)
    if (committed || !hasContent()) EditorDraft.clear()
    else EditorDraft.capture(tree, layout, comments.filterValues { it.text.isNotEmpty() }.mapValues { it.value.text }, camera)
    super.onClose()
  }

  private fun hasContent(): Boolean =
      tree.glyphs.isNotEmpty() ||
          tree.embed != null ||
          tree.spellConditions.isNotEmpty() ||
          comments.isNotEmpty()

  override fun extractRenderState(
      g: GuiGraphicsExtractor,
      mouseX: Int,
      mouseY: Int,
      partialTick: Float,
  ) {
    super.extractRenderState(g, mouseX, mouseY, partialTick)
    lastMx = mouseX.toFloat()
    lastMy = mouseY.toFloat()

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
    drawAmbientBackground(g, t)

    // Drawing grid sits behind the graph (dots show through open circle interiors), screen-space.
    GridRenderer.draw(g, camera, mouseX.toFloat(), mouseY.toFloat())

    // Canvas is drawn through the camera (world space); the palette/errors stay in screen space.
    val pose = g.pose()
    pose.pushMatrix()
    pose.translate(camera.panX, camera.panY)
    pose.scale(camera.scale)
    EditorRenderer.draw(g, layout, t, diag, false, camera.wobble(), dt, ambient)
    pose.popMatrix()

    drawComments(g, t, dt)
    drawStroke(g, mouseX, mouseY, t)
    drawCommitLine(g, mouseX, mouseY, t)

    val hovered = pane.rowAt(mouseX.toFloat(), mouseY.toFloat(), palette.size) ?: -1
    val selected = held?.let { palette.indexOf(it) } ?: -1
    pane.draw(g, paletteLabels, selected, hovered)

    treePanel.draw(g, height, buildTreeRows(), headerError = !diag.ready)
    // Show the live metrics, or the last valid ones greyed as "pending" while the spell is incomplete.
    val pending = metrics == null && lastMetrics != null
    MetricsPanel.draw(
        g,
        width,
        height,
        metrics ?: lastMetrics,
        theta,
        maxMana,
        if (pending) lastManaDynamic else manaDynamic,
        pending)
    drawErrors(g, dt)
    drawShowAllButton(g) // after the panel BG so strip toggles aren't painted over (2c)
    held?.let {
      g.textRenderer()
          .accept(TextAlignment.LEFT, mouseX + 8, mouseY - 4, Component.literal(short(it.id)))
    }
  }

  /**
   * Comments (item 1.8): a note badge on every commented graph element; the editable text box only for
   * the *selected* one, popped radially outward from the root so it reaches into the mandala's sparser
   * outer space, clamped on-screen. Drawn at a fixed screen size regardless of zoom.
   */
  private fun drawComments(g: GuiGraphicsExtractor, t: Float, dt: Float) {
    // Iterate live comments plus any still fading out (key removed but alpha > 0).
    val keys: MutableSet<Any> = java.util.Collections.newSetFromMap(java.util.IdentityHashMap())
    keys.addAll(comments.keys)
    keys.addAll(commentAlpha.keys)
    for (target in keys.toList()) {
      val present = comments.containsKey(target) && anchorShown(target)
      val boxShown = present && (showAllComments || target === selectedTreeTarget)
      val pA = approach(commentAlpha[target] ?: 0f, if (present) 1f else 0f, dt, FADE_RATE)
      val bA = approach(commentBoxAlpha[target] ?: 0f, if (boxShown) 1f else 0f, dt, FADE_RATE)
      if (pA <= 0.01f && !present) { commentAlpha.remove(target); commentBoxAlpha.remove(target); continue }
      commentAlpha[target] = pA; commentBoxAlpha[target] = bA
      val (sx, sy, rim) = anchorScreen(target) ?: continue
      val c = comments[target] ?: continue // deleted while fading: no content to draw
      if (pA * bA > 0.01f) drawCommentBox(g, sx, sy, rim, c, t, pA * bA)
      if (pA * (1f - bA) > 0.01f) drawCommentBadge(g, sx, sy, rim, pA * (1f - bA))
    }
  }

  /** Scale a colour's alpha channel by [a] (0..1) for fade in/out. */
  private fun fade(argb: Int, a: Float): Int {
    val al = (((argb ushr 24) and 0xFF) * a).toInt().coerceIn(0, 255)
    return (al shl 24) or (argb and 0xFFFFFF)
  }

  /** Drawn box width: the widest wrapped line plus padding, capped at [COMMENT_W] (max), floored small. */
  private fun commentWidth(lines: List<WLine>): Int =
      (lines.maxOf { font.width(it.text) } + COMMENT_PAD * 2).coerceIn(COMMENT_MIN, COMMENT_W)

  private fun drawCommentBox(g: GuiGraphicsExtractor, sx: Float, sy: Float, rim: Float, c: Comment, t: Float, a: Float) {
    val focused = c === focusedComment
    val empty = c.text.isEmpty()
    val lines = layoutComment(c.text)
    val w = commentWidth(lines)
    val h = COMMENT_PAD * 2 + lines.size * font.lineHeight
    val (x, y) = commentBoxXY(sx, sy, rim, w, h)
    val border = if (focused) 0xFFE0C060.toInt() else 0xFF6A6A78.toInt()
    // Leader: a thin screen-space zappy line from the anchor's outward rim to the box's near edge.
    val (dx, dy) = outward(sx, sy)
    val rimX = sx + dx * rim; val rimY = sy + dy * rim
    val nearX = if (dx >= 0f) x.toFloat() else (x + w).toFloat()
    EditorRenderer.overlayLine(g, rimX, rimY, nearX, (y + h / 2).toFloat(), fade(0xFF6A6A78.toInt(), a))
    g.fill(x, y, x + w, y + h, fade(0xE0141420.toInt(), a))
    g.outline(x, y, w, h, fade(border, a)) // outline is (x,y,width,height), unlike fill's (x1,y1,x2,y2)
    if (empty && !focused) {
      g.textRenderer().accept(TextAlignment.LEFT, x + COMMENT_PAD, y + COMMENT_PAD, Component.literal("…").withColor(fade(0x66FFFFFF, a)))
    } else {
      lines.forEachIndexed { i, line ->
        g.textRenderer().accept(
            TextAlignment.LEFT, x + COMMENT_PAD, y + COMMENT_PAD + i * font.lineHeight,
            Component.literal(line.text).withColor(fade(0xFFD8D2C8.toInt(), a)))
      }
    }
    if (focused && ((t * 2f).toLong() % 2L == 0L)) { // blinking caret (~0.5 s on/off)
      val (li, col) = caretPos(lines, c.caret)
      val cx = x + COMMENT_PAD + font.width(lines[li].text.substring(0, col))
      val cy = y + COMMENT_PAD + li * font.lineHeight
      g.fill(cx, cy, cx + 1, cy + font.lineHeight, fade(0xFFE0C060.toInt(), a))
    }
  }

  /**
   * A note marker just beyond the collapse-dot orbit at the anchor's outward rim point: a gold chip
   * (static + distinct colour) so it reads apart from the faint rotating collapse squares (2b).
   */
  private fun drawCommentBadge(g: GuiGraphicsExtractor, sx: Float, sy: Float, rim: Float, a: Float) {
    val (dx, dy) = outward(sx, sy)
    val bx = (sx + dx * (rim + 11f)).toInt(); val by = (sy + dy * (rim + 11f)).toInt()
    g.fill(bx - 3, by - 3, bx + 3, by + 3, fade(0xFF3A3320.toInt(), a)) // dark chip backing
    g.fill(bx - 2, by - 2, bx + 2, by + 2, fade(0xFFE0C060.toInt(), a)) // gold note mark
  }

  /** Unit direction from the root centre out through ([sx],[sy]) (screen space); (1,0) at the centre. */
  private fun outward(sx: Float, sy: Float): Pair<Float, Float> {
    val rcx = camera.toScreenX(layout.pos(tree).x); val rcy = camera.toScreenY(layout.pos(tree).y)
    val dx = sx - rcx; val dy = sy - rcy
    val len = hypot(dx, dy)
    return if (len < 1e-3f) 1f to 0f else (dx / len) to (dy / len)
  }

  /** Screen position + screen-space rim radius of a commentable [target] (node/effect/subject), or null. */
  private fun anchorScreen(target: Any): Triple<Float, Float, Float>? {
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

  private fun screenAt(p: EditorLayout.P, rimW: Float): Triple<Float, Float, Float> =
      Triple(camera.toScreenX(p.x), camera.toScreenY(p.y), rimW * camera.scale)

  /**
   * Screen anchor of an [EditorOrigin] for error badges (#4) — the same geometry the comment side
   * uses, extended to subjects and the root. Returns null when off-canvas (collapsed/hidden). Empty
   * holes ([EditorOrigin.OfSlot], missing subjects) are *not* badged — the ghost already indicates
   * emptiness — so `OfSlot` resolves to null and `MissingValue` errors are filtered before this is
   * ever called.
   */
  private fun originAnchorScreen(o: EditorOrigin): Triple<Float, Float, Float>? = when (o) {
    is EditorOrigin.OfNode -> if (anchorShown(o.node)) anchorScreen(o.node) else null
    is EditorOrigin.OfEffect -> if (anchorShown(o.effect)) anchorScreen(o.effect) else null
    is EditorOrigin.OfSubject ->
        if (layout.isVisible(o.owner) && !layout.isCollapsed(o.owner))
            screenAt(layout.subjectTriPos(o.owner), EditorLayout.TRI_NODE)
        else null
    is EditorOrigin.OfSlot -> null
    EditorOrigin.OfRoot -> screenAt(layout.pos(tree), layout.radiusOf(tree))
  }

  /** Top-left of a [w]×[h] comment box: popped radially outward from the anchor, clamped to the screen. */
  private fun commentBoxXY(sx: Float, sy: Float, rim: Float, w: Int, h: Int): Pair<Int, Int> {
    val (dx, dy) = outward(sx, sy)
    val gap = rim + 10f
    val ax = sx + dx * gap; val ay = sy + dy * gap
    val x = (if (dx >= 0f) ax else ax - w).coerceIn(2f, (width - w - 2).toFloat())
    val y = (ay - h / 2f).coerceIn(2f, (height - h - 2).toFloat())
    return x.toInt() to y.toInt()
  }

  /** Whether [target]'s anchor is currently on the canvas (not hidden by a collapse, not detached). */
  private fun anchorShown(target: Any): Boolean = when (target) {
    is Node -> target !== tree && layout.isVisible(target)
    is GlyphInstance ->
        if (tree.glyphs.contains(target)) true // an effect is always shown
        else layout.allNodes().firstOrNull { it.triangle === target }
            ?.let { layout.isVisible(it) && !layout.isCollapsed(it) } ?: false
    else -> false
  }

  /**
   * Greedy word-wrap of [text] to the comment box's inner width, tracking each display line's raw
   * start index. Honours explicit newlines (incl. a trailing blank line); a word wider than the box
   * is hard-broken by characters. Empty text yields a single empty line at index 0.
   */
  private fun layoutComment(text: String): List<WLine> {
    val inner = COMMENT_W - COMMENT_PAD * 2
    val out = mutableListOf<WLine>()
    var paraStart = 0
    while (true) {
      val nl = text.indexOf('\n', paraStart)
      val end = if (nl < 0) text.length else nl
      layoutParagraph(text, paraStart, end, inner, out)
      if (nl < 0) break
      paraStart = nl + 1
    }
    if (out.isEmpty()) out += WLine("", 0)
    return out
  }

  /** Wrap one newline-free run [start, end) of [text] into [out], collapsing runs of spaces. */
  private fun layoutParagraph(text: String, start: Int, end: Int, inner: Int, out: MutableList<WLine>) {
    val before = out.size
    var line = StringBuilder()
    var lineStart = -1
    fun flush() {
      if (lineStart >= 0) {
        out += WLine(line.toString(), lineStart)
        line = StringBuilder()
        lineStart = -1
      }
    }
    var k = start
    while (k < end) {
      if (text[k] == ' ') { k++; continue } // collapse/skip leading & inter-word spaces
      val ws = k
      while (k < end && text[k] != ' ') k++
      val word = text.substring(ws, k)
      val cand = if (line.isEmpty()) word else "$line $word"
      if (font.width(cand) <= inner) {
        if (lineStart < 0) lineStart = ws
        line = StringBuilder(cand)
      } else {
        flush()
        var w = word
        var wpos = ws
        while (font.width(w) > inner) { // hard-break an over-wide word by characters
          var cut = 1
          while (cut < w.length && font.width(w.substring(0, cut + 1)) <= inner) cut++
          out += WLine(w.substring(0, cut), wpos)
          w = w.substring(cut)
          wpos += cut
        }
        lineStart = wpos
        line = StringBuilder(w)
      }
    }
    flush()
    if (out.size == before) out += WLine("", start) // a blank paragraph is one empty line
  }

  /** The comment box under screen point [mx],[my]. Only the focusable box (the selected element's) is
   *  hittable; in show-all mode the other boxes are read-only and fall through. */
  private fun commentAt(mx: Float, my: Float): Comment? {
    val sel = selectedTreeTarget ?: return null
    val c = comments[sel] ?: return null
    val a = anchorScreen(sel) ?: return null
    val lines = layoutComment(c.text)
    val w = commentWidth(lines)
    val h = COMMENT_PAD * 2 + lines.size * font.lineHeight
    val (x, y) = commentBoxXY(a.first, a.second, a.third, w, h)
    return if (mx >= x && mx <= x + w && my >= y && my <= y + h) c else null
  }

  // ── "show all" toggles (1.8 notes + #4 errors) ────────────────────────────────
  // Both live in the tree's bottom strip when it is unfolded; a floating fallback (bottom-right) keeps
  // them reachable while the tree is folded. A toggle is disabled (dim, non-clickable) when there is
  // nothing to show all of.
  private enum class Toggle { NOTES, ERRORS }

  private fun hasComments(): Boolean = comments.isNotEmpty()
  private fun hasErrors(): Boolean = errorBadges().isNotEmpty()

  /** (x, y, w, h) of each toggle; folded → 16px icon buttons stacked under the unfold icon. */
  private fun toggleRect(which: Toggle): FloatArray {
    if (treePanel.folded) {
      val s = 16f
      val y = TreePanel.TOP + TreePanel.ICON + 4f + (if (which == Toggle.NOTES) 0f else s + 2f)
      return floatArrayOf(TreePanel.MARGIN, y, s, s)
    }
    val strip = treePanel.stripRect(height)
    val bw = (treePanel.width - 9f) / 2f
    val x = if (which == Toggle.NOTES) strip[0] + 3f else strip[0] + 6f + bw
    return floatArrayOf(x, strip[1] + 2f, bw, 14f)
  }

  private fun drawShowAllButton(g: GuiGraphicsExtractor) {
    drawToggle(g, toggleRect(Toggle.NOTES), "notes", "N", showAllComments, hasComments())
    drawToggle(g, toggleRect(Toggle.ERRORS), "errors", "!", showAllErrors, hasErrors())
  }

  private fun drawToggle(
      g: GuiGraphicsExtractor, r: FloatArray, label: String, icon: String, on: Boolean, enabled: Boolean,
  ) {
    if (treePanel.folded && !enabled) return // no dead icon button when folded
    val x = r[0].toInt(); val y = r[1].toInt(); val w = r[2].toInt(); val h = r[3].toInt()
    val border = when { !enabled -> 0xFF33333E.toInt(); on -> 0xFFE0C060.toInt(); else -> 0xFF6A6A78.toInt() }
    val ink = when { !enabled -> 0xFF55596A.toInt(); on -> 0xFFE0C060.toInt(); else -> 0xFFAAB0C0.toInt() }
    g.fill(x, y, x + w, y + h, if (on && enabled) 0xE0322A14.toInt() else 0xC0141420.toInt())
    g.outline(x, y, w, h, border)
    if (treePanel.folded)
        g.textRenderer().accept(TextAlignment.CENTER, x + w / 2, y + (h - font.lineHeight) / 2 + 1, Component.literal(icon).withColor(ink))
    else
        g.textRenderer().accept(TextAlignment.LEFT, x + 5, y + 3, Component.literal("$label: ${if (on) "all" else "sel"}").withColor(ink))
  }

  private fun toggleAt(mx: Float, my: Float): Toggle? {
    fun hit(t: Toggle): Boolean { val r = toggleRect(t); return mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3] }
    if (hasComments() && hit(Toggle.NOTES)) return Toggle.NOTES
    if (hasErrors() && hit(Toggle.ERRORS)) return Toggle.ERRORS
    return null
  }

  /** Blur the focused comment; an empty one is discarded (no badge for a note with no text). */
  private fun blurComment() {
    focusedComment?.let { if (it.text.isEmpty()) comments.remove(it.target) }
    focusedComment = null
  }

  /** Whether [target] can hold a comment (any selectable graph element — not the root). */
  private fun commentable(target: Any?): Boolean = target != null && anchorScreen(target) != null

  /** Map caret offset [ci] to a (displayLineIndex, columnWithinLine) over wrapped [lines]. */
  private fun caretPos(lines: List<WLine>, ci: Int): Pair<Int, Int> {
    var idx = 0
    for (j in lines.indices) if (lines[j].start <= ci) idx = j else break
    val col = (ci - lines[idx].start).coerceIn(0, lines[idx].text.length)
    return idx to col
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
  // ── tree panel (1.7) ─────────────────────────────────────────────────────────

  /** One flattened tree entry; [target] is a GlyphInstance (effect/subject) or a Node. [owner] is the
   *  node a subject triangle hangs off (for positioning it), null otherwise. */
  private class TreeEntry(val target: Any, val owner: Node?, val depth: Int, val hasChildren: Boolean, val collapsed: Boolean, val label: String)

  /** Flatten the spell into indented entries: root is excluded, so effects are the top level. A node's
   *  children are its filled input-slot nodes **plus its subject triangle**, so accessor subjects
   *  (e.g. `get_entity_view_direction`'s `self`) show up too. */
  private fun buildTree(): List<TreeEntry> {
    val out = mutableListOf<TreeEntry>()
    tree.glyphs.forEach { emitEntry(out, it, null, 0) }
    return out
  }

  private fun emitEntry(out: MutableList<TreeEntry>, target: Any, owner: Node?, depth: Int) {
    val kids = childTargets(target)
    val collapsed = layout.isCollapsed(target)
    out += TreeEntry(target, owner, depth, kids.isNotEmpty(), collapsed, labelOf(target))
    if (collapsed) return // 2b: hide descendant rows of a collapsed target
    val parent = target as? Node // only a node owns a subject; passed down for subject positioning
    kids.forEach { emitEntry(out, it, parent, depth + 1) }
  }

  /** Tree children of an entry: its filled input-slot nodes, plus a node's subject glyph. */
  private fun childTargets(target: Any): List<Any> = when (target) {
    is NumberNode -> emptyList()
    is Node -> (target.head?.inputs?.mapNotNull { it.child } ?: emptyList()) + listOfNotNull(target.triangle)
    is GlyphInstance -> target.inputs.mapNotNull { it.child }
    else -> emptyList()
  }

  // Placeholder labels; a translatable display-name layer (self → "Mind's Reflection", …) lands later.
  private fun labelOf(target: Any): String = when (target) {
    is NumberNode -> "number"
    is Node -> target.head?.let { short(it.id) } ?: "?"
    is GlyphInstance -> short(target.id)
    else -> "?"
  }

  /** Render rows for the panel, marking the selected entry and any errored one (2c). */
  private fun buildTreeRows(): List<TreeRow> {
    val typed = typedErrorTargets()
    return buildTree().map {
      TreeRow(
          it.depth, it.hasChildren, it.collapsed, it.label,
          error = rowErrored(it.target, it.collapsed, typed),
          selected = it.target === selectedTreeTarget)
    }
  }

  // ── tree error marks (2c): typed errors + structural incompleteness, rolled up to the row ────
  /** Editor elements that carry a typed (badged) error, by identity. */
  private fun typedErrorTargets(): Set<Any> {
    val s: MutableSet<Any> = java.util.Collections.newSetFromMap(java.util.IdentityHashMap())
    errorBadges().keys.forEach { o -> originElement(o)?.let { s += it } }
    return s
  }

  private fun slotsOfTarget(target: Any): List<Slot> = when (target) {
    is NumberNode -> emptyList()
    is Node -> target.head?.inputs ?: emptyList()
    is GlyphInstance -> target.inputs
    else -> emptyList()
  }

  /** A row's own error: a typed error on it, a missing required subject, or an empty input slot. */
  private fun directlyErrored(target: Any, typed: Set<Any>): Boolean =
      target in typed ||
          (target is Node && target in diag.missingSubjects) ||
          slotsOfTarget(target).any { it in diag.emptySlots }

  /** A row reds when it errors directly, or — while collapsed — when any hidden descendant does. */
  private fun rowErrored(target: Any, collapsed: Boolean, typed: Set<Any>): Boolean =
      directlyErrored(target, typed) ||
          (collapsed && childTargets(target).any { subtreeErrored(it, typed) })

  private fun subtreeErrored(target: Any, typed: Set<Any>): Boolean =
      directlyErrored(target, typed) || childTargets(target).any { subtreeErrored(it, typed) }

  /** Canvas position of a tree entry: an effect's ring anchor, a subject triangle, or a node's centre. */
  private fun treeTargetPos(entry: TreeEntry): EditorLayout.P? = when (val target = entry.target) {
    is GlyphInstance -> {
      val i = tree.glyphs.indexOf(target)
      if (i >= 0) layout.effectAnchor(tree, layout.pos(tree), i) else entry.owner?.let { layout.subjectTriPos(it) }
    }
    is Node -> layout.pos(target)
    else -> null
  }

  /** The tree target under a canvas point (canvas→tree sync), or null. */
  private fun canvasTreeTarget(wx: Float, wy: Float): Any? {
    when (val hit = layout.glyphAt(wx, wy)) {
      is GlyphHit.EffectGlyph -> return tree.glyphs.getOrNull(hit.index)
      is GlyphHit.NodeHead -> return hit.node
      is GlyphHit.NodeSubject -> return hit.node.triangle // select the subject entry itself
      is GlyphHit.GapGlyph -> return null
      null -> {}
    }
    return layout.nodeAt(wx, wy)?.takeIf { it !== tree } // root is excluded from the tree
  }

  /** Scroll the (unfolded) tree so the row for [target] is visible. */
  private fun scrollTreeTo(target: Any) {
    val rows = buildTree()
    val i = rows.indexOfFirst { it.target === target }.takeIf { it >= 0 } ?: return
    val rowY = i * TreePanel.ROW_H
    val viewH = height - 2f * TreePanel.TOP - TreePanel.HEADER_H - TreePanel.BOTTOM_H
    if (rowY < treePanel.scroll) treePanel.scroll = rowY
    else if (rowY + TreePanel.ROW_H > treePanel.scroll + viewH) treePanel.scroll = rowY + TreePanel.ROW_H - viewH
    treePanel.scroll = treePanel.scroll.coerceIn(0f, treePanel.maxScroll(height, rows.size))
  }

  /** Tree-panel clicks: LMB chrome (unfold icon, header collapse, resize) + row select/fold (1.9/2b);
   *  RMB on a row deletes it (2c). Returns true to swallow any click landing inside the panel. */
  private fun handleTreeClick(mx: Float, my: Float, button: Int): Boolean {
    val left = button == GLFW.GLFW_MOUSE_BUTTON_LEFT
    if (left) {
      if (treePanel.iconAt(mx, my)) { treePanel.folded = false; return true }
      if (treePanel.headerAt(mx, my)) { treePanel.folded = true; return true }
      if (treePanel.resizeAt(mx, my, height)) { resizingTree = true; return true }
    }
    if (!treePanel.contains(mx, my, height)) return false
    if (treePanel.inStrip(mx, my, height)) return true // swallow strip clicks (toggles handled earlier)
    val rows = buildTree()
    val ri = treePanel.rowAt(mx, my, rows.size)
    if (ri >= 0) {
      val entry = rows[ri]
      if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
        deleteTarget(entry.target, entry.owner) // RMB row delete (2c)
      } else if (left) {
        // Fold-arrow column toggles collapse (2b); elsewhere selects + glides the camera (1.9).
        val ax = TreePanel.MARGIN + TreePanel.PAD + entry.depth * TreePanel.INDENT
        if (entry.hasChildren && mx >= ax && mx < ax + TreePanel.ARROW_W) {
          layout.toggleCollapse(entry.target) // fold/unfold; selection + scroll unchanged
        } else {
          blurComment() // switching selection blurs any open note
          selectedTreeTarget = entry.target
          treeTargetPos(entry)?.let { camera.centerOn(it.x, it.y, width / 2f, height / 2f) }
        }
      }
    }
    return true // swallow clicks inside the panel
  }

  // ── Per-node errors (#4) ───────────────────────────────────────────────────
  // Each typed compiler error is pinned to the editor element it came from (errorsByOrigin), drawn
  // as a red badge; the message box shows only for the selected element (or all, via the toggle).
  // MissingValue ("empty hole") is *not* badged — the ghost already indicates emptiness — so it is
  // filtered out, which also drops every OfSlot/missing-subject origin.
  private val ERR_RED = 0xFFFF6B6B.toInt()

  private fun errorBadges(): Map<EditorOrigin, List<CompileError>> =
      diag.errorsByOrigin
          .mapValues { (_, es) -> es.filterNot { it is CompileError.MissingValue } }
          .filterValues { it.isNotEmpty() }

  /** The selectable editor element an origin corresponds to (for selection-driven message display). */
  private fun originElement(o: EditorOrigin): Any? = when (o) {
    is EditorOrigin.OfNode -> o.node
    is EditorOrigin.OfEffect -> o.effect
    is EditorOrigin.OfSubject -> o.owner.triangle
    EditorOrigin.OfRoot -> tree
    is EditorOrigin.OfSlot -> null
  }

  private fun drawErrors(g: GuiGraphicsExtractor, dt: Float) {
    val badges = errorBadges()
    val keys = HashSet<EditorOrigin>().apply { addAll(badges.keys); addAll(errorAlpha.keys) }
    for (o in keys.toList()) {
      val es = badges[o]
      val anchor = originAnchorScreen(o)
      val present = es != null && anchor != null
      val boxShown = present && (showAllErrors || originElement(o) === selectedTreeTarget)
      val pA = approach(errorAlpha[o] ?: 0f, if (present) 1f else 0f, dt, FADE_RATE)
      val bA = approach(errorBoxAlpha[o] ?: 0f, if (boxShown) 1f else 0f, dt, FADE_RATE)
      if (pA <= 0.01f && !present) { errorAlpha.remove(o); errorBoxAlpha.remove(o); continue }
      errorAlpha[o] = pA; errorBoxAlpha[o] = bA
      val (sx, sy, rim) = anchor ?: continue
      if (es != null && pA * bA > 0.01f) {
        // Stack below the comment box when the same selected element shows both.
        val commentH = if (originElement(o) === selectedTreeTarget) shownCommentHeight(o) else 0
        drawErrorBox(g, sx, sy, rim, es, commentH, pA * bA)
      }
      if (pA * (1f - bA) > 0.01f) drawErrorBadge(g, sx, sy, rim, pA * (1f - bA)) // badge when unselected/fading
    }
  }

  /** Height of the comment box currently shown on [o]'s element, or 0 — used to stack the error box under it. */
  private fun shownCommentHeight(o: EditorOrigin): Int {
    val c = originElement(o)?.let { comments[it] } ?: return 0
    if (c.text.isEmpty() && !(showAllComments || c.target === selectedTreeTarget)) return 0
    return COMMENT_PAD * 2 + layoutComment(c.text).size * font.lineHeight + 4 // +gap
  }

  /** Red error chip, nudged tangentially off the outward rim so it reads apart from a gold comment chip. */
  private fun drawErrorBadge(g: GuiGraphicsExtractor, sx: Float, sy: Float, rim: Float, a: Float) {
    val (dx, dy) = outward(sx, sy)
    val bx = (sx + dx * (rim + 11f) - dy * 9f).toInt()
    val by = (sy + dy * (rim + 11f) + dx * 9f).toInt()
    g.fill(bx - 3, by - 3, bx + 3, by + 3, fade(0xFF3A1A1A.toInt(), a)) // dark chip backing
    g.fill(bx - 2, by - 2, bx + 2, by + 2, fade(ERR_RED, a)) // red error mark
  }

  private fun drawErrorBox(
      g: GuiGraphicsExtractor,
      sx: Float,
      sy: Float,
      rim: Float,
      es: List<CompileError>,
      yShift: Int,
      a: Float,
  ) {
    val lines = layoutComment(es.joinToString("\n") { "• $it" })
    val w = commentWidth(lines)
    val h = COMMENT_PAD * 2 + lines.size * font.lineHeight
    val (x, y0) = commentBoxXY(sx, sy, rim, w, h)
    val y = (y0 + yShift).coerceAtMost(height - h - 2)
    val (dx, dy) = outward(sx, sy)
    val rimX = sx + dx * rim
    val rimY = sy + dy * rim
    val nearX = if (dx >= 0f) x.toFloat() else (x + w).toFloat()
    EditorRenderer.overlayLine(g, rimX, rimY, nearX, (y + h / 2).toFloat(), fade(ERR_RED, a))
    g.fill(x, y, x + w, y + h, fade(0xE0200E0E.toInt(), a))
    g.outline(x, y, w, h, fade(ERR_RED, a))
    lines.forEachIndexed { i, line ->
      g.textRenderer()
          .accept(
              TextAlignment.LEFT,
              x + COMMENT_PAD,
              y + COMMENT_PAD + i * font.lineHeight,
              Component.literal(line.text).withColor(fade(0xFFF0C0C0.toInt(), a)),
          )
    }
  }

  override fun keyPressed(event: KeyEvent): Boolean {
    val c = focusedComment
    if (c != null) { // editing a comment captures navigation/edit keys (char input via charTyped)
      when (event.key()) {
        GLFW.GLFW_KEY_ESCAPE -> { blurComment(); return true }
        GLFW.GLFW_KEY_BACKSPACE -> {
          if (c.caret > 0) { c.text = c.text.removeRange(c.caret - 1, c.caret); c.caret-- }
          return true
        }
        GLFW.GLFW_KEY_DELETE -> {
          if (c.caret < c.text.length) c.text = c.text.removeRange(c.caret, c.caret + 1)
          return true
        }
        GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
          c.text = c.text.substring(0, c.caret) + "\n" + c.text.substring(c.caret); c.caret++
          return true
        }
        GLFW.GLFW_KEY_LEFT -> { if (c.caret > 0) c.caret--; return true }
        GLFW.GLFW_KEY_RIGHT -> { if (c.caret < c.text.length) c.caret++; return true }
        GLFW.GLFW_KEY_HOME -> { c.caret = 0; return true }
        GLFW.GLFW_KEY_END -> { c.caret = c.text.length; return true }
      }
      return super.keyPressed(event) // letters fall through to charTyped
    }
    // Esc deselects the current graph element before falling through to close the screen (1.8).
    if (event.key() == GLFW.GLFW_KEY_ESCAPE && selectedTreeTarget != null) {
      selectedTreeTarget = null
      return true
    }
    // C attaches/edits a comment on the selected element; no (commentable) selection → ignored (1.8).
    if (event.key() == GLFW.GLFW_KEY_C) {
      val sel = selectedTreeTarget
      if (commentable(sel)) {
        focusedComment = comments.getOrPut(sel!!) { Comment(sel) }
        focusedComment!!.caret = focusedComment!!.text.length
        swallowNextChar = true // the matching 'c' char event would otherwise type into the box
        return true
      }
    }
    return super.keyPressed(event)
  }

  override fun charTyped(event: CharacterEvent): Boolean {
    if (swallowNextChar) { swallowNextChar = false; return true }
    val c = focusedComment ?: return super.charTyped(event)
    val s = event.codepointAsString()
    c.text = c.text.substring(0, c.caret) + s + c.text.substring(c.caret)
    c.caret += s.length
    return true
  }

  override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
    val mx = event.x().toFloat()
    val my = event.y().toFloat()
    if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) toggleAt(mx, my)?.let {
      when (it) {
        Toggle.NOTES -> showAllComments = !showAllComments
        Toggle.ERRORS -> showAllErrors = !showAllErrors
      }
      return true
    }
    if (handleTreeClick(mx, my, event.button())) return true // tree panel sits above the canvas
    // The selected element's comment box sits above the canvas: a click on it focuses it (LMB) and
    // consumes; a click elsewhere blurs (discarding an empty note) and falls through to canvas handling.
    val onComment = commentAt(mx, my)
    if (onComment == null) blurComment()
    else if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
      focusedComment = onComment
      onComment.caret = onComment.text.length
      return true
    }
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
            revalidate()
          }
          held = null
          return true
        }
        if (beginCommit(wx, wy)) return true
        // Zoomed in + inside a working sub-region → draw a glyph stroke. Nodes are auto-placed now
        // (no dragging); empty canvas no longer captures strokes (1.8: comments are C).
        if (camera.scale >= GridRenderer.ZOOM_MIN) {
          layout.dropTargetAt(wx, wy)?.let { target ->
            startStroke(wx, wy)
            strokeTarget = target
            return true
          }
        }
        // Plain click on a circle/glyph selects it in the tree (canvas→tree); clicking an already-
        // selected target that has children folds/unfolds it (2b — like a double-click). Never unfolds
        // the panel.
        val target = canvasTreeTarget(wx, wy)
        if (target != null) {
          if (target === selectedTreeTarget && childTargets(target).isNotEmpty()) layout.toggleCollapse(target)
          else {
            blurComment() // switching selection blurs any open note
            selectedTreeTarget = target
            if (!treePanel.folded) scrollTreeTo(target)
          }
          return true
        }
        // Click on empty canvas (nothing hit) deselects the current element (1.8).
        blurComment()
        selectedTreeTarget = null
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
   * triangle; effect glyphs drop from the root. The canvas-only gap glyphs (embed/activation) are
   * handled inline; everything else goes through the shared [deleteTarget] (reused by the tree, 2c).
   */
  private fun deleteAt(wx: Float, wy: Float): Boolean =
      when (val hit = layout.glyphAt(wx, wy)) {
        is GlyphHit.EffectGlyph -> deleteTarget(hit.root.glyphs[hit.index], null)
        is GlyphHit.NodeHead -> deleteTarget(hit.node, null)
        is GlyphHit.NodeSubject -> deleteTarget(hit.node.triangle ?: return false, hit.node)
        is GlyphHit.GapGlyph -> { // root embed/activation slot — not in the tree
          if (hit.activation) hit.root.activation = null
          else { hit.root.embed?.let { EditorRenderer.killGlyph(it) }; hit.root.embed = null }
          revalidate()
          true
        }
        null -> false
      }

  /**
   * Remove a tree/canvas [target] — an effect [GlyphInstance], an argument [Node]/[NumberNode], or a
   * subject [GlyphInstance] (whose [owner] node holds it). Reuses the fade-out ([EditorRenderer.kill])
   * and ghost-retract ([EditorLayout.seedGhost]) animations, clears it from the selection, and
   * revalidates. The root itself can't be deleted. Returns true if something was removed (2c).
   */
  private fun deleteTarget(target: Any, owner: Node?): Boolean {
    when {
      target === tree -> return false
      target is Node -> { // argument node / number circle held in a slot: detach, fade, seed its ghost
        val slot = layout.slotHolding(target) // capture before detach cuts the link
        val p = layout.pos(target)
        tree.detach(target)
        EditorRenderer.kill(target) // whole subtree fades via its retained links + positions
        if (slot != null) {
          layout.refresh() // the vacated slot is now a ghost target
          layout.seedGhost(slot, p.x, p.y) // ghost eases out from where the node sat, not the centre
        }
      }
      target is GlyphInstance -> {
        val ei = tree.glyphs.indexOf(target)
        if (ei >= 0) { // an effect on the root ring
          target.inputs.mapNotNull { it.child }.forEach { EditorRenderer.kill(it) }
          EditorRenderer.killGlyph(target)
          tree.glyphs.removeAt(ei)
        } else if (owner != null && owner.triangle === target) { // a subject triangle
          target.inputs.mapNotNull { it.child }.forEach { EditorRenderer.kill(it) }
          EditorRenderer.killGlyph(target)
          owner.triangle = null
        } else return false
      }
      else -> return false
    }
    pruneComments() // drop notes on the deleted element and any of its now-unreachable descendants
    if (selectedTreeTarget === target) selectedTreeTarget = null
    revalidate()
    return true
  }

  /** Drop comments whose anchor is no longer reachable in the tree (after a delete). */
  private fun pruneComments() {
    if (comments.isEmpty()) return
    val live = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<Any, Boolean>())
    layout.allNodes().forEach { n -> live.add(n); n.triangle?.let { live.add(it) } }
    tree.glyphs.forEach { live.add(it) }
    comments.keys.retainAll(live)
    if (focusedComment?.let { it.target !in live } == true) focusedComment = null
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
        layout.refresh() // the new effect's argument ghosts now have target positions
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
        val ghost = layout.ghostPos(target.slot) // where the ghost sat — start the new node there
        if (isDigitGlyph(def.id)) {
          // First digit into a NUMBER slot creates a number circle (3.0); more digits append below.
          val num = target.slot.dropNumber(def.id)
          if (ghost != null) layout.seedAt(num, ghost.x, ghost.y)
          num.glyphs.last()
        } else {
          val child = target.slot.drop(def.id)
          if (ghost != null) layout.seedAt(child, ghost.x, ghost.y)
          layout.refresh() // the new child + its argument ghosts now have target positions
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
    if (treePanel.contains(mouseX.toFloat(), mouseY.toFloat(), height)) {
      val rows = buildTreeRows().size
      treePanel.scroll = (treePanel.scroll - scrollY.toFloat() * TreePanel.ROW_H * 2f)
          .coerceIn(0f, treePanel.maxScroll(height, rows))
      return true
    }
    if (scrollY != 0.0) {
      camera.zoomAt(mouseX.toFloat(), mouseY.toFloat(), if (scrollY > 0) 1.1f else 1f / 1.1f)
      return true
    }
    return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)
  }

  override fun mouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean {
    if (resizingTree) {
      treePanel.width = (event.x().toFloat() - TreePanel.MARGIN).coerceIn(TreePanel.MIN_W, TreePanel.MAX_W)
      return true
    }
    if (event.button() == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
      camera.pan(dragX.toFloat(), dragY.toFloat())
      return true
    }
    if (committing) {
      updateCommit(camera.toWorldX(event.x().toFloat()), camera.toWorldY(event.y().toFloat()))
      return true
    }
    if (strokeTarget != null) {
      appendStroke(camera.toWorldX(event.x().toFloat()), camera.toWorldY(event.y().toFloat()))
      return true
    }
    return super.mouseDragged(event, dragX, dragY)
  }

  override fun mouseReleased(event: MouseButtonEvent): Boolean {
    if (resizingTree) { resizingTree = false; return true }
    if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
      if (committing) {
        finishCommit()
        return true
      }
      if (strokeTarget != null) {
        finalizeStroke()
        strokeTarget = null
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

  /** Key-drift (sound system): rotates the scale; advanced once per completed stroke. */
  private var toneRoot = 0

  private fun playTone(tone: GlyphTone.Note, volume: Float = 0.25f) {
    val v = volume * (0.9f + Random.nextFloat() * 0.2f) // ±10% humanization so repeats aren't mechanical
    Minecraft.getInstance()
        .soundManager
        .play(SimpleSoundInstance.forUI(ModSounds.ADD_SEGMENT, tone.pitch, v))
  }

  /** Canonical (order-independent) key for the undirected segment between two grid nodes. */
  private fun edgeOf(a: Pair<Int, Int>, b: Pair<Int, Int>): Pair<Pair<Int, Int>, Pair<Int, Int>> =
      if (a.first < b.first || (a.first == b.first && a.second <= b.second)) a to b else b to a

  /** Begin a stroke (glyph or free) anchored at the grid node nearest the click. */
  private fun startStroke(wx: Float, wy: Float) {
    strokeCells.clear()
    drawnEdges.clear()
    strokeCells += nearestNode(wx, wy)
    playTone(GlyphTone.start(toneRoot)) // opening tonic on the start dot, in the current key
  }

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
    FORM_LOG.info("drawn form: \"{}\" ({} moves) -> {}", form.code, form.code.length, def?.id ?: "no match")
    val (text, rgb) =
        when {
          def == null -> "unrecognized" to FB_MISS
          def.role !in target.acceptedRoles -> "${short(def.id)} can't go here" to FB_ROLE
          target is DropTarget.NumberCircle && !isDigitGlyph(def.id) ->
              "${short(def.id)} isn't a digit" to FB_ROLE
          else -> {
            val placed = place(target, def)
            revalidate()
            placed?.let { EditorRenderer.flyIn(it, from.x, from.y) }
            "+${short(def.id)}" to FB_OK
          }
        }
    feedback =
        Feedback(text, rgb, anchor.first, anchor.second, System.currentTimeMillis() + FEEDBACK_MS)
  }

  private fun short(id: String): String = id.substringAfter(':')
}
