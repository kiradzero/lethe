package com.dzero.lethe.client.editor

import com.dzero.lethe.net.LethePackets
import com.dzero.lethe.net.OpenBookMsg
import com.dzero.lethe.net.SaveSpellMsg
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.SerializeResult
import com.dzero.lethe.spell.editor.toSigilNode
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.network.chat.Component
import org.lwjgl.glfw.GLFW

/**
 * The spell editor (M5.3.4): an effect-ring [RootNode] authored from scratch by drawing glyph strokes,
 * committed by closing the outer arc ([CommitGesture] → strict lower → `submitSpell`). Shows the full
 * μ/ξ/φ metrics. All the shared editing machinery lives in [EditorShell]; this subclass supplies only
 * the spell-specific root: the commit gesture, the book name/Save bar, draft persistence, and the gap
 * embed/activation glyphs.
 */
class SpellEditorScreen(private val bookContext: BookEditContext? = null) :
    EditorShell<RootNode>(RootNode(), Component.literal("Sigil Editor")) {

  // Book mode (S4) top bar — see [BookBar]. null bookContext = the debug G editor (draft persistence).
  private val bookBar = bookContext?.let { BookBar(it.initialName, { font }, { width }, ::saveToBook) }
  private var committed = false // commit deletes the draft instead of saving it

  // Commit gesture (item 4) — see [CommitGesture]; a completed chord lowers + submits the spell.
  private val commit = CommitGesture(tree, camera, { layout }, { diag }, ::submitSpell)

  // ── content load / persist ──────────────────────────────────────────────────────
  override fun loadContent() {
    // Book mode loads the library spell (never the draft file); the debug editor loads its draft.
    if (bookContext != null) {
      bookContext.payload?.let { commentLayer.loadFrom(EditorDraft.loadSpell(tree, it)) }
    } else {
      commentLayer.loadFrom(EditorDraft.load(tree, camera, layout))
    }
  }

  override fun persistOnClose() {
    // The draft file belongs to the debug editor only; book spells live server-side.
    if (bookContext == null) {
      if (committed || !hasContent()) EditorDraft.clear()
      else {
        tree.assignIds() // stamp stable ids for any node created this session before it persists (step 5)
        EditorDraft.capture(tree, commentLayer.captureMap(), camera, layout.collapsedTargets())
      }
    }
  }

  private fun hasContent(): Boolean =
      tree.glyphs.isNotEmpty() ||
          tree.embed != null ||
          tree.spellConditions.isNotEmpty() ||
          commentLayer.hasComments()

  /** Serialise the tree and save it to the server library, then reopen the book with fresh data. */
  private fun saveToBook(name: String) {
    val ctx = bookContext ?: return
    tree.assignIds() // stamp stable ids before the spell persists to the server library (step 5)
    LethePackets.saveSpell.send(SaveSpellMsg(ctx.spellId, name, EditorDraft.serializeSpell(tree, commentLayer.captureMap())))
    committed = true
  }

  /** Completed commit chord: lower strictly, submit to the server, close (the draft is dropped). */
  private fun submitSpell() {
    tree.assignIds() // stamp stable ids so the committed/cast SigilNode carries them (step 5)
    val lowered = tree.toSigilNode() as? SerializeResult.Ok ?: return
    LethePackets.submitSpell.send(lowered.node)
    tree.outerClosed = true
    committed = true // onClose drops the draft — it became a real spell
    onClose()
  }

  // ── root gesture = the open-arc commit chord ────────────────────────────────────
  override fun rootGestureActive() = commit.active
  override fun beginRootGesture(wx: Float, wy: Float) = commit.begin(wx, wy)
  override fun dragRootGesture(wx: Float, wy: Float): Boolean {
    if (!commit.active) return false
    commit.update(wx, wy)
    return true
  }
  override fun releaseRootGesture(): Boolean {
    if (!commit.active) return false
    commit.finish()
    return true
  }
  override fun drawRootChrome(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, t: Float) =
      commit.draw(g, mouseX, mouseY, t)

  // ── HUD / top bar ────────────────────────────────────────────────────────────────
  override fun drawMetricsHud(g: GuiGraphicsExtractor) {
    // Show the live metrics, or the last valid ones greyed as "pending" while the spell is incomplete.
    val pending = metrics == null && lastMetrics != null
    MetricsPanel.draw(
        g, width, height, metrics ?: lastMetrics, theta, maxMana, maxRate,
        if (pending) lastManaDynamic else manaDynamic, pending)
  }

  override fun drawTopBar(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, t: Float) {
    bookBar?.render(g, mouseX, mouseY, t)
  }

  // ── book-mode input seams ────────────────────────────────────────────────────────
  override fun handleClickPre(mx: Float, my: Float, button: Int): Boolean =
      bookBar?.mouseClicked(mx.toInt(), my.toInt()) == true

  override fun handleKeyPre(event: KeyEvent): Boolean? = bookBar?.keyPressed(event)

  override fun handleKeyPost(event: KeyEvent): Boolean {
    // Book mode: Esc returns to the book (reopen the held spellbook) instead of closing to the world.
    if (event.key() == GLFW.GLFW_KEY_ESCAPE && bookContext != null) {
      LethePackets.openBook.send(OpenBookMsg())
      return true
    }
    return false
  }

  override fun handleCharPre(event: CharacterEvent): Boolean? = bookBar?.charTyped(event)

  // ── gap embed/activation glyph delete (RMB) ─────────────────────────────────────
  override fun deleteRootGlyph(hit: GlyphHit): Boolean {
    if (hit !is GlyphHit.GapGlyph) return false
    if (hit.activation) hit.root.activation = null
    else { hit.root.embed?.let { EditorRenderer.killGlyph(it) }; hit.root.embed = null }
    revalidate()
    return true
  }
}
