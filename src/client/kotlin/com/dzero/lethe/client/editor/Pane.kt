package com.dzero.lethe.client.editor

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.TextAlignment
import net.minecraft.network.chat.Component

/**
 * Minimal reusable side panel: a column of single-line text rows with selected/hovered highlighting
 * and row hit-testing (M5.3.4). Deliberately glyph-agnostic — it hosts the throwaway glyph palette
 * now but is meant to be reused for other lists later. Pure render + hit-test; the caller owns all
 * state (which row is selected/held).
 */
class Pane(val x: Float, val y: Float, val w: Float, val rowH: Float = 11f, val pad: Float = 4f) {

    private val BG = 0xCC0E0E16.toInt()
    private val BORDER = 0xFF3A4366.toInt()
    private val SEL_BG = 0x55FFD08A
    private val HOVER_BG = 0x33B6C4FF

    fun height(rows: Int): Float = pad * 2 + rows * rowH

    /** Draw the panel and its [rows]; [selected]/[hovered] are row indices (-1 for none). */
    fun draw(g: GuiGraphicsExtractor, rows: List<String>, selected: Int, hovered: Int) {
        val x0 = x.toInt(); val y0 = y.toInt()
        val x1 = (x + w).toInt(); val y1 = (y + height(rows.size)).toInt()
        g.fill(x0, y0, x1, y1, BG)
        g.fill(x0, y0, x1, y0 + 1, BORDER)
        g.fill(x0, y1 - 1, x1, y1, BORDER)
        g.fill(x0, y0, x0 + 1, y1, BORDER)
        g.fill(x1 - 1, y0, x1, y1, BORDER)

        rows.forEachIndexed { i, text ->
            val ry = (y + pad + i * rowH).toInt()
            when (i) {
                selected -> g.fill(x0 + 1, ry - 1, x1 - 1, ry + rowH.toInt() - 1, SEL_BG)
                hovered -> g.fill(x0 + 1, ry - 1, x1 - 1, ry + rowH.toInt() - 1, HOVER_BG)
            }
            g.textRenderer().accept(TextAlignment.LEFT, x0 + pad.toInt(), ry, Component.literal(text))
        }
    }

    /** Row index under (mx,my), or null if outside the panel / its rows. */
    fun rowAt(mx: Float, my: Float, rows: Int): Int? {
        if (mx < x || mx > x + w) return null
        val top = y + pad
        if (my < top || my >= top + rows * rowH) return null
        return ((my - top) / rowH).toInt().coerceIn(0, rows - 1)
    }
}
