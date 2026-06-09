package com.dzero.lethe.client.editor

import com.dzero.lethe.client.render.Zappy
import com.dzero.lethe.client.render.ZappyElement
import com.dzero.lethe.client.render.ZappyMesh
import com.dzero.lethe.client.ui.FieldColors
import com.dzero.lethe.client.ui.TextField
import com.dzero.lethe.net.LethePackets
import com.dzero.lethe.net.OpenBookMsg
import com.dzero.lethe.net.SaveSpellMsg
import com.dzero.lethe.spell.editor.GlyphInstance
import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.NumberNode
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.SerializeResult
import com.dzero.lethe.spell.editor.Slot
import com.dzero.lethe.spell.editor.ConditionNode
import com.dzero.lethe.spell.editor.GambitNode
import com.dzero.lethe.spell.editor.canBindTo
import com.dzero.lethe.spell.editor.detach
import com.dzero.lethe.spell.editor.toSigilNode
import com.dzero.lethe.spell.editor.validate
import com.dzero.lethe.spell.glyph.GlyphDef
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.glyph.GlyphReturnKind
import com.dzero.lethe.spell.glyph.ValueType
import com.dzero.lethe.spell.attribute.ModAttributes
import com.dzero.lethe.spell.metrics.SpellMetrics
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import org.joml.Matrix3x2f
import org.lwjgl.glfw.GLFW

/**
 * Opens on an empty [RootNode] (M5.3.4): inner circle + open outer arc + empty triangle + empty
 * gap, authored from scratch with a throwaway click-take / click-drop palette ([Pane]). Click a
 * glyph name to *hold* it (right-click or re-click cancels), then click a canvas working
 * sub-region: if the glyph's role fits ([DropTarget.acceptedRoles]) it is placed via the matching
 * model mutator and live-sprouts. With nothing held, left-drag translates a circle and its whole
 * subtree rigidly. Retained-mode render.
 */
class SpellEditorScreen(private val bookContext: BookEditContext? = null) :
    Screen(Component.literal("Sigil Editor")) {

  private val tree = RootNode()
  private var layout = EditorLayout(tree, 0f, 0f)

  // Book mode (S4): a name field + Save button author straight into the server library. null
  // bookContext = the debug G editor (draft-file persistence, no Save).
  private val nameField = TextField(bookContext?.initialName ?: "", maxLen = 32)

  private val palette: List<GlyphDef> =
      GlyphRegistry.all().sortedWith(compareBy({ it.role.ordinal }, { it.id }))
  private val paletteLabels: List<String> = palette.map { shortId(it.id) }
  private lateinit var pane: Pane

  // Left spell-tree panel (1.7); debug glyph palette [pane] moves to the right.
  private val treePanel = TreePanel()
  // Selected tree target (a GlyphInstance effect or a Node), by identity; synced both ways (1.9).
  private var selectedTreeTarget: Any? = null

  private val camera = Camera()
  // Shared screen-space anchor geometry for the comment (1.8) + error (#4) overlays. Suppliers, not
  // captured refs: [layout] is swapped in init, width/height change on resize.
  private val anchors = OverlayAnchors(camera, tree, { layout }, { width }, { height })
  private var held: GlyphDef? = null

  // Currently-held WASD keys + the eased pan velocity (screen px/s) they drive, applied per frame.
  private val panKeys = mutableSetOf<Int>()
  private var panVelX = 0f
  private var panVelY = 0f

  // Live glyph reorder (3.0): an in-progress LMB drag of one glyph within a multi-glyph circle — the
  // root effect ring (execution order) or a number circle (digit order). [number] non-null = digit
  // drag. The owning list is spliced live as the cursor crosses slot boundaries.
  private var reorder: Reorder? = null

  // Holds the grabbed element generically: effect/digit glyphs ([GlyphInstance]) or condition tokens
  // ([Node]). [number]/[condNode] pick the slot-index function; the lists are erased to Any.
  private class Reorder(
      val list: MutableList<Any>,
      val element: Any,
      val number: NumberNode?,
      val condNode: ConditionNode? = null,
  ) {
    var moved = false // crossed at least one slot boundary → a real reorder, not a plain click
    var wasSelected = false // the grabbed element was already selected → release toggles collapse
    var selectTarget: Any? = null
  }

  @Suppress("UNCHECKED_CAST")
  private fun asAny(list: MutableList<*>): MutableList<Any> = list as MutableList<Any>

  // Gambit wiring: a just-placed (or re-armed) gambit reference whose binding is being aimed. Non-null
  // = wiring active → a live tracer follows the cursor (drawWiring), LMB binds to a legal source under
  // the cursor, RMB cancels (leaving it unbound), double-click on a gambit re-arms.
  private var wiring: GambitNode? = null

  // Gambit links are shown only on hover, as a particle flow source→gambit (no persistent wires).
  private val gambitFlow = GambitFlow()

  // Commit gesture (item 4): a 2-node confirm stroke over the ready arc; fills as drawn, cancels if
  // short.
  private var committing = false
  private var commitFrom: EditorLayout.P? = null // grabbed gap-edge handle (world)
  private var commitTo: EditorLayout.P? = null // the other gap-edge handle (world) — the target
  private var commitComplete = false
  private val COMMIT_OK =
      EditorTheme.READY // confirm line turns green when the chord reaches the far edge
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

  // Glyph-stroke capture (T3.2c/T3.3) — see [StrokeCapture]. place/short/isDigitGlyph stay here (model
  // mutation + label helpers); the capture only calls back into them.
  private val strokeCapture =
      StrokeCapture(camera, ::place, ::revalidate, ::isDigitGlyph)

  private var lastT = -1f // previous frame's wall-clock seconds, for dt (S2)
  private val AUTO_RECENTER =
      true // idea 2: glide the camera to frame a freshly-sprouted working area
  private val ANCHOR_WEIGHT =
      0.4f // glyph's weight in the recenter centroid (< 1 → lean toward children)

  private var initialized =
      false // first init() builds/loads; later inits (resize) keep tree + positions
  private var committed = false // commit deletes the draft instead of saving it

  // Comments (item 1.8): node/effect/subject-anchored notes — see [CommentLayer]. font/layout are
  // suppliers because the Screen sets `font` and swaps `layout` after fields are constructed.
  private val commentLayer = CommentLayer(anchors, { font }, { layout }, tree)

  // Per-node errors (#4): red badges/boxes pinned to errored elements — see [ErrorOverlay]. Stacks its
  // box under a comment box via CommentLayer.shownHeight; diag/font/height read live (suppliers).
  private val errorOverlay = ErrorOverlay(anchors, { font }, tree, { diag }, { height }, commentLayer::shownHeight)

  // Spell-tree panel (1.7/1.9/2b/2c) — see [TreeController]. Selection stays Screen-owned (canvas,
  // comments, errors key off it): read via { selectedTreeTarget }, written via ::select.
  private val treeController =
      TreeController(
          tree, treePanel, camera, { layout }, { diag }, errorOverlay,
          { selectedTreeTarget }, ::select, { t, o -> deleteTarget(t, o) }, { width }, { height })

  /** Switch the selected element, blurring any open note (the single selection-write path, 1.8). */
  private fun select(target: Any?) {
    commentLayer.blur()
    selectedTreeTarget = target
  }

  override fun isPauseScreen(): Boolean = false

  override fun init() {
    pane = Pane(width - 98f, 6f, 92f) // debug palette docked right (1.7: left is the tree panel)
    if (initialized) return
    initialized = true
    layout = EditorLayout(tree, width / 2f, height * 0.6f)
    // Book mode loads the library spell (never the draft file); the debug editor loads its draft.
    if (bookContext != null) {
      bookContext.payload?.let { commentLayer.loadFrom(EditorDraft.loadSpell(tree, it)) }
    } else {
      commentLayer.loadFrom(EditorDraft.load(tree, camera, layout))
    }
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
      val edge = (a shl 24) or EditorTheme.EMBER_RGB // warm ember, bright enough to read over the dark canvas
      val clear = EditorTheme.EMBER_RGB
      g.fillGradient(0, 0, width, h, edge, clear) // top edge fades inward
      g.fillGradient(0, height - h, width, height, clear, edge) // bottom edge
    }
  }

  /**
   * Save the in-progress draft on close, or drop it once committed / when there's nothing to keep.
   */
  override fun onClose() {
    EditorPrefs.save(treePanel.folded, treePanel.width) // remember the tree panel layout (1.7)
    // The draft file belongs to the debug editor only; book spells live server-side.
    if (bookContext == null) {
      if (committed || !hasContent()) EditorDraft.clear()
      else EditorDraft.capture(tree, commentLayer.captureMap(), camera, layout.collapsedTargets())
    }
    super.onClose()
  }

  private fun hasContent(): Boolean =
      tree.glyphs.isNotEmpty() ||
          tree.embed != null ||
          tree.spellConditions.isNotEmpty() ||
          commentLayer.hasComments()

  // ── book mode: name field + Save (S4) ────────────────────────────────────────
  private val editorField =
      FieldColors(EditorTheme.OVERLAY_BG, EditorTheme.MUTED, EditorTheme.SELECTED, EditorTheme.INK, EditorTheme.FAINT, EditorTheme.INK)

  private fun nameBox() = intArrayOf(width / 2 - 99, 6, 150, 16)
  private fun saveBox() = intArrayOf(width / 2 + 56, 6, 44, 16)
  private fun inBox(b: IntArray, mx: Int, my: Int) = mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3]

  /** Serialise the tree and save it to the server library, then reopen the book with fresh data. */
  private fun doSave() {
    val ctx = bookContext ?: return
    val name = nameField.text.trim()
    if (name.isEmpty()) {
      nameField.focus()
      return
    }
    // The server's open = true reply reopens the book with the saved spell (no separate command).
    LethePackets.saveSpell.send(SaveSpellMsg(ctx.spellId, name, EditorDraft.serializeSpell(tree, commentLayer.captureMap())))
    committed = true
  }

  private fun renderBookBar(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, time: Float) {
    if (bookContext == null) return
    val nb = nameBox()
    nameField.render(g, nb[0], nb[1], nb[2], nb[3], "spell name…", time, editorField)
    val sb = saveBox()
    val hov = inBox(sb, mouseX, mouseY)
    g.fill(sb[0], sb[1], sb[0] + sb[2], sb[1] + sb[3], if (hov) EditorTheme.TOGGLE_ON_BG else EditorTheme.OVERLAY_BG)
    g.outline(sb[0], sb[1], sb[2], sb[3], if (hov) EditorTheme.SELECTED else EditorTheme.MUTED)
    g.textRenderer()
        .accept(TextAlignment.CENTER, sb[0] + sb[2] / 2, sb[1] + (sb[3] - font.lineHeight) / 2, Component.literal("Save").withColor(EditorTheme.READY))
  }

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
    applyKeyboardPan(dt) // after update: adds on top of any zoom-anchor-derived pan this frame
    layout.tick(dt)
    drawAmbientBackground(g, t)

    // Drawing grid sits behind the graph (dots show through open circle interiors), screen-space.
    GridRenderer.draw(g, camera, mouseX.toFloat(), mouseY.toFloat())

    // Canvas is drawn through the camera (world space); the palette/errors stay in screen space.
    // Gambit link particle flow: stream source→gambit for the link(s) under the cursor (hover a source →
    // all its gambits; hover a gambit → its own). Updated here, drawn on top within the camera pose.
    val hoverNode = treeController.canvasTarget(camera.toWorldX(mouseX.toFloat()), camera.toWorldY(mouseY.toFloat())) as? Node
    gambitFlow.update(dt, layout, activeGambits(hoverNode))

    val pose = g.pose()
    pose.pushMatrix()
    pose.translate(camera.panX, camera.panY)
    pose.scale(camera.scale)
    EditorRenderer.draw(g, layout, t, diag, false, camera.wobble(), dt, ambient)
    gambitFlow.draw(g, layout) // particles above the graph, world space
    pose.popMatrix()

    commentLayer.draw(g, t, dt, selectedTreeTarget)
    strokeCapture.draw(g, mouseX, mouseY, t)
    drawCommitLine(g, mouseX, mouseY, t)
    drawWiring(g, mouseX, mouseY, t)

    val hovered = pane.rowAt(mouseX.toFloat(), mouseY.toFloat(), palette.size) ?: -1
    val selected = held?.let { palette.indexOf(it) } ?: -1
    pane.draw(g, paletteLabels, selected, hovered)

    treePanel.draw(g, height, treeController.rows(), headerError = !diag.ready)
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
    errorOverlay.draw(g, dt, selectedTreeTarget)
    drawShowAllButton(g) // after the panel BG so strip toggles aren't painted over (2c)
    held?.let {
      g.textRenderer()
          .accept(TextAlignment.LEFT, mouseX + 8, mouseY - 4, Component.literal(shortId(it.id)))
    }
    renderBookBar(g, mouseX, mouseY, t)
  }

  // ── "show all" toggles (1.8 notes + #4 errors) ────────────────────────────────
  // Both live in the tree's bottom strip when it is unfolded; a floating fallback (bottom-right) keeps
  // them reachable while the tree is folded. A toggle is disabled (dim, non-clickable) when there is
  // nothing to show all of.
  private enum class Toggle { NOTES, ERRORS }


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
    drawToggle(g, toggleRect(Toggle.NOTES), "notes", "N", commentLayer.showAll, commentLayer.hasComments())
    drawToggle(g, toggleRect(Toggle.ERRORS), "errors", "!", errorOverlay.showAll, errorOverlay.hasErrors())
  }

  private fun drawToggle(
      g: GuiGraphicsExtractor, r: FloatArray, label: String, icon: String, on: Boolean, enabled: Boolean,
  ) {
    if (treePanel.folded && !enabled) return // no dead icon button when folded
    val x = r[0].toInt(); val y = r[1].toInt(); val w = r[2].toInt(); val h = r[3].toInt()
    val border = when { !enabled -> EditorTheme.TOGGLE_DISABLED_BORDER; on -> EditorTheme.SELECTED; else -> EditorTheme.MUTED }
    val ink = when { !enabled -> EditorTheme.TOGGLE_DISABLED_INK; on -> EditorTheme.SELECTED; else -> EditorTheme.TOGGLE_OFF_INK }
    g.fill(x, y, x + w, y + h, if (on && enabled) EditorTheme.TOGGLE_ON_BG else EditorTheme.OVERLAY_BG_DIM)
    g.outline(x, y, w, h, border)
    if (treePanel.folded)
        g.textRenderer().accept(TextAlignment.CENTER, x + w / 2, y + (h - font.lineHeight) / 2 + 1, Component.literal(icon).withColor(ink))
    else
        g.textRenderer().accept(TextAlignment.LEFT, x + 5, y + 3, Component.literal("$label: ${if (on) "all" else "sel"}").withColor(ink))
  }

  private fun toggleAt(mx: Float, my: Float): Toggle? {
    fun hit(t: Toggle): Boolean { val r = toggleRect(t); return mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3] }
    if (commentLayer.hasComments() && hit(Toggle.NOTES)) return Toggle.NOTES
    if (errorOverlay.hasErrors() && hit(Toggle.ERRORS)) return Toggle.ERRORS
    return null
  }

  /**
   * The confirm stroke (item 4): a short zappy line from the start node to the cursor, gold while
   * drawing, green once the 2-node step completes (release to commit).
   */
  private fun drawCommitLine(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, t: Float) {
    val start = commitFrom ?: return
    val sx = camera.toScreenX(start.x)
    val sy = camera.toScreenY(start.y)
    val col = if (commitComplete) COMMIT_OK else EditorTheme.STROKE
    val mesh = ZappyMesh()
    val bare = floatArrayOf(sx, sy, mouseX.toFloat(), mouseY.toFloat())
    val pts = Zappy.makeZappy(bare, variance = StrokeCapture.STROKE_VARIANCE, seed = 11.0, time = t)
    Zappy.drawLineSeq(mesh, pts, StrokeCapture.STROKE_W_OUTER, col)
    Zappy.drawLineSeq(mesh, pts, StrokeCapture.STROKE_W_INNER, Zappy.screen(col))
    Zappy.drawSpot(mesh, sx, sy, StrokeCapture.STROKE_W_OUTER * 0.6f, Zappy.dodge(col))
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
   * Live gambit wiring tracer (subtask 3c): a zappy line from the gambit being wired to the cursor,
   * coloured by the source legality of the node under the cursor — faint (no node), red (incompatible),
   * green (a legal source). The routed, non-circle-crossing render of a *bound* wire is subtask 5.
   */
  private fun drawWiring(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, t: Float) {
    val gambit = wiring ?: return
    val from = layout.pos(gambit)
    val sx = camera.toScreenX(from.x)
    val sy = camera.toScreenY(from.y)
    val cand = treeController.canvasTarget(camera.toWorldX(mouseX.toFloat()), camera.toWorldY(mouseY.toFloat())) as? Node
    val col =
        when {
          cand == null -> EditorTheme.MUTED // no node under the cursor
          tree.canBindTo(gambit, cand) -> EditorTheme.READY // a legal source
          else -> EditorTheme.ERROR // a node, but not a legal source
        }
    val mesh = ZappyMesh()
    val bare = floatArrayOf(sx, sy, mouseX.toFloat(), mouseY.toFloat())
    val pts = Zappy.makeZappy(bare, variance = StrokeCapture.STROKE_VARIANCE, seed = 13.0, time = t)
    Zappy.drawLineSeq(mesh, pts, StrokeCapture.STROKE_W_OUTER, col)
    Zappy.drawLineSeq(mesh, pts, StrokeCapture.STROKE_W_INNER, Zappy.screen(col))
    Zappy.drawSpot(mesh, sx, sy, StrokeCapture.STROKE_W_OUTER * 0.6f, Zappy.dodge(col))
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

  override fun keyPressed(event: KeyEvent): Boolean {
    // Book-mode name field captures input while focused (Enter saves, Esc unfocuses).
    if (bookContext != null && nameField.focused) {
      when (event.key()) {
        GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> doSave()
        GLFW.GLFW_KEY_ESCAPE -> nameField.blur()
        else -> nameField.keyPressed(event)
      }
      return true
    }
    // Editing a comment captures navigation/edit keys; letters fall through to charTyped.
    if (commentLayer.isEditing()) return if (commentLayer.handleKey(event)) true else super.keyPressed(event)
    // Esc cancels an active gambit wiring first (leaving the gambit unbound), before deselect/close.
    if (event.key() == GLFW.GLFW_KEY_ESCAPE && wiring != null) {
      wiring = null
      return true
    }
    // Esc deselects the current graph element before falling through to close the screen (1.8).
    if (event.key() == GLFW.GLFW_KEY_ESCAPE && selectedTreeTarget != null) {
      selectedTreeTarget = null
      return true
    }
    // C attaches/edits a comment on the selected element; no (commentable) selection → ignored (1.8).
    if (event.key() == GLFW.GLFW_KEY_C && commentLayer.beginCommentOn(selectedTreeTarget)) return true
    // WASD pans the canvas (held = continuous, applied each frame in extractRenderState).
    if (event.key() in PAN_KEYS) {
      panKeys += event.key()
      return true
    }
    // Book mode: Esc returns to the book (reopen the held spellbook) instead of closing to the world.
    if (event.key() == GLFW.GLFW_KEY_ESCAPE && bookContext != null) {
      LethePackets.openBook.send(OpenBookMsg())
      return true
    }
    return super.keyPressed(event)
  }

  override fun keyReleased(event: KeyEvent): Boolean =
      if (panKeys.remove(event.key())) true else super.keyReleased(event)

  override fun charTyped(event: CharacterEvent): Boolean =
      if (bookContext != null && nameField.focused) nameField.charTyped(event)
      else if (commentLayer.handleChar(event)) true else super.charTyped(event)

  /**
   * Continuous WASD camera pan (screen-space, like MMB drag): the viewport moves toward the held key,
   * diagonal-normalized. The velocity *eases* toward the input (slight acceleration on press, friction
   * glide on release). Since the exponential glide is asymptotic, the idle tail is truncated toward
   * zero with floor/ceil so the camera halts cleanly instead of trembling sub-pixel forever. Suppressed
   * while a comment is being typed.
   */
  private fun applyKeyboardPan(dt: Float) {
    var dx = 0f
    var dy = 0f
    if (!commentLayer.isEditing()) {
      if (GLFW.GLFW_KEY_A in panKeys) dx += 1f
      if (GLFW.GLFW_KEY_D in panKeys) dx -= 1f
      if (GLFW.GLFW_KEY_W in panKeys) dy += 1f
      if (GLFW.GLFW_KEY_S in panKeys) dy -= 1f
    }
    val len = hypot(dx, dy)
    val held = len > 0f
    val tvx = if (held) dx / len * PAN_SPEED else 0f // target velocity: full speed held, 0 when released
    val tvy = if (held) dy / len * PAN_SPEED else 0f
    val rate = if (held) PAN_ACCEL_RATE else PAN_FRICTION_RATE
    panVelX = approach(panVelX, tvx, dt, rate)
    panVelY = approach(panVelY, tvy, dt, rate)
    if (!held) { // truncate toward zero → sub-1-px/s tail snaps to a dead stop (no tremor)
      panVelX = if (panVelX >= 0f) floor(panVelX) else ceil(panVelX)
      panVelY = if (panVelY >= 0f) floor(panVelY) else ceil(panVelY)
    }
    if (panVelX != 0f || panVelY != 0f) camera.pan(panVelX * dt, panVelY * dt)

    // Q/E zoom about the screen centre (continuous while held), alongside WASD pan.
    if (!commentLayer.isEditing()) {
      var zf = 0f
      if (GLFW.GLFW_KEY_E in panKeys) zf += 1f
      if (GLFW.GLFW_KEY_Q in panKeys) zf -= 1f
      if (zf != 0f)
          camera.zoomAt(width / 2f, height / 2f, Math.exp((zf * ZOOM_KEY_RATE * dt).toDouble()).toFloat())
    }
  }

  override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
    val mx = event.x().toFloat()
    val my = event.y().toFloat()
    // Book-mode top bar: Save button / name field; clicking elsewhere unfocuses the field.
    if (bookContext != null) {
      val imx = mx.toInt()
      val imy = my.toInt()
      if (inBox(saveBox(), imx, imy)) {
        doSave()
        return true
      }
      if (inBox(nameBox(), imx, imy)) {
        nameField.focus()
        return true
      }
      nameField.blur()
    }
    // Gambit wiring is modal: LMB binds to a legal source under the cursor (no-op + keep aiming if
    // illegal), RMB cancels (leaving the gambit unbound, does NOT delete under the cursor). MMB falls
    // through so the canvas can still pan while aiming.
    wiring?.let { gambit ->
      when (event.button()) {
        GLFW.GLFW_MOUSE_BUTTON_LEFT -> {
          val cand = treeController.canvasTarget(camera.toWorldX(mx), camera.toWorldY(my)) as? Node
          if (cand != null && tree.canBindTo(gambit, cand)) {
            gambit.source = cand
            wiring = null
            revalidate()
          }
          return true
        }
        GLFW.GLFW_MOUSE_BUTTON_RIGHT -> {
          wiring = null
          return true
        }
      }
    }
    if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) toggleAt(mx, my)?.let {
      when (it) {
        Toggle.NOTES -> commentLayer.toggleShowAll()
        Toggle.ERRORS -> errorOverlay.toggleShowAll()
      }
      return true
    }
    if (treeController.handleClick(mx, my, event.button())) return true // tree panel sits above the canvas
    // The selected element's comment box sits above the canvas: a left-click on it focuses it and
    // consumes; a click elsewhere blurs (discarding an empty note) and falls through to canvas handling.
    if (commentLayer.handleClick(mx, my, event.button(), selectedTreeTarget)) return true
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
        // Grab an effect or digit glyph for a live reorder within its circle. Selection + collapse-on-
        // reclick are preserved (the latter decided on release if no drag happened).
        layout.glyphAt(wx, wy)?.let(::armReorder)?.let { r ->
          reorder = r
          val target = treeController.canvasTarget(wx, wy)
          r.selectTarget = target
          r.wasSelected = target != null && target === selectedTreeTarget
          if (target != null && !r.wasSelected) {
            select(target)
            if (!treePanel.folded) treeController.scrollTo(target)
          }
          return true
        }
        if (beginCommit(wx, wy)) return true
        // Zoomed in + inside a working sub-region → draw a glyph stroke. Nodes are auto-placed now
        // (no dragging); empty canvas no longer captures strokes (1.8: comments are C).
        if (camera.scale >= GridRenderer.ZOOM_MIN) {
          layout.dropTargetAt(wx, wy)?.let { target ->
            strokeCapture.begin(wx, wy, target)
            return true
          }
        }
        // Plain click on a circle/glyph selects it in the tree (canvas→tree); clicking an already-
        // selected target that has children folds/unfolds it (2b — like a double-click). Never unfolds
        // the panel.
        val target = treeController.canvasTarget(wx, wy)
        if (doubleClick && target is GambitNode) { // re-arm wiring to rebind an existing gambit
          wiring = target
          return true
        }
        if (target != null) {
          if (target === selectedTreeTarget && treeController.childTargets(target).isNotEmpty()) layout.toggleCollapse(target)
          else {
            select(target) // blur any open note + set selection
            if (!treePanel.folded) treeController.scrollTo(target)
          }
          return true
        }
        // Click on empty canvas (nothing hit) deselects the current element (1.8).
        select(null)
      }
      GLFW.GLFW_MOUSE_BUTTON_MIDDLE -> return true // consume so the drag pans the camera
      GLFW.GLFW_MOUSE_BUTTON_RIGHT -> {
        if (held != null) {
          held = null
          return true
        }
        val wx = camera.toWorldX(mx); val wy = camera.toWorldY(my)
        // RMB on a gambit glyph: a linked one is unlinked (stays, ready to re-wire); an unlinked one is
        // deleted (falls through to deleteAt). Other glyphs delete as usual.
        (layout.glyphAt(wx, wy) as? GlyphHit.NodeHead)?.node?.let { nd ->
          if (nd is GambitNode && nd.source != null) { nd.source = null; revalidate(); return true }
        }
        if (deleteAt(wx, wy)) return true
      }
    }
    return super.mouseClicked(event, doubleClick)
  }

  /** Gambit links to animate this frame: every visible gambit whose source or self is the [hovered] node
   *  (hover a source → all its gambits stream; hover a gambit → just its own). */
  private fun activeGambits(hovered: Node?): List<GambitNode> {
    if (hovered == null) return emptyList()
    return layout.visibleNodes().filterIsInstance<GambitNode>().filter { it === hovered || it.source === hovered }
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
        is GlyphHit.NumberDigit -> deleteDigit(hit.node, hit.index)
        is GlyphHit.NodeToken -> deleteToken(hit.node, hit.index)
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
   * Remove one digit/sign/point from a number circle (3.0): RMB takes the glyph under the cursor, not
   * the whole number. Emptying the circle detaches the now-bare [NumberNode] (with the usual fade +
   * ghost via [deleteTarget]). Returns true (a digit was hit).
   */
  private fun deleteDigit(node: NumberNode, index: Int): Boolean {
    val gi = node.glyphs.getOrNull(index) ?: return false
    EditorRenderer.killGlyph(gi)
    node.glyphs.removeAt(index)
    if (node.glyphs.isEmpty()) return deleteTarget(node, null)
    commentLayer.prune()
    revalidate()
    return true
  }

  /**
   * Remove one condition token from an if_else circle (per-glyph delete, like a number digit): RMB
   * takes the token under the cursor, not the whole node (the centre glyph does that). The node stays
   * even when its condition empties — it is still a valid container awaiting a new condition.
   */
  private fun deleteToken(node: ConditionNode, index: Int): Boolean {
    if (node.removeToken(index) == null) return false
    commentLayer.prune()
    revalidate()
    return true
  }

  /** Arm a live reorder if [hit] is a glyph in a multi-glyph circle (effect ring / number circle). */
  private fun armReorder(hit: GlyphHit): Reorder? =
      when (hit) {
        is GlyphHit.EffectGlyph -> Reorder(asAny(hit.root.glyphs), hit.root.glyphs[hit.index], null)
        is GlyphHit.NumberDigit -> Reorder(asAny(hit.node.glyphs), hit.node.glyphs[hit.index], hit.node)
        is GlyphHit.NodeToken -> Reorder(asAny(hit.node.tokens), hit.node.tokens[hit.index], null, hit.node)
        else -> null
      }

  /**
   * Drag step of a live reorder: splice the grabbed glyph to the slot the cursor is nearest, then
   * reflow (the ring/digits ease to the new order) and revalidate (digit order changes the literal's
   * value → metrics; effect order is execution order). A no-op until the cursor crosses a boundary.
   */
  private fun updateReorder(r: Reorder, wx: Float, wy: Float) {
    val cur = r.list.indexOf(r.element)
    if (cur < 0) {
      reorder = null
      return
    }
    val tgt =
        r.number?.let { layout.digitSlotAt(it, wx, wy) }
            ?: r.condNode?.let { layout.conditionSlotAt(it, wx, wy) }
            ?: layout.effectSlotAt(wx, wy)
    if (tgt != cur && tgt in r.list.indices) {
      r.list.removeAt(cur)
      r.list.add(tgt, r.element)
      r.moved = true
      layout.refresh()
      revalidate()
    }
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
    commentLayer.prune() // drop notes on the deleted element and any of its now-unreachable descendants
    if (selectedTreeTarget === target) selectedTreeTarget = null
    revalidate()
    return true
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
    if (def.id == GlyphRegistry.GAMBIT.id && target !is DropTarget.ValueSlot) return null // gambit fills only a value slot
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
        if (def.id == GlyphRegistry.GAMBIT.id) {
          // A gambit lands unbound and immediately enters wiring mode (aim its source).
          val gambit = target.slot.dropGambit()
          if (ghost != null) layout.seedAt(gambit, ghost.x, ghost.y)
          layout.refresh()
          wiring = gambit
          gambit.head
        } else if (target.slot.type == ValueType.BOOL) {
          // First glyph into a condition (BOOL) slot creates the ConditionNode; more append as tokens
          // (it then hit-tests as an IfCircle). Symmetric with the number-circle path above.
          val cond = target.slot.dropCondition()
          cond.addToken(def.id)
          if (ghost != null) layout.seedAt(cond, ghost.x, ghost.y)
          layout.refresh()
          null
        } else if (isDigitGlyph(def.id)) {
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
      is DropTarget.IfCircle -> { // append a condition token; it fades in via the token ring anim
        target.node.addToken(def.id)
        null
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
    if (treeController.handleScroll(mouseX, mouseY, scrollY)) return true
    if (scrollY != 0.0) {
      camera.zoomAt(mouseX.toFloat(), mouseY.toFloat(), if (scrollY > 0) 1.1f else 1f / 1.1f)
      return true
    }
    return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)
  }

  override fun mouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean {
    if (treeController.handleDrag(event.x().toFloat())) return true
    if (event.button() == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
      camera.pan(dragX.toFloat(), dragY.toFloat())
      return true
    }
    reorder?.let {
      updateReorder(it, camera.toWorldX(event.x().toFloat()), camera.toWorldY(event.y().toFloat()))
      return true
    }
    if (committing) {
      updateCommit(camera.toWorldX(event.x().toFloat()), camera.toWorldY(event.y().toFloat()))
      return true
    }
    if (strokeCapture.active) {
      strokeCapture.append(camera.toWorldX(event.x().toFloat()), camera.toWorldY(event.y().toFloat()))
      return true
    }
    return super.mouseDragged(event, dragX, dragY)
  }

  override fun mouseReleased(event: MouseButtonEvent): Boolean {
    if (treeController.endDrag()) return true
    if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
      reorder?.let { r ->
        reorder = null
        // A grab that never crossed a slot boundary is a plain click: re-clicking an already-selected
        // collapsible element toggles its collapse, matching mouseClicked's canvas behavior.
        val t = r.selectTarget
        if (!r.moved && r.wasSelected && t != null && treeController.childTargets(t).isNotEmpty())
            layout.toggleCollapse(t)
        return true
      }
      if (committing) {
        finishCommit()
        return true
      }
      if (strokeCapture.active) {
        strokeCapture.finish()
        return true
      }
    }
    return super.mouseReleased(event)
  }

  private companion object {
    const val PAN_SPEED = 900f // max keyboard pan speed, screen-space px/s
    const val PAN_ACCEL_RATE = 12f // velocity ease rate while held (ramp-up)
    const val PAN_FRICTION_RATE = 9f // velocity ease rate toward 0 once released (glide)
    const val ZOOM_KEY_RATE = 2.2f // keyboard zoom rate (E in / Q out): e^(rate·dt) per frame
    val PAN_KEYS =
        setOf(
            GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_D,
            GLFW.GLFW_KEY_Q, GLFW.GLFW_KEY_E, // Q/E zoom about the screen centre, alongside WASD pan
        )
  }
}
