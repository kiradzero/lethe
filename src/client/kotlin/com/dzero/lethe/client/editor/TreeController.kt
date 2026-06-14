package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.ConditionNode
import com.dzero.lethe.spell.editor.EditorDiagnostics
import com.dzero.lethe.spell.editor.GlyphInstance
import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.NumberNode
import com.dzero.lethe.spell.editor.MacroRoot
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.Slot
import org.lwjgl.glfw.GLFW

/**
 * The spell-tree panel controller (1.7/1.9/2b/2c): flattens the authoring tree into indented rows,
 * rolls per-element errors up to a row, syncs selection both ways (panel↔canvas), and owns the
 * panel's scroll/resize-drag interaction. Pure tree logic + panel I/O — holds no graph model.
 *
 * Seam: [tree]/[treePanel]/[camera] are stable refs; [layoutSupplier]/[diagSupplier]/[selected] read
 * live (the Screen swaps layout, recomputes diag, owns the shared selection). [errorOverlay] supplies
 * the typed-error set (one-way). [onSelect] (= Screen.select: blur note + set selection), [onDelete]
 * (= Screen.deleteTarget) stay in the Screen.
 */
class TreeController(
    private val tree: RootNode,
    private val treePanel: TreePanel,
    private val camera: Camera,
    private val layoutSupplier: () -> EditorLayout,
    private val diagSupplier: () -> EditorDiagnostics,
    private val errorOverlay: ErrorOverlay,
    private val selected: () -> Any?,
    private val onSelect: (Any?) -> Unit,
    private val onDelete: (Any, Node?) -> Unit,
    private val screenW: () -> Int,
    private val screenH: () -> Int,
) {
  private val layout: EditorLayout
    get() = layoutSupplier()

  private val diag: EditorDiagnostics
    get() = diagSupplier()

  private var resizingTree = false

  /** One flattened tree entry; [target] is a GlyphInstance (effect/subject) or a Node. [owner] is the
   *  node this entry hangs off, null otherwise. */
  private class TreeEntry(val target: Any, val owner: Node?, val depth: Int, val hasChildren: Boolean, val collapsed: Boolean, val label: String)

  /** Flatten the spell into indented entries: root is excluded, so effects are the top level. A node's
   *  children are its filled input-slot nodes (an accessor's `ENTITY` input — e.g.
   *  `get_entity_view_direction`'s `self` — shows up as a normal child). */
  private fun buildTree(): List<TreeEntry> {
    val out = mutableListOf<TreeEntry>()
    val root = tree
    // A macro's top level is its single body child (no effect ring); a spell's is its ordered effects.
    if (root is MacroRoot) root.body.child?.let { emitEntry(out, it, root, 0) }
    else tree.glyphs.forEach { emitEntry(out, it, null, 0) }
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

  /** Tree children of an entry: its filled input-slot nodes (an accessor's ENTITY input among them). */
  fun childTargets(target: Any): List<Any> = when (target) {
    // A node's tree children are its own slots' children (a ConditionNode's then/else; a NumberNode has
    // none — its digits, like a condition's tokens, aren't tree rows).
    is Node -> target.slots().mapNotNull { it.child }
    is GlyphInstance -> target.inputs.mapNotNull { it.child }
    else -> emptyList()
  }

  // Placeholder labels; a translatable display-name layer (self → "Mind's Reflection", …) lands later.
  private fun labelOf(target: Any): String = when (target) {
    is NumberNode -> "number"
    is ConditionNode -> "condition"
    is Node -> target.head?.let { shortId(it.id) } ?: "?"
    is GlyphInstance -> shortId(target.id)
    else -> "?"
  }

  /** Render rows for the panel, marking the selected entry and any errored one (2c). */
  fun rows(): List<TreeRow> {
    val typed = typedErrorTargets()
    val sel = selected()
    return buildTree().map {
      TreeRow(
          it.depth, it.hasChildren, it.collapsed, it.label,
          error = rowErrored(it.target, it.collapsed, typed),
          selected = it.target === sel)
    }
  }

  // ── tree error marks (2c): typed errors + structural incompleteness, rolled up to the row ────
  /** Editor elements that carry a typed (badged) error, by identity. */
  private fun typedErrorTargets(): Set<Any> {
    val s: MutableSet<Any> = java.util.Collections.newSetFromMap(java.util.IdentityHashMap())
    errorOverlay.badges().keys.forEach { o -> errorOverlay.originElement(o)?.let { s += it } }
    return s
  }

  private fun slotsOfTarget(target: Any): List<Slot> = when (target) {
    is Node -> target.slots()
    is GlyphInstance -> target.inputs
    else -> emptyList()
  }

  /** A row's own error: a typed error on it, or an empty input slot. */
  private fun directlyErrored(target: Any, typed: Set<Any>): Boolean =
      target in typed || slotsOfTarget(target).any { it in diag.emptySlots }

  /** A row reds when it errors directly, or — while collapsed — when any hidden descendant does. */
  private fun rowErrored(target: Any, collapsed: Boolean, typed: Set<Any>): Boolean =
      directlyErrored(target, typed) ||
          (collapsed && childTargets(target).any { subtreeErrored(it, typed) })

  private fun subtreeErrored(target: Any, typed: Set<Any>): Boolean =
      directlyErrored(target, typed) || childTargets(target).any { subtreeErrored(it, typed) }

  /** Canvas position of a tree entry: an effect's ring anchor or a node's centre. */
  private fun treeTargetPos(entry: TreeEntry): EditorLayout.P? = when (val target = entry.target) {
    is GlyphInstance -> {
      val i = tree.glyphs.indexOf(target)
      if (i >= 0) layout.effectAnchor(tree, layout.pos(tree), i) else null
    }
    is Node -> layout.pos(target)
    else -> null
  }

  /** The tree target under a canvas point (canvas→tree sync), or null. */
  fun canvasTarget(wx: Float, wy: Float): Any? {
    when (val hit = layout.glyphAt(wx, wy)) {
      is GlyphHit.EffectGlyph -> return tree.glyphs.getOrNull(hit.index)
      is GlyphHit.NumberDigit -> return hit.node // a digit selects its number circle in the tree
      is GlyphHit.NodeHead -> return hit.node
      is GlyphHit.NodeToken -> return hit.node.tokens.getOrNull(hit.index) // the condition token Node
      is GlyphHit.GapGlyph -> return null
      is GlyphHit.MacroForm -> return null // the form is the root's identity, not a tree row
      null -> {}
    }
    return layout.nodeAt(wx, wy)?.takeIf { it !== tree } // root is excluded from the tree
  }

  /** Scroll the (unfolded) tree so the row for [target] is visible. */
  fun scrollTo(target: Any) {
    val rows = buildTree()
    val i = rows.indexOfFirst { it.target === target }.takeIf { it >= 0 } ?: return
    val rowY = i * TreePanel.ROW_H
    val viewH = screenH() - 2f * TreePanel.TOP - TreePanel.HEADER_H - TreePanel.BOTTOM_H
    if (rowY < treePanel.scroll) treePanel.scroll = rowY
    else if (rowY + TreePanel.ROW_H > treePanel.scroll + viewH) treePanel.scroll = rowY + TreePanel.ROW_H - viewH
    treePanel.scroll = treePanel.scroll.coerceIn(0f, treePanel.maxScroll(screenH(), rows.size))
  }

  /** Tree-panel clicks: LMB chrome (unfold icon, header collapse, resize) + row select/fold (1.9/2b);
   *  RMB on a row deletes it (2c). Returns true to swallow any click landing inside the panel. */
  fun handleClick(mx: Float, my: Float, button: Int): Boolean {
    val left = button == GLFW.GLFW_MOUSE_BUTTON_LEFT
    val height = screenH()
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
        onDelete(entry.target, entry.owner) // RMB row delete (2c)
      } else if (left) {
        // Fold-arrow column toggles collapse (2b); elsewhere selects + glides the camera (1.9).
        val ax = TreePanel.MARGIN + TreePanel.PAD + entry.depth * TreePanel.INDENT
        if (entry.hasChildren && mx >= ax && mx < ax + TreePanel.ARROW_W) {
          layout.toggleCollapse(entry.target) // fold/unfold; selection + scroll unchanged
        } else {
          onSelect(entry.target) // blur any open note + set selection
          treeTargetPos(entry)?.let { camera.centerOn(it.x, it.y, screenW() / 2f, height / 2f) }
        }
      }
    }
    return true // swallow clicks inside the panel
  }

  /** Tree-panel scroll-wheel: scrolls the row list when the cursor is over the panel. Returns true if consumed. */
  fun handleScroll(mx: Double, my: Double, scrollY: Double): Boolean {
    val height = screenH()
    if (!treePanel.contains(mx.toFloat(), my.toFloat(), height)) return false
    treePanel.scroll = (treePanel.scroll - scrollY.toFloat() * TreePanel.ROW_H * 2f)
        .coerceIn(0f, treePanel.maxScroll(height, buildTree().size))
    return true
  }

  /** Tree-panel resize drag: widen/narrow the panel while the resize handle is held. */
  fun handleDrag(mx: Float): Boolean {
    if (!resizingTree) return false
    treePanel.width = (mx - TreePanel.MARGIN).coerceIn(TreePanel.MIN_W, TreePanel.MAX_W)
    return true
  }

  /** End a resize drag, if one was in progress. */
  fun endDrag(): Boolean {
    if (!resizingTree) return false
    resizingTree = false
    return true
  }
}
