package com.dzero.lethe.client.gui

import io.wispforest.owo.ui.core.Sizing
import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.core.Color
import io.wispforest.owo.ui.core.OwoUIGraphics
import io.wispforest.owo.ui.core.UIComponent
import io.wispforest.owo.ui.event.MouseUp

data class Wire(val from: PortID, val to: PortID)

class WireOverlay(private val editor: SpellEditorScreen) : FlowLayout(
    Sizing.fill(100),
    Sizing.fill(100),
    Algorithm.HORIZONTAL,
) {
    init {
        mouseUp().subscribe(MouseUp { _ -> false })
    }

    override fun childAt(x: Int, y: Int): UIComponent? = null

    override fun draw(graphics: OwoUIGraphics, mouseX: Int, mouseY: Int, partialTicks: Float, delta: Float) {
        super.draw(graphics, mouseX, mouseY, partialTicks, delta)

        editor.wires.forEach { wire ->
            val out = editor.findPort(wire.from) ?: return@forEach
            val inp = editor.findPort(wire.to)   ?: return@forEach

            graphics.drawLine(
                out.anchorX(), out.anchorY(),
                inp.anchorX(), inp.anchorY(),
                1.5, Color.ofRgb(0xCCCCCC),
            )
        }

        val dragSrc = editor.dragSourcePort
        if (dragSrc != null) {
            graphics.drawLine(
                dragSrc.anchorX(), dragSrc.anchorY(),
                mouseX, mouseY,
                1.5, Color.ofRgb(0xFFAA00),
            )
        }
    }
}