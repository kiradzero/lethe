package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.editor.RootNode
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.network.chat.Component
import org.lwjgl.glfw.GLFW

/**
 * Comments (item 1.8): notes pinned to a graph element (a node, an effect, or a subject) — the
 * anchor rides reflow/zoom/collapse via the layout. One per target. A gold note badge marks every
 * commented element; the editable text box shows only for the *selected* one (or all, via the
 * "notes: all" toggle). Owns all comment state — the Screen routes draw/input here and queries
 * [hasComments]/[shownHeight]/[captureMap]. Screen anchor geometry comes from [anchors], text
 * layout/fade from [OverlayText]. [fontSupplier]/[layoutSupplier] are suppliers because the Screen
 * sets `font` and swaps `layout` after this is constructed.
 */
class CommentLayer(
    private val anchors: OverlayAnchors,
    private val fontSupplier: () -> Font,
    private val layoutSupplier: () -> EditorLayout,
    private val tree: RootNode,
) {
  private val font: Font
    get() = fontSupplier()

  private class Comment(val target: Any, var text: String = "") {
    var caret: Int = text.length // edit position, index into [text]
  }

  private val comments = java.util.IdentityHashMap<Any, Comment>()
  private var focused: Comment? = null
  var showAll = false // "notes: all" toggle: draw every shown element's note, not just the selected one
    private set
  // Eased appear/disappear alpha by target identity — fade in on appear, out on resolve/collapse.
  private val alpha = java.util.IdentityHashMap<Any, Float>() // presence (element has note, on canvas)
  private val boxAlpha = java.util.IdentityHashMap<Any, Float>() // box-vs-badge (selected / show-all)
  private var swallowNextChar = false // eat the 'c' charTyped that follows the create keybind

  fun hasComments(): Boolean = comments.isNotEmpty()

  fun toggleShowAll() { showAll = !showAll }

  /** Populate from a loaded draft (target → text pairs). */
  fun loadFrom(loaded: List<Pair<Any, String>>?) {
    loaded?.forEach { (target, text) -> comments[target] = Comment(target, text) }
  }

  /** Non-empty notes as target → text, for draft capture. */
  fun captureMap(): Map<Any, String> =
      comments.filterValues { it.text.isNotEmpty() }.mapValues { it.value.text }

  /**
   * A note badge on every commented graph element; the editable text box only for the *selected*
   * one, popped radially outward (clamped on-screen) at a fixed screen size regardless of zoom.
   */
  fun draw(g: GuiGraphicsExtractor, t: Float, dt: Float, selected: Any?) {
    // Iterate live comments plus any still fading out (key removed but alpha > 0).
    val keys: MutableSet<Any> = java.util.Collections.newSetFromMap(java.util.IdentityHashMap())
    keys.addAll(comments.keys)
    keys.addAll(alpha.keys)
    for (target in keys.toList()) {
      val present = comments.containsKey(target) && anchors.anchorShown(target)
      val boxShown = present && (showAll || target === selected)
      val pA = approach(alpha[target] ?: 0f, if (present) 1f else 0f, dt, OverlayText.FADE_RATE)
      val bA = approach(boxAlpha[target] ?: 0f, if (boxShown) 1f else 0f, dt, OverlayText.FADE_RATE)
      if (pA <= 0.01f && !present) { alpha.remove(target); boxAlpha.remove(target); continue }
      alpha[target] = pA; boxAlpha[target] = bA
      val (sx, sy, rim) = anchors.anchorScreen(target) ?: continue
      val c = comments[target] ?: continue // deleted while fading: no content to draw
      if (pA * bA > 0.01f) drawBox(g, sx, sy, rim, c, t, pA * bA, boxShown)
      if (pA * (1f - bA) > 0.01f) drawBadge(g, sx, sy, rim, pA * (1f - bA))
    }
  }

  private fun drawBox(g: GuiGraphicsExtractor, sx: Float, sy: Float, rim: Float, c: Comment, t: Float, a: Float, showing: Boolean) {
    val focused = c === this.focused
    val empty = c.text.isEmpty()
    val lines = OverlayText.wrap(font, c.text)
    val w = OverlayText.boxWidth(font, lines)
    val h = OverlayText.PAD * 2 + lines.size * font.lineHeight
    val (x, y) = anchors.boxXY(sx, sy, rim, w, h)
    val border = if (focused) EditorTheme.SELECTED else EditorTheme.MUTED
    // Leader: a thin screen-space zappy line from the anchor's outward rim to the box's near edge.
    val (dx, dy) = anchors.outward(sx, sy)
    val rimX = sx + dx * rim; val rimY = sy + dy * rim
    val nearX = if (dx >= 0f) x.toFloat() else (x + w).toFloat()
    EditorRenderer.overlayLine(g, rimX, rimY, nearX, (y + h / 2).toFloat(), OverlayText.fade(EditorTheme.MUTED, a))
    g.fill(x, y, x + w, y + h, OverlayText.fade(EditorTheme.OVERLAY_BG, a))
    g.outline(x, y, w, h, OverlayText.fade(border, a)) // outline is (x,y,width,height), unlike fill's (x1,y1,x2,y2)
    // The TextRenderer ignores the colour's alpha (always opaque), so text can't fade with the box.
    // Drop it the instant the box starts hiding ([showing] false) and let the background fade out
    // empty — appearing instantly on show reads fine, only the lingering-then-pop on hide looked wrong.
    if (showing) {
      if (empty && !focused) {
        g.textRenderer().accept(TextAlignment.LEFT, x + OverlayText.PAD, y + OverlayText.PAD, Component.literal("…").withColor(OverlayText.fade(EditorTheme.TEXT_HINT, a)))
      } else {
        lines.forEachIndexed { i, line ->
          g.textRenderer().accept(
              TextAlignment.LEFT, x + OverlayText.PAD, y + OverlayText.PAD + i * font.lineHeight,
              Component.literal(line.text).withColor(OverlayText.fade(EditorTheme.TEXT_COMMENT, a)))
        }
      }
    }
    if (focused && ((t * 2f).toLong() % 2L == 0L)) { // blinking caret (~0.5 s on/off)
      val (li, col) = OverlayText.caretPos(lines, c.caret)
      val cx = x + OverlayText.PAD + font.width(lines[li].text.substring(0, col))
      val cy = y + OverlayText.PAD + li * font.lineHeight
      g.fill(cx, cy, cx + 1, cy + font.lineHeight, OverlayText.fade(EditorTheme.SELECTED, a))
    }
  }

  /**
   * A note marker just beyond the collapse-dot orbit at the anchor's outward rim point: a gold chip
   * (static + distinct colour) so it reads apart from the faint rotating collapse squares (2b).
   */
  private fun drawBadge(g: GuiGraphicsExtractor, sx: Float, sy: Float, rim: Float, a: Float) {
    val (dx, dy) = anchors.outward(sx, sy)
    val bx = (sx + dx * (rim + 11f)).toInt(); val by = (sy + dy * (rim + 11f)).toInt()
    g.fill(bx - 3, by - 3, bx + 3, by + 3, OverlayText.fade(EditorTheme.CHIP_NOTE_BG, a)) // dark chip backing
    g.fill(bx - 2, by - 2, bx + 2, by + 2, OverlayText.fade(EditorTheme.SELECTED, a)) // gold note mark
  }

  /** The selected element's comment box under screen point [mx],[my] (the only focusable one), or null. */
  private fun boxAt(mx: Float, my: Float, selected: Any?): Comment? {
    val sel = selected ?: return null
    val c = comments[sel] ?: return null
    val a = anchors.anchorScreen(sel) ?: return null
    val lines = OverlayText.wrap(font, c.text)
    val w = OverlayText.boxWidth(font, lines)
    val h = OverlayText.PAD * 2 + lines.size * font.lineHeight
    val (x, y) = anchors.boxXY(a.first, a.second, a.third, w, h)
    return if (mx >= x && mx <= x + w && my >= y && my <= y + h) c else null
  }

  /**
   * Route a canvas-area click. The selected element's box sits above the canvas: a left-click on it
   * focuses it (returns true, consumed); a click that misses the box blurs any open note (discarding
   * an empty one) and returns false so the caller falls through to canvas handling.
   */
  fun handleClick(mx: Float, my: Float, button: Int, selected: Any?): Boolean {
    val onComment = boxAt(mx, my, selected)
    if (onComment == null) { blur(); return false }
    if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
      focused = onComment
      onComment.caret = onComment.text.length
      return true
    }
    return false
  }

  fun isEditing(): Boolean = focused != null

  /**
   * Edit-mode key handling. Call only when [isEditing]. Returns true if consumed; false → the caller
   * should let it fall through to charTyped (a letter).
   */
  fun handleKey(event: KeyEvent): Boolean {
    val c = focused ?: return false
    when (event.key()) {
      GLFW.GLFW_KEY_ESCAPE -> { blur(); return true }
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
    return false
  }

  fun handleChar(event: CharacterEvent): Boolean {
    if (swallowNextChar) { swallowNextChar = false; return true }
    val c = focused ?: return false
    val s = event.codepointAsString()
    c.text = c.text.substring(0, c.caret) + s + c.text.substring(c.caret)
    c.caret += s.length
    return true
  }

  /** Start editing a note on [selected] if it can hold one. Returns true if editing began (consume the key). */
  fun beginCommentOn(selected: Any?): Boolean {
    if (selected == null || anchors.anchorScreen(selected) == null) return false
    val c = comments.getOrPut(selected) { Comment(selected) }
    c.caret = c.text.length
    focused = c
    swallowNextChar = true // the matching 'c' char event would otherwise type into the box
    return true
  }

  /** Blur the focused comment; an empty one is discarded (no badge for a note with no text). */
  fun blur() {
    focused?.let { if (it.text.isEmpty()) comments.remove(it.target) }
    focused = null
  }

  /** Height of the comment box currently shown on [element], or 0 — used to stack the error box under it. */
  fun shownHeight(element: Any?, selected: Any?): Int {
    val c = element?.let { comments[it] } ?: return 0
    if (!(showAll || c.target === selected)) return 0 // only a badge (or nothing) — no box to stack under
    return OverlayText.PAD * 2 + OverlayText.wrap(font, c.text).size * font.lineHeight + 4 // +gap
  }

  /** Drop comments whose anchor is no longer reachable in the tree (after a delete). */
  fun prune() {
    if (comments.isEmpty()) return
    val live = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<Any, Boolean>())
    layoutSupplier().allNodes().forEach { n -> live.add(n); n.triangle?.let { live.add(it) } }
    tree.glyphs.forEach { live.add(it) }
    comments.keys.retainAll(live)
    if (focused?.let { it.target !in live } == true) focused = null
  }

}
