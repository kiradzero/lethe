package com.dzero.lethe.client.editor

import com.dzero.lethe.item.ModDataComponents
import com.dzero.lethe.item.RunicTabletItem
import com.dzero.lethe.spell.editor.ConditionNode
import com.dzero.lethe.spell.editor.EditorDiagnostics
import com.dzero.lethe.spell.editor.EditorReconstructor
import com.dzero.lethe.spell.editor.GambitNode
import com.dzero.lethe.spell.editor.GlyphInstance
import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.NumberNode
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.Slot
import com.dzero.lethe.spell.editor.clearIds
import com.dzero.lethe.spell.editor.detach
import com.dzero.lethe.spell.editor.validate
import com.dzero.lethe.spell.ir.SigilNode
import net.minecraft.world.InteractionHand
import com.dzero.lethe.spell.glyph.GlyphDef
import com.dzero.lethe.spell.glyph.GlyphRegistry
import com.dzero.lethe.spell.glyph.GlyphReturnKind
import com.dzero.lethe.spell.glyph.ValueType
import com.dzero.lethe.spell.attribute.ModAttributes
import com.dzero.lethe.spell.metrics.SpellMetrics
import kotlin.math.sin
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import org.lwjgl.glfw.GLFW

/**
 * The sigil-editing shell behind [SpellEditorScreen] — the camera/pan, the mandala [layout],
 * glyph-stroke capture and the Node/Slot mutation (`place`/`deleteTarget`/`revalidate`/`select`), the
 * tree panel, comment/error overlays, gambit/arg-swap gestures, metrics, and all input routing + the
 * render compose. Root-specific behaviour (the effect ring + activation glyphs, the commit arc, the
 * μ/ξ/φ HUD) lives in `open` hooks the subclass supplies — each defaults to a no-op so the base is inert
 * about the root. [T] is the concrete root type so a subclass gets typed access to its own root API.
 */
abstract class EditorShell<T : RootNode>(protected val tree: T, title: Component) : Screen(title) {

  protected var layout = EditorLayout(tree, 0f, 0f)

  // Left spell-tree panel (1.7).
  private val treePanel = TreePanel()
  // Selected tree target (a GlyphInstance effect or a Node), by identity; synced both ways (1.9).
  private var selectedTreeTarget: Any? = null

  protected val camera = Camera()
  // Shared screen-space anchor geometry for the comment (1.8) + error (#4) overlays. Suppliers, not
  // captured refs: [layout] is swapped in init, width/height change on resize.
  private val anchors = OverlayAnchors(camera, tree, { layout }, { width }, { height })

  // WASD pan + Q/E zoom — see [KeyPan]. Muted while a comment is being typed.
  private val keyPan = KeyPan(camera, { width }, { height }, { commentLayer.isEditing() })

  // Live glyph reorder (3.0): an in-progress LMB drag of one glyph within a multi-glyph circle — the
  // root effect ring (execution order) or a number circle (digit order).
  private var reorder: Reorder? = null

  private class Reorder(
      val list: MutableList<Any>,
      val element: Any,
      val number: NumberNode?,
      val condNode: ConditionNode? = null,
  )

  @Suppress("UNCHECKED_CAST")
  private fun asAny(list: MutableList<*>): MutableList<Any> = list as MutableList<Any>

  // Drag-swap a node's same-typed argument children (subtask 3) — see [ArgSwap].
  private val argSwap = ArgSwap(tree, camera, { layout }, ::revalidate)

  // Gambit modality (modal wiring aim + hover-only link flow) — see [GambitWiring].
  private val gambits =
      GambitWiring(tree, camera, { layout }, { wx, wy -> treeController.canvasTarget(wx, wy) }, ::revalidate)

  protected var diag = tree.validate() // recomputed on every placement (drags don't change validity)

  // Live spell metrics (ξ/μ + φ/P(drift) once paired with θ), recomputed alongside [diag].
  protected var metrics: SpellMetrics.Metrics? = null
  protected var theta = 0.0
  protected var maxMana = 0.0
  protected var maxRate = 0.0
  protected var manaDynamic = false
  protected var lastMetrics: SpellMetrics.Metrics? = null
  protected var lastManaDynamic = false
  // Metrics-driven ambient mood (subtask 5), recomputed with the snapshot; animation rides time.
  private var ambient = Ambient.CALM

  // Glyph-stroke capture (T3.2c/T3.3) — see [StrokeCapture].
  private val strokeCapture = StrokeCapture(camera, ::place, ::revalidate, ::isDigitGlyph, ::heldRecordedSubtree)

  private var lastT = -1f // previous frame's wall-clock seconds, for dt (S2)
  private val AUTO_RECENTER = true // idea 2: glide the camera to frame a freshly-sprouted working area
  private val ANCHOR_WEIGHT = 0.4f // glyph's weight in the recenter centroid (< 1 → lean toward children)

  private var initialized = false // first init() builds/loads; later inits (resize) keep tree + positions

  // Comments (item 1.8): node/effect/subject-anchored notes — see [CommentLayer].
  protected val commentLayer = CommentLayer(anchors, { font }, { layout }, tree)

  // Per-node errors (#4): red badges/boxes pinned to errored elements — see [ErrorOverlay].
  private val errorOverlay = ErrorOverlay(anchors, { font }, tree, { diag }, { height }, commentLayer::shownHeight)

  // Spell-tree panel (1.7/1.9/2b/2c) — see [TreeController]. Selection stays Screen-owned.
  private val treeController =
      TreeController(
          tree, treePanel, camera, { layout }, { diag }, errorOverlay,
          { selectedTreeTarget }, ::select, { t, o -> deleteTarget(t, o) }, { width }, { height })

  // ── root-specific hooks (default = inert; overridden per screen) ────────────────
  /** Build/load the root's content on first [init] (spell: draft/library; macro: the edited body). */
  protected open fun loadContent() {}
  /** Persist on close (spell: the draft file). */
  protected open fun persistOnClose() {}
  /** True while a root-owned modal gesture holds the pointer (spell: the commit arc). Suppresses hover. */
  protected open fun rootGestureActive(): Boolean = false
  /** Try to start a root gesture at world ([wx],[wy]) on LMB-down (spell: commit arc; macro: form draw). */
  protected open fun beginRootGesture(wx: Float, wy: Float): Boolean = false
  protected open fun dragRootGesture(wx: Float, wy: Float): Boolean = false
  protected open fun releaseRootGesture(): Boolean = false
  /** Draw root chrome above the canvas (spell: the commit tracer; macro: the form tracer). */
  protected open fun drawRootChrome(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, t: Float) {}
  /** Draw the metrics HUD (spell: μ/ξ/φ panel; macro: ξ only). */
  protected open fun drawMetricsHud(g: GuiGraphicsExtractor) {}
  /** Draw a top bar (spell: the book name/Save bar). */
  protected open fun drawTopBar(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, t: Float) {}
  /** Consume a key before the shared handling (spell: the book name field); null = not consumed. */
  protected open fun handleKeyPre(event: KeyEvent): Boolean? = null
  /** Consume a key after the shared handling, before falling through to close (spell: Esc → book). */
  protected open fun handleKeyPost(event: KeyEvent): Boolean = false
  protected open fun handleCharPre(event: CharacterEvent): Boolean? = null
  /** Consume a click before the shared handling (spell: the book bar). */
  protected open fun handleClickPre(mx: Float, my: Float, button: Int): Boolean = false
  /** Delete a non-tree root glyph under the cursor (spell: gap embed/activation; macro: the form). */
  protected open fun deleteRootGlyph(hit: GlyphHit): Boolean = false
  /** Tree-panel header title (spell: "Spell"; macro: "Macros"). */
  protected open fun treeTitle(): String = "Spell"
  /** Tree-panel header "!" flag (spell: uncastable; macro: also a colliding form). */
  protected open fun treeHeaderError(): Boolean = !diag.ready

  // ── shared lifecycle / selection ────────────────────────────────────────────────
  /** Canvas element under the cursor for the hover halo (subtask 2). */
  private fun hoveredTarget(mx: Float, my: Float): Any? {
    if (treePanel.contains(mx, my, height)) return null
    if (strokeCapture.active || rootGestureActive() || gambits.wiring || reorder != null || argSwap.active) return null
    return treeController.canvasTarget(camera.toWorldX(mx), camera.toWorldY(my))
  }

  /** Switch the selected element, blurring any open note (the single selection-write path, 1.8). */
  private fun select(target: Any?) {
    commentLayer.blur()
    selectedTreeTarget = target
  }

  override fun isPauseScreen(): Boolean = false

  override fun init() {
    if (initialized) return
    initialized = true
    layout = EditorLayout(tree, width / 2f, height * 0.6f)
    loadContent()
    val prefs = EditorPrefs.load() // tree panel fold/width persist across spells (1.7)
    treePanel.folded = prefs.treeFolded
    treePanel.width = prefs.treeWidth.coerceIn(TreePanel.MIN_W, TreePanel.MAX_W)
    revalidate()
  }

  // Recompute diagnostics and the metrics snapshot together so they never drift apart. The two phases
  // are root-specific (a macro validates/measures its body, not a spell) and so are open hooks; the
  // metrics-driven ambient mood is composed from the shared snapshot here, root-agnostic.
  protected fun revalidate() {
    diag = computeDiagnostics()
    refreshMetrics()
    ambient = Ambient.from(metrics ?: lastMetrics, theta, maxMana)
  }

  /** Lower + compile the tree to live diagnostics. Spell default; a macro validates its body instead. */
  protected open fun computeDiagnostics(): EditorDiagnostics = tree.validate()

  /** Refresh the metrics snapshot ([metrics]/[theta]/[maxMana]/[maxRate]/[manaDynamic]) from [diag].
   *  Spell default = full ξ/μ/φ against the caster's attributes; a macro overrides with ξ only. */
  protected open fun refreshMetrics() {
    val player = Minecraft.getInstance().player
    theta = player?.getAttributeValue(ModAttributes.THETA) ?: 0.0
    maxMana = player?.getAttributeValue(ModAttributes.MANA_MAX) ?: 0.0
    maxRate = player?.getAttributeValue(ModAttributes.MANA_RATE) ?: 0.0
    metrics = diag.sigil?.let { SpellMetrics.compute(it) }
    manaDynamic = diag.sigil?.effects?.any { e -> e.args.any { it.constValue() == null } } ?: false
    metrics?.let {
      lastMetrics = it
      lastManaDynamic = manaDynamic
    }
  }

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
      val edge = (a shl 24) or EditorTheme.EMBER_RGB
      val clear = EditorTheme.EMBER_RGB
      g.fillGradient(0, 0, width, h, edge, clear)
      g.fillGradient(0, height - h, width, height, clear, edge)
    }
  }

  override fun onClose() {
    EditorPrefs.save(treePanel.folded, treePanel.width) // remember the tree panel layout (1.7)
    persistOnClose()
    super.onClose()
  }

  // ── render ──────────────────────────────────────────────────────────────────────
  override fun extractRenderState(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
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
    keyPan.tick(dt)
    layout.tick(dt)
    drawAmbientBackground(g, t)

    GridRenderer.draw(g, camera, mouseX.toFloat(), mouseY.toFloat())
    gambits.update(dt, mouseX.toFloat(), mouseY.toFloat())
    // Feed the cursor to the active LMB gesture every frame rather than trusting mouseDragged: hold mode
    // has no button held, and a mid-stroke middle-click makes vanilla drop the LMB drag entirely (it
    // resets activeButton on the middle release). `isLeftPressed` keeps normal draws alive through that;
    // `append` only snaps a node when the cursor reaches one, so per-frame calls are idempotent.
    if (stickyDraw || Minecraft.getInstance().mouseHandler.isLeftPressed())
        dragWorld(camera.toWorldX(mouseX.toFloat()), camera.toWorldY(mouseY.toFloat()))

    val pose = g.pose()
    pose.pushMatrix()
    pose.translate(camera.panX, camera.panY)
    pose.scale(camera.scale)
    EditorRenderer.draw(g, layout, t, diag, false, camera.wobble(), dt, ambient, selectedTreeTarget, hoveredTarget(mouseX.toFloat(), mouseY.toFloat()))
    gambits.drawFlow(g)
    pose.popMatrix()

    commentLayer.draw(g, t, dt, selectedTreeTarget)
    strokeCapture.draw(g, mouseX, mouseY, t)
    drawRootChrome(g, mouseX, mouseY, t)
    if (stickyDraw) drawStickyIndicator(g, mouseX, mouseY)
    gambits.drawTracer(g, mouseX, mouseY, t)

    treePanel.draw(g, height, treeController.rows(), headerError = treeHeaderError(), title = treeTitle())
    drawMetricsHud(g)
    errorOverlay.draw(g, dt, selectedTreeTarget)
    drawShowAllButton(g) // after the panel BG so strip toggles aren't painted over (2c)
    drawTopBar(g, mouseX, mouseY, t)
  }

  // ── "show all" toggles (1.8 notes + #4 errors + gambit links) ─────────────────
  private enum class Toggle { NOTES, ERRORS, LINKS }

  private fun toggleRect(which: Toggle): FloatArray {
    val i = which.ordinal
    if (treePanel.folded) {
      val s = 16f
      val y = TreePanel.TOP + TreePanel.ICON + 4f + i * (s + 2f)
      return floatArrayOf(TreePanel.MARGIN, y, s, s)
    }
    val strip = treePanel.stripRect(height)
    val bw = (treePanel.width - 12f) / 3f
    val x = strip[0] + 3f + i * (bw + 3f)
    return floatArrayOf(x, strip[1] + 2f, bw, 14f)
  }

  private fun drawShowAllButton(g: GuiGraphicsExtractor) {
    drawToggle(g, toggleRect(Toggle.NOTES), "notes", "N", commentLayer.showAll, commentLayer.hasComments())
    drawToggle(g, toggleRect(Toggle.ERRORS), "errors", "!", errorOverlay.showAll, errorOverlay.hasErrors())
    drawToggle(g, toggleRect(Toggle.LINKS), "links", "G", gambits.showAll, gambits.hasGambits())
  }

  private fun drawToggle(
      g: GuiGraphicsExtractor, r: FloatArray, label: String, icon: String, on: Boolean, enabled: Boolean,
  ) {
    if (treePanel.folded && !enabled) return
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
    if (gambits.hasGambits() && hit(Toggle.LINKS)) return Toggle.LINKS
    return null
  }

  // ── input ─────────────────────────────────────────────────────────────────────
  override fun keyPressed(event: KeyEvent): Boolean {
    handleKeyPre(event)?.let { return it }
    if (commentLayer.isEditing()) return if (commentLayer.handleKey(event)) true else super.keyPressed(event)
    if (event.key() == GLFW.GLFW_KEY_ESCAPE && stickyDraw) {
      finishStickyDraw() // exiting hold mode commits whatever's drawn
      return true
    }
    if (event.key() == GLFW.GLFW_KEY_ESCAPE && gambits.cancel()) return true
    if (event.key() == GLFW.GLFW_KEY_ESCAPE && selectedTreeTarget != null) {
      selectedTreeTarget = null
      return true
    }
    if (event.key() == GLFW.GLFW_KEY_C && commentLayer.beginCommentOn(selectedTreeTarget)) return true
    if (keyPan.keyPressed(event.key())) return true
    if (handleKeyPost(event)) return true
    return super.keyPressed(event)
  }

  override fun keyReleased(event: KeyEvent): Boolean =
      if (keyPan.keyReleased(event.key())) true else super.keyReleased(event)

  override fun charTyped(event: CharacterEvent): Boolean {
    handleCharPre(event)?.let { return it }
    return if (commentLayer.handleChar(event)) true else super.charTyped(event)
  }

  override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
    val mx = event.x().toFloat()
    val my = event.y().toFloat()
    // Hold mode: any click (other than the middle-button pan) exits and commits whatever's drawn —
    // instant, no double-click check needed. Esc exits the same way (see keyPressed).
    if (stickyDraw && event.button() != GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
      finishStickyDraw()
      return true
    }
    if (handleClickPre(mx, my, event.button())) return true
    if (gambits.handleClick(mx, my, event.button())) return true
    if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) toggleAt(mx, my)?.let {
      when (it) {
        Toggle.NOTES -> commentLayer.toggleShowAll()
        Toggle.ERRORS -> errorOverlay.toggleShowAll()
        Toggle.LINKS -> gambits.toggleShowAll()
      }
      return true
    }
    if (treeController.handleClick(mx, my, event.button())) return true
    if (commentLayer.handleClick(mx, my, event.button(), selectedTreeTarget)) return true
    when (event.button()) {
      GLFW.GLFW_MOUSE_BUTTON_LEFT -> {
        val wx = camera.toWorldX(mx)
        val wy = camera.toWorldY(my)
        val target = treeController.canvasTarget(wx, wy)
        if (doubleClick) {
          if (target is GambitNode) { gambits.arm(target); return true }
          if (target != null && treeController.childTargets(target).isNotEmpty()) {
            layout.toggleCollapse(target)
            return true
          }
          // Empty drop target: enter hold mode — draw by moving, then Esc or any click commits it.
          if (camera.scale >= GridRenderer.ZOOM_MIN) {
            layout.dropTargetAt(wx, wy)?.let { dt ->
              strokeCapture.begin(wx, wy, dt)
              stickyDraw = true
              return true
            }
          }
        }
        layout.glyphAt(wx, wy)?.let(::armReorder)?.let { r ->
          reorder = r
          if (target != null && target !== selectedTreeTarget) {
            select(target)
            if (!treePanel.folded) treeController.scrollTo(target)
          }
          return true
        }
        if (argSwap.begin(wx, wy)) {
          if (target != null && target !== selectedTreeTarget) {
            select(target)
            if (!treePanel.folded) treeController.scrollTo(target)
          }
          return true
        }
        if (beginRootGesture(wx, wy)) return true
        if (camera.scale >= GridRenderer.ZOOM_MIN) {
          layout.dropTargetAt(wx, wy)?.let { dt ->
            strokeCapture.begin(wx, wy, dt)
            return true
          }
        }
        if (target != null) {
          select(target)
          if (!treePanel.folded) treeController.scrollTo(target)
          return true
        }
        select(null)
      }
      GLFW.GLFW_MOUSE_BUTTON_MIDDLE -> return true // consume so the drag pans the camera
      GLFW.GLFW_MOUSE_BUTTON_RIGHT -> {
        val wx = camera.toWorldX(mx); val wy = camera.toWorldY(my)
        if (gambits.unlink((layout.glyphAt(wx, wy) as? GlyphHit.NodeHead)?.node)) return true
        if (deleteAt(wx, wy)) return true
      }
    }
    return super.mouseClicked(event, doubleClick)
  }

  /** RMB delete (subtask 2): remove the glyph under the cursor, if any. */
  private fun deleteAt(wx: Float, wy: Float): Boolean =
      when (val hit = layout.glyphAt(wx, wy)) {
        is GlyphHit.EffectGlyph -> deleteTarget(hit.root.glyphs[hit.index], null)
        is GlyphHit.NumberDigit -> deleteDigit(hit.node, hit.index)
        is GlyphHit.NodeToken -> deleteToken(hit.node, hit.index)
        is GlyphHit.NodeHead -> deleteTarget(hit.node, null)
        is GlyphHit.GapGlyph -> deleteRootGlyph(hit) // root-specific (spell embed/activation)
        null -> false
      }

  private fun deleteDigit(node: NumberNode, index: Int): Boolean {
    val gi = node.glyphs.getOrNull(index) ?: return false
    EditorRenderer.killGlyph(gi)
    node.glyphs.removeAt(index)
    if (node.glyphs.isEmpty()) return deleteTarget(node, null)
    commentLayer.prune()
    revalidate()
    return true
  }

  private fun deleteToken(node: ConditionNode, index: Int): Boolean {
    if (node.removeToken(index) == null) return false
    commentLayer.prune()
    revalidate()
    return true
  }

  private fun armReorder(hit: GlyphHit): Reorder? =
      when (hit) {
        is GlyphHit.EffectGlyph -> Reorder(asAny(hit.root.glyphs), hit.root.glyphs[hit.index], null)
        // Digits reorder only when zoomed in to the circle; zoomed out, the grab falls through to an
        // arg-swap of the *whole* number node (it's then an operand like any other).
        is GlyphHit.NumberDigit ->
            if (camera.scale >= GridRenderer.ZOOM_MIN)
                Reorder(asAny(hit.node.glyphs), hit.node.glyphs[hit.index], hit.node)
            else null
        is GlyphHit.NodeToken -> Reorder(asAny(hit.node.tokens), hit.node.tokens[hit.index], null, hit.node)
        else -> null
      }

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
      layout.refresh()
      revalidate()
    }
  }

  /** Remove a tree/canvas [target] — an effect, an argument [Node]/[NumberNode]. The root can't be deleted. */
  protected fun deleteTarget(target: Any, owner: Node?): Boolean {
    when {
      target === tree -> return false
      target is Node -> {
        val slot = layout.slotHolding(target)
        val p = layout.pos(target)
        tree.detach(target)
        EditorRenderer.kill(target)
        if (slot != null) {
          layout.refresh()
          layout.seedGhost(slot, p.x, p.y)
        }
      }
      target is GlyphInstance -> {
        val ei = tree.glyphs.indexOf(target)
        if (ei >= 0) {
          target.inputs.mapNotNull { it.child }.forEach { EditorRenderer.kill(it) }
          EditorRenderer.killGlyph(target)
          tree.glyphs.removeAt(ei)
        } else return false
      }
      else -> return false
    }
    commentLayer.prune()
    if (selectedTreeTarget === target) selectedTreeTarget = null
    revalidate()
    return true
  }

  /** Apply a recognized stroke: gate by role, call the matching model mutator; returns the placed glyph. */
  /** The subtree recorded on the held Runic Tablet (off-hand first, then main), or null if none/blank. */
  private fun heldRecordedSubtree(): SigilNode? {
    val player = Minecraft.getInstance().player ?: return null
    for (hand in listOf(InteractionHand.OFF_HAND, InteractionHand.MAIN_HAND)) {
      val stack = player.getItemInHand(hand)
      if (stack.item is RunicTabletItem) stack.get(ModDataComponents.RECORDED_SUBTREE)?.let { return it }
    }
    return null
  }

  private fun place(target: DropTarget, def: GlyphDef): GlyphInstance? {
    if (def.role !in target.acceptedRoles) return null
    if (def.id == GlyphRegistry.GAMBIT.id &&
        target !is DropTarget.ValueSlot &&
        target !is DropTarget.IfCircle)
        return null
    // read_runic_tablet is replaced in place by the held tablet's recorded subtree — it never becomes a
    // node. Reconstruct, clear ids (the host renumbers on commit), and splice into the value slot.
    if (def.id == GlyphRegistry.READ_RUNIC_TABLET.id) {
      if (target !is DropTarget.ValueSlot) return null
      val subtree = heldRecordedSubtree() ?: return null
      val node = EditorReconstructor.reconstruct(subtree).also { clearIds(it) }
      val ghost = layout.ghostPos(target.slot)
      target.slot.child = node
      if (ghost != null) layout.seedAt(node, ghost.x, ghost.y)
      layout.refresh()
      val p = layout.pos(node)
      recenter(p.x, p.y, node.head?.inputs ?: emptyList())
      return node.head
    }
    return when (target) {
      is DropTarget.EffectRing -> {
        target.root.addEffect(def.id)
        val i = target.root.glyphs.lastIndex
        val eff = target.root.glyphs[i]
        layout.refresh()
        val a = layout.effectAnchor(target.root, layout.pos(target.root), i)
        recenter(a.x, a.y, eff.inputs)
        eff
      }
      is DropTarget.Gap -> {
        if (def.returnKind == GlyphReturnKind.ACTIVATION) target.root.activation = def.id
        else target.root.embed = GlyphInstance(def.id)
        null
      }
      is DropTarget.ValueSlot -> {
        val ghost = layout.ghostPos(target.slot)
        if (def.id == GlyphRegistry.GAMBIT.id) {
          val gambit = target.slot.dropGambit()
          if (ghost != null) layout.seedAt(gambit, ghost.x, ghost.y)
          layout.refresh()
          gambits.arm(gambit)
          gambit.head
        } else if (target.slot.type == ValueType.BOOL) {
          val cond = target.slot.dropCondition()
          cond.addToken(def.id)
          if (ghost != null) layout.seedAt(cond, ghost.x, ghost.y)
          layout.refresh()
          null
        } else if (isDigitGlyph(def.id)) {
          val num = target.slot.dropNumber(def.id)
          if (ghost != null) layout.seedAt(num, ghost.x, ghost.y)
          num.glyphs.last()
        } else {
          val child = target.slot.drop(def.id)
          if (ghost != null) layout.seedAt(child, ghost.x, ghost.y)
          layout.refresh()
          val p = layout.pos(child)
          recenter(p.x, p.y, child.head?.inputs ?: emptyList())
          child.head
        }
      }
      is DropTarget.NumberCircle -> {
        target.node.addDigit(def.id)
        target.node.glyphs.last()
      }
      is DropTarget.IfCircle -> {
        if (def.id == GlyphRegistry.GAMBIT.id) {
          val gambit = target.node.addGambitToken()
          layout.refresh()
          gambits.arm(gambit)
        } else target.node.addToken(def.id)
        null
      }
    }
  }

  /** True for the digit/sign/point glyphs that make up a number (3.0). */
  private fun isDigitGlyph(id: String): Boolean {
    val n = id.substringAfterLast(':')
    return n == "val_neg" || n == "val_dot" || (n.length == 5 && n.startsWith("val_") && n[4].isDigit())
  }

  /** Idea 2: glide the camera so the new working area is centred on screen. */
  private fun recenter(anchorX: Float, anchorY: Float, slots: List<Slot>) {
    if (!AUTO_RECENTER) return
    val ghosts = slots.mapNotNull { if (it.filled) null else layout.ghostPos(it) }
    if (ghosts.isEmpty()) return
    var sx = anchorX * ANCHOR_WEIGHT
    var sy = anchorY * ANCHOR_WEIGHT
    for (gp in ghosts) {
      sx += gp.x
      sy += gp.y
    }
    val w = ANCHOR_WEIGHT + ghosts.size
    camera.centerOn(sx / w, sy / w, width / 2f, height / 2f)
  }

  override fun mouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
    if (treeController.handleScroll(mouseX, mouseY, scrollY)) return true
    if (scrollY != 0.0) {
      camera.zoomAt(mouseX.toFloat(), mouseY.toFloat(), if (scrollY > 0) 1.1f else 1f / 1.1f)
      return true
    }
    return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)
  }

  override fun mouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean {
    if (treeController.handleDrag(event.x().toFloat())) return true
    // An active world gesture wins over the middle-button pan, so pressing middle mid-stroke can't
    // hijack the drag into a pan (the render tick keeps it alive past vanilla dropping the drag).
    val wx = camera.toWorldX(event.x().toFloat()); val wy = camera.toWorldY(event.y().toFloat())
    if (dragWorld(wx, wy)) return true
    if (event.button() == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
      camera.pan(dragX.toFloat(), dragY.toFloat())
      return true
    }
    return super.mouseDragged(event, dragX, dragY)
  }

  /** Route a world-space drag to the active LMB-held gesture (reorder / arg-swap / root / stroke). */
  private fun dragWorld(wx: Float, wy: Float): Boolean {
    reorder?.let {
      updateReorder(it, wx, wy)
      return true
    }
    if (argSwap.active) {
      argSwap.update(wx, wy)
      return true
    }
    if (dragRootGesture(wx, wy)) return true
    if (strokeCapture.active) {
      strokeCapture.append(wx, wy)
      return true
    }
    return false
  }

  // ── sticky draw: a "hold mode" flag for drawing a stroke hands-free (no button held) ──────
  // Normal mode: a double-click on an empty drop target begins a stroke and enters hold mode. Hold
  // mode: the cursor draws hands-free, and exiting in *any* way — Esc or any click — commits whatever's
  // drawn (match + place, or "unrecognized"). Lets a long glyph be drawn without holding the button.
  private var stickyDraw = false

  /** Exit hold mode, committing whatever is currently drawn (recognition runs, placing on a match). */
  private fun finishStickyDraw() {
    stickyDraw = false
    strokeCapture.finish()
  }

  /** A small cursor-following ring so the hold-mode (button-free) stroke is obviously live. */
  private fun drawStickyIndicator(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int) {
    g.textRenderer()
        .accept(TextAlignment.LEFT, mouseX + 8, mouseY - 4,
            Component.literal("○").withColor(EditorTheme.SELECTED).withoutShadow())
  }

  override fun mouseReleased(event: MouseButtonEvent): Boolean {
    if (treeController.endDrag()) return true
    // In hold mode the latching click's button-up is inert — the stroke is only placed/discarded later.
    if (stickyDraw && event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) return true
    if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
      reorder?.let {
        reorder = null
        return true
      }
      if (argSwap.active) {
        argSwap.finish()
        return true
      }
      if (releaseRootGesture()) return true
      if (strokeCapture.active) {
        strokeCapture.finish()
        return true
      }
    }
    return super.mouseReleased(event)
  }
}
