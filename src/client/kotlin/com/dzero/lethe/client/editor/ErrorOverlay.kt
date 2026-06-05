package com.dzero.lethe.client.editor

import com.dzero.lethe.spell.compiler.CompileError
import com.dzero.lethe.spell.editor.EditorDiagnostics
import com.dzero.lethe.spell.editor.EditorOrigin
import com.dzero.lethe.spell.editor.RootNode
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.network.chat.Component

/**
 * Per-node errors (#4): each typed compiler error is pinned to the editor element it came from
 * (diag.errorsByOrigin) and drawn as a red badge at that element's anchor; the message box shows only
 * for the selected element (or all, via the "errors: all" toggle). MissingValue ("empty hole") is not
 * badged — the ghost already shows emptiness — so it is filtered, which drops every OfSlot/missing-
 * subject origin. Geometry from [anchors], text/fade from [OverlayText]; the box stacks under a comment
 * box via [commentHeight] (CommentLayer.shownHeight). diag/font/height are suppliers (read live, since
 * the Screen sets font and recomputes diag after this is constructed).
 */
class ErrorOverlay(
    private val anchors: OverlayAnchors,
    private val fontSupplier: () -> Font,
    private val tree: RootNode,
    private val diagSupplier: () -> EditorDiagnostics,
    private val screenH: () -> Int,
    private val commentHeight: (element: Any?, selected: Any?) -> Int,
) {
  private val font: Font
    get() = fontSupplier()

  var showAll = false // "errors: all" toggle (#4): every errored element's box, not just the selected one
    private set

  // Eased appear/disappear alpha by origin (structural) — fade in on appear, out on resolve/collapse.
  private val alpha = HashMap<EditorOrigin, Float>()
  private val boxAlpha = HashMap<EditorOrigin, Float>()

  fun toggleShowAll() { showAll = !showAll }

  /** Typed errors per origin, MissingValue filtered out (the ghost already marks empty holes). */
  fun badges(): Map<EditorOrigin, List<CompileError>> =
      diagSupplier().errorsByOrigin
          .mapValues { (_, es) -> es.filterNot { it is CompileError.MissingValue } }
          .filterValues { it.isNotEmpty() }

  /** The selectable editor element an origin corresponds to (for selection-driven message display). */
  fun originElement(o: EditorOrigin): Any? = when (o) {
    is EditorOrigin.OfNode -> o.node
    is EditorOrigin.OfEffect -> o.effect
    is EditorOrigin.OfSubject -> o.owner.triangle
    EditorOrigin.OfRoot -> tree
    is EditorOrigin.OfSlot -> null
  }

  fun hasErrors(): Boolean = badges().isNotEmpty()

  fun draw(g: GuiGraphicsExtractor, dt: Float, selected: Any?) {
    val badges = badges()
    val keys = HashSet<EditorOrigin>().apply { addAll(badges.keys); addAll(alpha.keys) }
    for (o in keys.toList()) {
      val es = badges[o]
      val anchor = anchors.originAnchorScreen(o)
      val present = es != null && anchor != null
      val boxShown = present && (showAll || originElement(o) === selected)
      val pA = approach(alpha[o] ?: 0f, if (present) 1f else 0f, dt, OverlayText.FADE_RATE)
      val bA = approach(boxAlpha[o] ?: 0f, if (boxShown) 1f else 0f, dt, OverlayText.FADE_RATE)
      if (pA <= 0.01f && !present) { alpha.remove(o); boxAlpha.remove(o); continue }
      alpha[o] = pA; boxAlpha[o] = bA
      val (sx, sy, rim) = anchor ?: continue
      if (es != null && pA * bA > 0.01f) {
        // Stack below the comment box whenever both are shown on this element (selected or show-all);
        // commentHeight returns 0 when no comment box is drawn there.
        val commentH = commentHeight(originElement(o), selected)
        drawBox(g, sx, sy, rim, es, commentH, pA * bA, boxShown)
      }
      if (pA * (1f - bA) > 0.01f) drawBadge(g, sx, sy, rim, pA * (1f - bA)) // badge when unselected/fading
    }
  }

  /** Red error chip, nudged tangentially off the outward rim so it reads apart from a gold comment chip. */
  private fun drawBadge(g: GuiGraphicsExtractor, sx: Float, sy: Float, rim: Float, a: Float) {
    val (dx, dy) = anchors.outward(sx, sy)
    val bx = (sx + dx * (rim + 11f) - dy * 9f).toInt()
    val by = (sy + dy * (rim + 11f) + dx * 9f).toInt()
    g.fill(bx - 3, by - 3, bx + 3, by + 3, OverlayText.fade(EditorTheme.CHIP_ERROR_BG, a)) // dark chip backing
    g.fill(bx - 2, by - 2, bx + 2, by + 2, OverlayText.fade(EditorTheme.ERROR, a)) // red error mark
  }

  private fun drawBox(g: GuiGraphicsExtractor, sx: Float, sy: Float, rim: Float, es: List<CompileError>, yShift: Int, a: Float, showing: Boolean) {
    val lines = OverlayText.wrap(font, es.joinToString("\n") { "• $it" })
    val w = OverlayText.boxWidth(font, lines)
    val h = OverlayText.PAD * 2 + lines.size * font.lineHeight
    val (x, y0) = anchors.boxXY(sx, sy, rim, w, h)
    // Stack fully below the comment box (item 1.8): both boxes are centred on the same anchor point,
    // so separate their centres by half of each — shifting by the comment's *full* height overlapped
    // a taller (multi-line) error box. [yShift] is the comment box height (0 when there is no note).
    val y = (if (yShift > 0) y0 + h / 2 + yShift / 2 else y0).coerceAtMost(screenH() - h - 2)
    val (dx, dy) = anchors.outward(sx, sy)
    val rimX = sx + dx * rim
    val rimY = sy + dy * rim
    val nearX = if (dx >= 0f) x.toFloat() else (x + w).toFloat()
    EditorRenderer.overlayLine(g, rimX, rimY, nearX, (y + h / 2).toFloat(), OverlayText.fade(EditorTheme.ERROR, a))
    g.fill(x, y, x + w, y + h, OverlayText.fade(EditorTheme.ERROR_BG, a))
    g.outline(x, y, w, h, OverlayText.fade(EditorTheme.ERROR, a))
    // The TextRenderer ignores the colour's alpha (always opaque), so drop the text the instant the
    // box starts hiding ([showing] false) and let the background fade out empty — see CommentLayer.
    if (showing) {
      lines.forEachIndexed { i, line ->
        g.textRenderer()
            .accept(
                TextAlignment.LEFT,
                x + OverlayText.PAD,
                y + OverlayText.PAD + i * font.lineHeight,
                Component.literal(line.text).withColor(OverlayText.fade(EditorTheme.TEXT_ERROR, a)),
            )
      }
    }
  }
}
