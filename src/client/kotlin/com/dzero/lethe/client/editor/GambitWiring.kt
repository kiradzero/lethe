package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.GambitNode
import com.dzero.lethe.spell.editor.Node
import com.dzero.lethe.spell.editor.RootNode
import com.dzero.lethe.spell.editor.canBindTo
import net.minecraft.client.gui.GuiGraphicsExtractor
import org.lwjgl.glfw.GLFW

/**
 * Gambit interaction: the modal **wiring** aim (a just-placed or double-clicked gambit whose
 * binding is being chosen — LMB binds a legal source, RMB/Esc cancels leaving it unbound) plus the
 * hover-only link visual (a [GambitFlow] particle stream source→gambit; no persistent wires).
 * [canvasTarget] is the world-space hit-test (the TreeController's, supplied as a callback).
 */
class GambitWiring(
    private val tree: RootNode,
    private val camera: Camera,
    private val layoutSupplier: () -> EditorLayout,
    private val canvasTarget: (Float, Float) -> Any?,
    private val revalidate: () -> Unit,
) {
  // Non-null = wiring active → a live tracer follows the cursor (drawTracer).
  private var armed: GambitNode? = null
  private val flow = GambitFlow()

  /** True while a gambit is being aimed — callers suppress hover/other affordances during wiring. */
  val wiring: Boolean
    get() = armed != null

  /** Arm wiring for [gambit] (just placed, or double-clicked to re-bind). */
  fun arm(gambit: GambitNode) {
    armed = gambit
  }

  /** Stop aiming, leaving the gambit unbound. Returns true if wiring was active (key consumed). */
  fun cancel(): Boolean {
    if (armed == null) return false
    armed = null
    return true
  }

  /**
   * Modal click while aiming: LMB binds to a legal source under the cursor (no-op + keep aiming if
   * illegal), RMB cancels (leaving the gambit unbound, does NOT delete under the cursor). MMB falls
   * through (returns false) so the canvas can still pan while aiming.
   */
  fun handleClick(mx: Float, my: Float, button: Int): Boolean {
    val gambit = armed ?: return false
    when (button) {
      GLFW.GLFW_MOUSE_BUTTON_LEFT -> {
        val cand = canvasTarget(camera.toWorldX(mx), camera.toWorldY(my)) as? Node
        if (cand != null && tree.canBindTo(gambit, cand)) {
          gambit.source = cand
          armed = null
          revalidate()
        }
        return true
      }
      GLFW.GLFW_MOUSE_BUTTON_RIGHT -> {
        armed = null
        return true
      }
    }
    return false
  }

  /** RMB on a *linked* gambit unlinks it (it stays, ready to re-wire). Returns true if it did. */
  fun unlink(node: Node?): Boolean {
    if (node !is GambitNode || node.source == null) return false
    node.source = null
    revalidate()
    return true
  }

  /**
   * Per-frame: stream link particles source→gambit for the link(s) under the cursor (hover a
   * source → all its gambits; hover a gambit → its own).
   */
  fun update(dt: Float, mouseX: Float, mouseY: Float) {
    val active =
        if (showAll) layoutSupplier().gambitNodes().filter { it.source != null }
        else activeGambits(canvasTarget(camera.toWorldX(mouseX), camera.toWorldY(mouseY)) as? Node)
    flow.update(dt, layoutSupplier(), active)
  }

  /** "links: all" toggle (mirrors notes/errors): stream every bound link, not just the hovered one. */
  var showAll = false
    private set

  fun toggleShowAll() { showAll = !showAll }

  /** Whether any gambit reference exists (drives the toggle's enabled state). */
  fun hasGambits(): Boolean = layoutSupplier().gambitNodes().isNotEmpty()

  /** Link particles, drawn above the graph within the camera pose (world space). */
  fun drawFlow(g: GuiGraphicsExtractor) = flow.draw(g, layoutSupplier())

  /**
   * Live wiring tracer (subtask 3c): a zappy line from the gambit being wired to the cursor,
   * coloured by the source legality of the node under the cursor — faint (no node), red
   * (incompatible), green (a legal source). The routed, non-circle-crossing render of a *bound*
   * wire is subtask 5.
   */
  fun drawTracer(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, t: Float) {
    val gambit = armed ?: return
    val from = layoutSupplier().pos(gambit)
    val cand = canvasTarget(camera.toWorldX(mouseX.toFloat()), camera.toWorldY(mouseY.toFloat())) as? Node
    val col =
        when {
          cand == null -> EditorTheme.MUTED // no node under the cursor
          tree.canBindTo(gambit, cand) -> EditorTheme.READY // a legal source
          else -> EditorTheme.ERROR // a node, but not a legal source
        }
    StrokeCapture.drawTracer(
        g, camera.toScreenX(from.x), camera.toScreenY(from.y),
        mouseX.toFloat(), mouseY.toFloat(), t, seed = 13.0, col = col)
  }

  /** Gambit links to animate this frame: every visible gambit whose source or self is [hovered]. */
  private fun activeGambits(hovered: Node?): List<GambitNode> {
    if (hovered == null) return emptyList()
    return layoutSupplier().gambitNodes().filter { it === hovered || it.source === hovered }
  }
}
