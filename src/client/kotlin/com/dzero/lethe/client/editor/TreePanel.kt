package com.dzero.lethe.client.editor

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.network.chat.Component

/** One rendered tree row (render data only; the screen maps a row index back to its node/effect). */
class TreeRow(
    val depth: Int,
    val hasChildren: Boolean,
    val collapsed: Boolean,
    val label: String,
    val error: Boolean = false,
    val selected: Boolean = false,
)

/**
 * Left-side spell tree panel (item 1.7). Collapses to a small unfold icon (default) for a minimal look
 * — circles/glyphs stay the focus; unfolded it shows the node hierarchy as indented rows, **width**-
 * resizable (content is clipped via scissor, never reflowed) with a fixed height and vertical scroll.
 * Pure render + hit-test; the screen owns the tree data, selection, and collapse set. Row interactions
 * (navigate/hide/delete) and error tints are wired in later subtasks.
 */
class TreePanel {
  var folded = true
  var width = 160f
  var scroll = 0f

  companion object {
    const val MARGIN = 6f
    const val TOP = 6f
    const val ICON = 16f
    const val HEADER_H = 14f
    const val BOTTOM_H = 18f // reserved strip at the panel foot for the show-all toggles (2c)
    const val ROW_H = 11f
    const val PAD = 4f
    const val INDENT = 9f
    const val ARROW_W = 8f
    const val HANDLE_W = 4f
    const val MIN_W = 90f
    const val MAX_W = 360f
    private val BG = EditorTheme.PANEL_BG
    private val BORDER = EditorTheme.PANEL_BORDER
    private val ICON_BG = EditorTheme.PANEL_ICON_BG
    private val INK = EditorTheme.PANEL_INK
    private val FAINT = EditorTheme.PANEL_FAINT
    private val SEL_BG = EditorTheme.PANEL_SEL_BG
    private val ERR = EditorTheme.ERROR
    private val HANDLE = EditorTheme.PANEL_HANDLE
    private val GUIDE = EditorTheme.PANEL_GUIDE // faint vertical indent guides (file-tree style)
  }

  private fun bottom(screenH: Int): Float = screenH - TOP
  private val contentTop: Float get() = TOP + HEADER_H

  /** Bottom of the scrollable row viewport — above the reserved toggle strip. */
  private fun rowsBottom(screenH: Int): Float = bottom(screenH) - BOTTOM_H

  fun maxScroll(screenH: Int, rowCount: Int): Float {
    val viewH = rowsBottom(screenH) - contentTop
    return (rowCount * ROW_H - viewH).coerceAtLeast(0f)
  }

  /** The toggle strip rect (x, y, w, h) at the panel foot; the screen draws/hit-tests the buttons. */
  fun stripRect(screenH: Int): FloatArray = floatArrayOf(MARGIN, rowsBottom(screenH), width, BOTTOM_H)

  /** Whether (mx,my) is in the unfolded panel's bottom toggle strip. */
  fun inStrip(mx: Float, my: Float, screenH: Int): Boolean =
      !folded && mx >= MARGIN && mx <= MARGIN + width && my >= rowsBottom(screenH) && my <= bottom(screenH)

  /** Draw the panel (or its folded icon). [rows] is the flattened, already-filtered row list. */
  fun draw(g: GuiGraphicsExtractor, screenH: Int, rows: List<TreeRow>, headerError: Boolean, title: String = "Spell") {
    if (folded) { drawIcon(g); return }
    val x0 = MARGIN.toInt(); val y0 = TOP.toInt()
    val x1 = (MARGIN + width).toInt(); val y1 = bottom(screenH).toInt()
    g.fill(x0, y0, x1, y1, BG)
    border(g, x0, y0, x1, y1)
    // header: collapse chevron + title; a red "!" flags an uncastable spell / a taken macro form.
    val titleText = "‹ $title"
    g.textRenderer().accept(TextAlignment.LEFT, x0 + PAD.toInt(), y0 + 3, Component.literal(titleText).withColor(INK))
    if (headerError) {
        val ix = x0 + PAD.toInt() + Minecraft.getInstance().font.width(titleText) + 6 // just past the title, any length
        g.textRenderer().accept(TextAlignment.LEFT, ix, y0 + 3, Component.literal("!").withColor(ERR))
    }
    val top = contentTop.toInt()
    val rb = rowsBottom(screenH).toInt()
    // clip rows to the content viewport so a narrow panel cuts (never reflows) and rows don't spill.
    g.enableScissor(x0 + 1, top, x1 - 1, rb)
    rows.forEachIndexed { i, row ->
      val ry = contentTop - scroll + i * ROW_H
      if (ry + ROW_H >= top && ry <= rb) {
        val ix = x0 + PAD + row.depth * INDENT
        if (row.selected) g.fill(x0 + 1, ry.toInt(), x1 - 1, (ry + ROW_H).toInt(), SEL_BG)
        for (d in 0 until row.depth) { // faint guide at each ancestor indent level
          val gx = (x0 + PAD + d * INDENT + 1).toInt()
          g.fill(gx, ry.toInt(), gx + 1, (ry + ROW_H).toInt(), GUIDE)
        }
        if (row.hasChildren)
          g.textRenderer().accept(TextAlignment.LEFT, ix.toInt(), ry.toInt() + 1,
              Component.literal(if (row.collapsed) ">" else "v").withColor(FAINT))
        g.textRenderer().accept(TextAlignment.LEFT, (ix + ARROW_W).toInt(), ry.toInt() + 1,
            Component.literal(row.label).withColor(if (row.error) ERR else INK))
      }
    }
    g.disableScissor()
    g.fill(x0 + 1, rb, x1 - 1, rb + 1, BORDER) // divider above the toggle strip
    g.fill((x1 - HANDLE_W).toInt(), y0, x1, y1, HANDLE) // resize handle (right edge)
    drawScrollbar(g, x1, top, rb, rows.size)
  }

  private fun drawIcon(g: GuiGraphicsExtractor) {
    val x0 = MARGIN.toInt(); val y0 = TOP.toInt()
    val x1 = (MARGIN + ICON).toInt(); val y1 = (TOP + ICON).toInt()
    g.fill(x0, y0, x1, y1, ICON_BG)
    border(g, x0, y0, x1, y1)
    for (k in 0..2) { val ly = y0 + 4 + k * 4; g.fill(x0 + 4, ly, x1 - 3, ly + 1, INK) } // list glyph
  }

  private fun border(g: GuiGraphicsExtractor, x0: Int, y0: Int, x1: Int, y1: Int) {
    g.fill(x0, y0, x1, y0 + 1, BORDER); g.fill(x0, y1 - 1, x1, y1, BORDER)
    g.fill(x0, y0, x0 + 1, y1, BORDER); g.fill(x1 - 1, y0, x1, y1, BORDER)
  }

  private fun drawScrollbar(g: GuiGraphicsExtractor, x1: Int, top: Int, y1: Int, rowCount: Int) {
    val viewH = (y1 - top).toFloat()
    val contentH = rowCount * ROW_H
    if (contentH <= viewH) return
    val thumbH = (viewH * viewH / contentH).coerceAtLeast(12f)
    val ty = top + (scroll / (contentH - viewH)) * (viewH - thumbH)
    g.fill(x1 - HANDLE_W.toInt() - 2, ty.toInt(), x1 - HANDLE_W.toInt(), (ty + thumbH).toInt(), HANDLE)
  }

  // ── hit-tests (screen-space) ─────────────────────────────────────────────────
  fun iconAt(mx: Float, my: Float): Boolean =
      folded && mx >= MARGIN && mx <= MARGIN + ICON && my >= TOP && my <= TOP + ICON

  fun headerAt(mx: Float, my: Float): Boolean =
      !folded && mx >= MARGIN && mx <= MARGIN + width && my >= TOP && my < TOP + HEADER_H

  fun resizeAt(mx: Float, my: Float, screenH: Int): Boolean =
      !folded && mx >= MARGIN + width - HANDLE_W && mx <= MARGIN + width + 2f && my >= TOP && my <= bottom(screenH)

  fun contains(mx: Float, my: Float, screenH: Int): Boolean =
      !folded && mx >= MARGIN && mx <= MARGIN + width && my >= TOP && my <= bottom(screenH)

  /** Row index under (mx,my) within the scrollable area, or -1. */
  fun rowAt(mx: Float, my: Float, rowCount: Int): Int {
    if (folded || my < contentTop) return -1
    val i = ((my - contentTop + scroll) / ROW_H).toInt()
    return if (i in 0 until rowCount) i else -1
  }
}
