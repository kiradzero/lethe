package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.NumberNode
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.Slot
import com.dzero.lethe.spell.editor.ownerInputsOf

/**
 * Subtask 3: drag-swap a node's same-typed argument children. Grabbing a regular node (a
 * [GlyphHit.NodeHead]) whose owning glyph has ≥2 slots of that node's type arms the gesture; dragging
 * toward a same-typed sibling slot swaps the two slots' children live, so the mandala reflows (same
 * animation as the effect/digit/token reorders — identity is preserved, so `SpellLayout` + the eased
 * `curNode` map tween the swap for free). Same-type-only keeps a swap from ever creating a type error
 * (the §4 ordinal pips keep the true slot order honest after it); an empty same-typed slot is a valid
 * target, moving the value into it. Modal + shell-owned via begin/update/finish; mutations signal
 * through [onSwap] (= the Screen's revalidate). then/else branch swap is out of scope here; comparator
 * operands already reorder through the condition-token path.
 */
class ArgSwap(
    private val tree: RootNode,
    private val camera: Camera,
    private val layoutSupplier: () -> EditorLayout,
    private val onSwap: () -> Unit,
) {
  private var child: Node? = null
  private var group: List<Slot> = emptyList()
  // Same-typed sibling slots paired with their **fixed** anchor positions, snapshotted at [begin]. A swap
  // only moves which child sits in which slot — the slot anchors are structural and don't move — so
  // mapping the cursor against this snapshot is stable (no post-swap jitter, unlike easing-child positions).
  private val anchors = ArrayList<Pair<Slot, EditorLayout.P>>()

  val active: Boolean
    get() = child != null

  /** Grab the node under (wx,wy) if its owning glyph has ≥2 positioned same-typed sibling slots. Uses the
   *  whole-node body hit ([EditorLayout.nodeAt], like selection), so a number/operator is grabbed anywhere
   *  in its circle — not only on a tiny digit/glyph, which made far-zoom number swaps hit-or-miss. The
   *  Screen routes here only after digit-reorder declines (zoomed out), so a zoomed-in digit still reorders. */
  fun begin(wx: Float, wy: Float): Boolean {
    val layout = layoutSupplier()
    val node = layout.nodeAt(wx, wy) ?: return false
    // A number circle is a draw target when zoomed in (new digit) and reorders its digits there too, so
    // only swap the whole number when zoomed out — mirrors the digit-reorder gate in the Screen.
    if (node is NumberNode && camera.scale >= GridRenderer.ZOOM_MIN) return false
    val g = tree.ownerInputsOf(node) ?: return false
    val slot = g.firstOrNull { it.child === node } ?: return false
    anchors.clear()
    g.filter { it.type == slot.type }.forEach { s ->
      (s.child?.let { layout.pos(it) } ?: layout.ghostPos(s))?.let { anchors += s to it }
    }
    if (anchors.size < 2) return false // nothing to swap with
    child = node
    group = g
    return true
  }

  /** Drag step: swap the grabbed child into the same-typed sibling slot whose anchor the cursor is over.
   *  Blocked while the previous swap is still animating, so a slow drag lingering at the midpoint between
   *  two anchors doesn't thrash — the grabbed node must reach its new slot anchor before the next swap. */
  fun update(wx: Float, wy: Float) {
    val c = child ?: return
    val layout = layoutSupplier()
    val cur = group.firstOrNull { it.child === c } ?: run { finish(); return }
    val curAnchor = anchors.firstOrNull { it.first === cur }?.second ?: return
    val cp = layout.pos(c) // still mid-swap-reflow? wait for it to settle before swapping again
    if ((cp.x - curAnchor.x) * (cp.x - curAnchor.x) + (cp.y - curAnchor.y) * (cp.y - curAnchor.y) > SETTLE_EPS2) return
    val tgt = anchors.minByOrNull { (_, p) -> (p.x - wx) * (p.x - wx) + (p.y - wy) * (p.y - wy) }?.first ?: return
    if (tgt !== cur) {
      val tmp = cur.child
      cur.child = tgt.child
      tgt.child = tmp
      layout.refresh()
      onSwap()
    }
  }

  fun finish() {
    child = null
    group = emptyList()
    anchors.clear()
  }

  private companion object {
    // Squared world-space distance within which the grabbed node counts as "arrived" at its slot anchor
    // → the previous swap has settled and another may fire (~4 px).
    const val SETTLE_EPS2 = 16f
  }
}
