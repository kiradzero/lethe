package com.dzero.lethe.client.gui

import io.wispforest.owo.ui.core.Color
import io.wispforest.owo.ui.core.OwoUIGraphics
import kotlin.math.abs

data class Wire(val from: PortID, val to: PortID)

// Not a component — drawn directly from SpellEditorScreen.render() so it never
// blocks canvas hit-testing (ParentUIComponent.childAt early-returns null when a
// child's childAt returns null, which broke all canvas interactions).
class WireOverlay(private val editor: SpellEditorScreen) {

    fun draw(graphics: OwoUIGraphics, mouseX: Int, mouseY: Int) {
        editor.wires.forEach { wire ->
            val out = editor.findPort(wire.from) ?: return@forEach
            val inp = editor.findPort(wire.to)   ?: return@forEach
            drawBezier(graphics, out.anchorX(), out.anchorY(), inp.anchorX(), inp.anchorY(), 2.0, Color.WHITE)
        }

        editor.dragSourcePort?.let { src ->
            drawBezier(graphics, src.anchorX(), src.anchorY(), mouseX, mouseY, 2.0, Color.ofRgb(0xFFCC44))
        }
    }

    private fun drawBezier(
        graphics: OwoUIGraphics,
        x0: Int, y0: Int,
        x3: Int, y3: Int,
        width: Double,
        color: Color,
        segments: Int = 32,
    ) {
        val tension = maxOf(abs(x3 - x0).toDouble() * 0.5, 80.0)
        val cx1 = x0 + tension
        val cy1 = y0.toDouble()
        val cx2 = x3 - tension
        val cy2 = y3.toDouble()

        var prevX = x0.toDouble()
        var prevY = y0.toDouble()

        for (i in 1..segments) {
            val t = i.toDouble() / segments
            val mt = 1.0 - t
            val px = mt * mt * mt * x0 + 3 * mt * mt * t * cx1 + 3 * mt * t * t * cx2 + t * t * t * x3
            val py = mt * mt * mt * y0 + 3 * mt * mt * t * cy1 + 3 * mt * t * t * cy2 + t * t * t * y3
            graphics.drawLine(prevX.toInt(), prevY.toInt(), px.toInt(), py.toInt(), width, color)
            prevX = px
            prevY = py
        }
    }
}
