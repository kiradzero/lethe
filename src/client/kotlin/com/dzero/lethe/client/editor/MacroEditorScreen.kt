package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.MacroRoot
import com.dzero.lethe.spell.editor.SerializeResult
import com.dzero.lethe.spell.editor.bodyToSigilNode
import com.dzero.lethe.spell.editor.validateMacro
import com.dzero.lethe.spell.glyph.GlyphForm
import com.dzero.lethe.spell.glyph.GlyphRole
import com.dzero.lethe.spell.ir.SigilNode
import kotlin.math.hypot
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.network.chat.Component

/**
 * The Runic Tablet's macro editor (subtask 2b): a [MacroRoot] authored like a spell, but rooted on a
 * single drawn-form circle with one body child instead of an effect ring. The user draws the macro's
 * identity **form** into the circle ([MacroFormCapture], the root gesture) and builds the body in the
 * sprouted ghost; on Save the body is strict-lowered and handed to [onCommit] as a [UserGlyph]'s parts.
 * Shows ξ only (a macro is a value function, not a cast). All shared editing lives in [EditorShell].
 *
 * Phase 1 = nullary, new macros: editing an existing macro (loading its stored body back into the tree)
 * arrives with the tablet wiring; this screen takes the [initialForm]/[initialName] but not a body yet.
 */
class MacroEditorScreen(
    private val initialName: String = "",
    private val initialForm: GlyphForm? = null,
    private val initialPayload: String = "", // the editor JSON of an edited macro; empty = a new one
    // (name, form) of the player's OTHER macros — for the own-macro form-collision check (self excluded).
    private val others: List<Pair<String, GlyphForm>> = emptyList(),
    private val onCommit: (name: String, form: GlyphForm, body: SigilNode, payload: String) -> Unit = { _, _, _, _ -> },
) : EditorShell<MacroRoot>(MacroRoot(), Component.literal("Runic Tablet")) {

  // Name + Save bar (reused from book mode), authoring the macro instead of a spell.
  private val bar = BookBar(initialName, { font }, { width }, ::commit, placeholder = "glyph name…")

  // Root gesture = drawing the macro's identity form; the built form replaces the macro's [MacroRoot.form]
  // and flies in from where it was drawn (matching ordinary glyph placement). Validation (validateMacro)
  // reports a form collision as a root-anchored error — no separate state here.
  private val formCapture = MacroFormCapture(camera) { f, from ->
    tree.form = f
    EditorRenderer.flyIn(tree, from.x, from.y)
    revalidate()
  }

  override fun loadContent() {
    tree.form = initialForm
    // Editing: rebuild the body (and any notes) from the stored editor payload — same round-trip the
    // spell editor uses for library spells. No local draft file is ever written for a macro.
    if (initialPayload.isNotEmpty()) commentLayer.loadFrom(EditorDraft.loadMacro(tree, initialPayload))
  }

  // ── root gesture = the form-draw stroke ────────────────────────────────────────
  override fun rootGestureActive() = formCapture.active

  override fun beginRootGesture(wx: Float, wy: Float): Boolean {
    // Only when zoomed in to the grid, and only when the stroke starts inside the circle — body-glyph
    // strokes (out on the ghost) fall through to the shared StrokeCapture. A form already present blocks
    // drawing (RMB-remove it first), so a stray stroke can't silently overwrite the identity.
    if (camera.scale < GridRenderer.ZOOM_MIN) return false
    if (tree.form != null) return false
    val p = layout.pos(tree)
    if (hypot(wx - p.x, wy - p.y) > EditorLayout.MACRO_ROOT_R) return false
    formCapture.begin(wx, wy)
    return true
  }

  override fun dragRootGesture(wx: Float, wy: Float): Boolean {
    if (!formCapture.active) return false
    formCapture.append(wx, wy)
    return true
  }

  override fun releaseRootGesture(): Boolean {
    if (!formCapture.active) return false
    formCapture.finish()
    return true
  }

  override fun drawRootChrome(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, t: Float) =
      formCapture.draw(g, mouseX, mouseY, t)

  /** RMB on the circle clears the drawn form, fading it out (the body child is kept — redraw replaces). */
  override fun deleteRootGlyph(hit: GlyphHit): Boolean {
    if (hit !is GlyphHit.MacroForm || tree.form == null) return false
    EditorRenderer.killGlyph(tree) // fade the form out from its last pose
    tree.form = null
    revalidate()
    return true
  }

  // ── validation / HUD / top bar ─────────────────────────────────────────────────
  override fun computeDiagnostics() = tree.validateMacro(others)

  override fun treeTitle() = "Macros"

  override fun drawMetricsHud(g: GuiGraphicsExtractor) {
    val pending = metrics == null && lastMetrics != null
    MetricsPanel.draw(
        g, width, height, metrics ?: lastMetrics, theta, maxMana, maxRate,
        if (pending) lastManaDynamic else manaDynamic, pending, xiOnly = true)
  }

  override fun drawTopBar(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, t: Float) =
      bar.render(g, mouseX, mouseY, t)

  override fun handleClickPre(mx: Float, my: Float, button: Int): Boolean =
      bar.mouseClicked(mx.toInt(), my.toInt())

  override fun handleKeyPre(event: KeyEvent): Boolean? = bar.keyPressed(event)

  override fun handleCharPre(event: CharacterEvent): Boolean? = bar.charTyped(event)

  // ── commit (Save) ──────────────────────────────────────────────────────────────
  /** Save: need a drawn form, a complete body, and the body root must not be an effect (it must produce
   *  a value/list). Strict-lower the body and hand the parts to [onCommit]. Silent if a gate fails. */
  private fun commit(name: String) {
    val form = tree.form ?: return
    if (!diag.ready) return // covers an incomplete body AND a colliding form (validateMacro)
    if (bodyRootIsEffect()) return // defensive: the body slot's VALUE role already blocks effects
    tree.assignIds()
    val body = tree.bodyToSigilNode() as? SerializeResult.Ok ?: return
    // The cast form (body) + the editable source (payload), both from this one complete tree.
    val payload = EditorDraft.serializeMacro(tree, commentLayer.captureMap())
    onCommit(name, form, body.node, payload)
    onClose()
  }

  private fun bodyRootIsEffect(): Boolean =
      tree.body.child?.head?.def?.role == GlyphRole.EFFECT
}
