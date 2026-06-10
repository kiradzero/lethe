package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.EditorDiagnostics
import com.dzero.lethe.spell.editor.RootNode
import kotlin.math.hypot
import net.minecraft.client.gui.GuiGraphicsExtractor

/**
 * Commit gesture (item 4): pressing the open outer arc while the spell validates *starts* a
 * confirm stroke rather than committing immediately — a 2-node chord grabbed at one gap-edge
 * handle, complete once the cursor reaches the opposite edge ([update]), committed on release only
 * if it completed ([finish] → [onCommit]). [begin] is a no-op (falls through to drag) when the rim
 * isn't pressed or the spell isn't ready.
 */
class CommitGesture(
    private val tree: RootNode,
    private val camera: Camera,
    private val layoutSupplier: () -> EditorLayout,
    private val diagSupplier: () -> EditorDiagnostics,
    private val onCommit: () -> Unit,
) {
  private var from: EditorLayout.P? = null // grabbed gap-edge handle (world)
  private var to: EditorLayout.P? = null // the other gap-edge handle (world) — the target
  private var complete = false

  val active: Boolean
    get() = from != null

  fun begin(wx: Float, wy: Float): Boolean {
    if (tree.outerClosed || !diagSupplier().ready) return false
    val (a, b) = layoutSupplier().gapEdges()
    val da = hypot(wx - a.x, wy - a.y)
    val db = hypot(wx - b.x, wy - b.y)
    if (da > HANDLE_R && db > HANDLE_R) return false // must grab one of the two edge handles
    if (da <= db) {
      from = a
      to = b
    } else {
      from = b
      to = a
    }
    complete = false
    return true
  }

  /** Track the confirm chord: complete once the cursor reaches the opposite gap edge. */
  fun update(wx: Float, wy: Float) {
    val t = to ?: return
    complete = hypot(wx - t.x, wy - t.y) <= HANDLE_R
  }

  /** Release: commit iff the chord reached the far edge, else cancel. Resets either way. */
  fun finish() {
    val done = complete
    from = null
    to = null
    complete = false
    if (done) onCommit()
  }

  /**
   * The confirm stroke: a short zappy line from the start node to the cursor, gold while drawing,
   * green once the 2-node step completes (release to commit).
   */
  fun draw(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, t: Float) {
    val start = from ?: return
    val col = if (complete) EditorTheme.READY else EditorTheme.STROKE
    StrokeCapture.drawTracer(
        g, camera.toScreenX(start.x), camera.toScreenY(start.y),
        mouseX.toFloat(), mouseY.toFloat(), t, seed = 11.0, col = col)
  }

  private companion object {
    val HANDLE_R = EditorLayout.GAP_W // grab/complete tolerance around a gap edge (world)
  }
}
